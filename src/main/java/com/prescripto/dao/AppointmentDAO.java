package com.prescripto.dao;

import com.prescripto.model.Appointment;
import com.prescripto.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AppointmentDAO {
    private final AvailabilityDAO availabilityDAO = new AvailabilityDAO();

    public boolean bookAppointment(Appointment appt) {
        return bookAppointmentTransactional(appt) > 0;
    }

    /**
     * Atomically reserves the doctor slot and inserts the appointment inside a single transaction.
     * Protected against simultaneous double-booking by the UNIQUE constraint on appointment_slots.active_slot_key.
     * Returns generated appointment ID on success, or -1 if the slot is unavailable/already booked.
     */
    public int bookAppointmentTransactional(Appointment appt) {
        if (!availabilityDAO.isSlotBookable(appt.getDoctorId(), appt.getAppointmentDate(), appt.getAppointmentTime())) {
            return -1;
        }
        String normalizedTime = appt.getAppointmentTime().trim().toUpperCase(Locale.ENGLISH);
        String activeKey = AvailabilityDAO.buildActiveSlotKey(appt.getDoctorId(), appt.getAppointmentDate(), normalizedTime);

        String insertApptSql = "INSERT INTO appointments (user_id, doctor_id, appointment_date, appointment_time, status, consultation_type, reason, payment_status, rescheduled_from_id) " +
                "VALUES (?, ?, ?, ?, 'Pending', ?, ?, ?, ?)";
        String reserveSlotSql = "INSERT INTO appointment_slots (doctor_id, slot_date, slot_time, appointment_id, status, active_slot_key) " +
                "VALUES (?, ?, ?, ?, 'BOOKED', ?)";

        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int apptId;
                try (PreparedStatement stmt = conn.prepareStatement(insertApptSql, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setInt(1, appt.getUserId());
                    stmt.setString(2, appt.getDoctorId());
                    stmt.setDate(3, Date.valueOf(appt.getAppointmentDate()));
                    stmt.setString(4, normalizedTime);
                    stmt.setString(5, appt.getConsultationType() != null ? appt.getConsultationType() : "OFFLINE");
                    stmt.setString(6, appt.getReason());
                    stmt.setString(7, appt.getPaymentStatus() != null ? appt.getPaymentStatus() : "PAID");
                    if (appt.getRescheduledFromId() != null) {
                        stmt.setInt(8, appt.getRescheduledFromId());
                    } else {
                        stmt.setNull(8, java.sql.Types.INTEGER);
                    }
                    stmt.executeUpdate();
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            conn.rollback();
                            return -1;
                        }
                        apptId = keys.getInt(1);
                    }
                }

                // Atomic DB-level lock via unique active_slot_key
                try (PreparedStatement slotStmt = conn.prepareStatement(reserveSlotSql)) {
                    slotStmt.setString(1, appt.getDoctorId());
                    slotStmt.setDate(2, Date.valueOf(appt.getAppointmentDate()));
                    slotStmt.setString(3, normalizedTime);
                    slotStmt.setInt(4, apptId);
                    slotStmt.setString(5, activeKey);
                    slotStmt.executeUpdate();
                }

                conn.commit();
                return apptId;
            } catch (SQLException e) {
                conn.rollback();
                return -1;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException | IllegalArgumentException e) {
            e.printStackTrace();
            return -1;
        }
    }

    /**
     * Atomically reschedules an existing appointment, releasing the old slot and reserving the new slot
     * while preserving full appointment history. Returns new appointment ID or -1 on failure.
     */
    public int rescheduleAppointmentForUser(int oldAppointmentId, int userId, String newDate, String newTime) {
        Appointment existing = getAppointmentById(oldAppointmentId);
        if (existing == null || existing.getUserId() != userId) {
            return -1;
        }
        String existingStatus = existing.getStatus() != null ? existing.getStatus().toUpperCase(Locale.ENGLISH) : "";
        if ("COMPLETED".equals(existingStatus) || "CANCELLED".equals(existingStatus) || "REJECTED".equals(existingStatus) || "RESCHEDULED".equals(existingStatus)) {
            return -1;
        }
        if (!availabilityDAO.isSlotBookable(existing.getDoctorId(), newDate, newTime)) {
            return -1;
        }

        String normalizedNewTime = newTime.trim().toUpperCase(Locale.ENGLISH);
        String newActiveKey = AvailabilityDAO.buildActiveSlotKey(existing.getDoctorId(), newDate, normalizedNewTime);

        String markOldSql = "UPDATE appointments SET status = 'Rescheduled', updated_at = CURRENT_TIMESTAMP " +
                "WHERE id = ? AND user_id = ? AND UPPER(status) NOT IN ('COMPLETED', 'CANCELLED', 'REJECTED', 'RESCHEDULED')";
        String releaseOldSlotSql = "UPDATE appointment_slots SET status = 'RELEASED', active_slot_key = NULL WHERE appointment_id = ?";
        String insertNewSql = "INSERT INTO appointments (user_id, doctor_id, appointment_date, appointment_time, status, consultation_type, reason, payment_status, rescheduled_from_id) " +
                "VALUES (?, ?, ?, ?, 'Pending', ?, ?, ?, ?)";
        String reserveNewSlotSql = "INSERT INTO appointment_slots (doctor_id, slot_date, slot_time, appointment_id, status, active_slot_key) " +
                "VALUES (?, ?, ?, ?, 'BOOKED', ?)";

        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement markOld = conn.prepareStatement(markOldSql)) {
                    markOld.setInt(1, oldAppointmentId);
                    markOld.setInt(2, userId);
                    if (markOld.executeUpdate() == 0) {
                        conn.rollback();
                        return -1;
                    }
                }
                try (PreparedStatement rel = conn.prepareStatement(releaseOldSlotSql)) {
                    rel.setInt(1, oldAppointmentId);
                    rel.executeUpdate();
                }

                int newId;
                try (PreparedStatement ins = conn.prepareStatement(insertNewSql, Statement.RETURN_GENERATED_KEYS)) {
                    ins.setInt(1, userId);
                    ins.setString(2, existing.getDoctorId());
                    ins.setDate(3, Date.valueOf(newDate));
                    ins.setString(4, normalizedNewTime);
                    ins.setString(5, existing.getConsultationType() != null ? existing.getConsultationType() : "OFFLINE");
                    ins.setString(6, existing.getReason());
                    ins.setString(7, existing.getPaymentStatus() != null ? existing.getPaymentStatus() : "PAID");
                    ins.setInt(8, oldAppointmentId);
                    ins.executeUpdate();
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        if (!keys.next()) {
                            conn.rollback();
                            return -1;
                        }
                        newId = keys.getInt(1);
                    }
                }

                try (PreparedStatement res = conn.prepareStatement(reserveNewSlotSql)) {
                    res.setString(1, existing.getDoctorId());
                    res.setDate(2, Date.valueOf(newDate));
                    res.setString(3, normalizedNewTime);
                    res.setInt(4, newId);
                    res.setString(5, newActiveKey);
                    res.executeUpdate();
                }

                conn.commit();
                return newId;
            } catch (SQLException e) {
                conn.rollback();
                return -1;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException | IllegalArgumentException e) {
            e.printStackTrace();
            return -1;
        }
    }

    public Appointment getAppointmentById(int id) {
        String sql = "SELECT a.*, u.name AS user_name, u.email AS user_email, u.dob AS user_dob, " +
                     "d.name AS doctor_name, d.image AS doctor_image, d.speciality AS doctor_speciality, " +
                     "d.address_line1 AS doctor_address1, d.address_line2 AS doctor_address2, d.fees AS doctor_fees " +
                     "FROM appointments a " +
                     "JOIN users u ON a.user_id = u.id " +
                     "JOIN doctors d ON a.doctor_id = d.id " +
                     "WHERE a.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapAppointment(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Appointment> getAppointmentsByUserId(int userId) {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT a.*, d.name AS doctor_name, d.image AS doctor_image, d.speciality AS doctor_speciality, " +
                     "d.address_line1 AS doctor_address1, d.address_line2 AS doctor_address2, d.fees AS doctor_fees " +
                     "FROM appointments a JOIN doctors d ON a.doctor_id = d.id " +
                     "WHERE a.user_id = ? ORDER BY a.appointment_date DESC, a.id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAppointment(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Appointment> getAllAppointments() {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT a.*, u.name AS user_name, u.email AS user_email, u.dob AS user_dob, " +
                     "d.name AS doctor_name, d.image AS doctor_image, d.speciality AS doctor_speciality, " +
                     "d.address_line1 AS doctor_address1, d.address_line2 AS doctor_address2, d.fees AS doctor_fees " +
                     "FROM appointments a " +
                     "JOIN users u ON a.user_id = u.id " +
                     "JOIN doctors d ON a.doctor_id = d.id " +
                     "ORDER BY a.appointment_date DESC, a.id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapAppointment(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean deleteAppointment(int id) {
        String sql = "DELETE FROM appointments WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateStatus(int appointmentId, String status) {
        String sql = "UPDATE appointments SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, status);
                    stmt.setInt(2, appointmentId);
                    updated = stmt.executeUpdate();
                }
                if (updated > 0 && isSlotReleasingStatus(status)) {
                    releaseSlot(conn, appointmentId);
                }
                conn.commit();
                return updated > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Ownership-verified status update for doctors (prevents IDOR).
     */
    public boolean updateStatusForDoctor(int appointmentId, String doctorId, String status) {
        String sql = "UPDATE appointments SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND doctor_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, status);
                    stmt.setInt(2, appointmentId);
                    stmt.setString(3, doctorId);
                    updated = stmt.executeUpdate();
                }
                if (updated > 0 && isSlotReleasingStatus(status)) {
                    releaseSlot(conn, appointmentId);
                }
                conn.commit();
                return updated > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Ownership-verified cancellation for patients (prevents IDOR), releasing the reserved slot.
     */
    public boolean cancelAppointmentForUser(int appointmentId, int userId) {
        String sql = "UPDATE appointments SET status = 'Cancelled', updated_at = CURRENT_TIMESTAMP " +
                     "WHERE id = ? AND user_id = ? AND UPPER(status) NOT IN ('COMPLETED', 'CANCELLED', 'REJECTED', 'RESCHEDULED')";
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, appointmentId);
                    stmt.setInt(2, userId);
                    updated = stmt.executeUpdate();
                }
                if (updated > 0) {
                    releaseSlot(conn, appointmentId);
                }
                conn.commit();
                return updated > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void releaseSlot(Connection conn, int appointmentId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE appointment_slots SET status = 'RELEASED', active_slot_key = NULL WHERE appointment_id = ?")) {
            ps.setInt(1, appointmentId);
            ps.executeUpdate();
        }
    }

    private boolean isSlotReleasingStatus(String status) {
        return status != null && ("CANCELLED".equalsIgnoreCase(status) || "REJECTED".equalsIgnoreCase(status) || "RESCHEDULED".equalsIgnoreCase(status));
    }

    public int getAppointmentCount() {
        String sql = "SELECT COUNT(*) FROM appointments";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<Appointment> getAppointmentsByDoctorId(String doctorId) {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT a.*, u.name AS user_name, u.email AS user_email, u.dob AS user_dob, d.fees AS doctor_fees " +
                     "FROM appointments a " +
                     "JOIN users u ON a.user_id = u.id " +
                     "JOIN doctors d ON a.doctor_id = d.id " +
                     "WHERE a.doctor_id = ? ORDER BY a.appointment_date DESC, a.id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, doctorId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAppointment(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public int getDoctorEarnings(String doctorId) {
        String sql = "SELECT COALESCE(SUM(d.fees), 0) FROM appointments a JOIN doctors d ON a.doctor_id = d.id " +
                     "WHERE a.doctor_id = ? AND UPPER(a.status) = 'COMPLETED'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, doctorId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getDoctorPatientCount(String doctorId) {
        String sql = "SELECT COUNT(DISTINCT user_id) FROM appointments WHERE doctor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, doctorId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getDoctorAppointmentCount(String doctorId) {
        String sql = "SELECT COUNT(*) FROM appointments WHERE doctor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, doctorId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private Appointment mapAppointment(ResultSet rs) throws SQLException {
        Appointment a = new Appointment();
        a.setId(rs.getInt("id"));
        a.setUserId(rs.getInt("user_id"));
        a.setDoctorId(rs.getString("doctor_id"));
        a.setAppointmentDate(rs.getString("appointment_date"));
        a.setAppointmentTime(rs.getString("appointment_time"));
        a.setStatus(rs.getString("status"));
        a.setConsultationType(getStringIfPresent(rs, "consultation_type"));
        a.setReason(getStringIfPresent(rs, "reason"));
        a.setPaymentStatus(getStringIfPresent(rs, "payment_status"));
        a.setUserName(getStringIfPresent(rs, "user_name"));
        a.setUserEmail(getStringIfPresent(rs, "user_email"));
        Date dob = null;
        try {
            dob = rs.getDate("user_dob");
        } catch (SQLException ignored) {}
        if (dob != null) {
            a.setUserDob(dob.toString());
        }
        a.setDoctorName(getStringIfPresent(rs, "doctor_name"));
        a.setDoctorImage(getStringIfPresent(rs, "doctor_image"));
        a.setDoctorSpeciality(getStringIfPresent(rs, "doctor_speciality"));
        a.setDoctorAddressLine1(getStringIfPresent(rs, "doctor_address1"));
        a.setDoctorAddressLine2(getStringIfPresent(rs, "doctor_address2"));
        try {
            a.setDoctorFees(rs.getInt("doctor_fees"));
        } catch (SQLException ignored) {}
        return a;
    }

    private String getStringIfPresent(ResultSet rs, String col) {
        try {
            return rs.getString(col);
        } catch (SQLException e) {
            return null;
        }
    }
}
