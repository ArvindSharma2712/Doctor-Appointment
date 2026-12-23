package com.prescripto.dao;

import com.prescripto.model.Prescription;
import com.prescripto.model.PrescriptionAuditLog;
import com.prescripto.model.PrescriptionMedicine;
import com.prescripto.util.AppConfig;
import com.prescripto.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PrescriptionDAO {

    public int createAndIssuePrescription(Prescription p) {
        String code = "RX-" + LocalDate.now(AppConfig.APP_ZONE).getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        String insertRx = "INSERT INTO prescriptions (prescription_code, appointment_id, doctor_id, user_id, diagnosis, instructions, follow_up_date, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'ISSUED')";
        String insertMed = "INSERT INTO prescription_medicines (prescription_id, medicine_name, dosage, frequency, duration, notes) VALUES (?, ?, ?, ?, ?, ?)";
        String insertAudit = "INSERT INTO prescription_audit_logs (prescription_id, doctor_id, action, change_summary) VALUES (?, ?, 'ISSUED', ?)";

        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int rxId;
                try (PreparedStatement ps = conn.prepareStatement(insertRx, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, code);
                    ps.setInt(2, p.getAppointmentId());
                    ps.setString(3, p.getDoctorId());
                    ps.setInt(4, p.getUserId());
                    ps.setString(5, p.getDiagnosis());
                    ps.setString(6, p.getInstructions());
                    if (p.getFollowUpDate() != null && !p.getFollowUpDate().trim().isEmpty()) {
                        ps.setDate(7, Date.valueOf(p.getFollowUpDate().trim()));
                    } else {
                        ps.setNull(7, Types.DATE);
                    }
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return -1;
                        }
                        rxId = rs.getInt(1);
                    }
                }

                insertMedicines(conn, rxId, p.getMedicines(), insertMed);

                try (PreparedStatement audit = conn.prepareStatement(insertAudit)) {
                    audit.setInt(1, rxId);
                    audit.setString(2, p.getDoctorId());
                    audit.setString(3, "Initial prescription issued (" + p.getMedicines().size() + " medicine(s)).");
                    audit.executeUpdate();
                }

                conn.commit();
                return rxId;
            } catch (SQLException | IllegalArgumentException e) {
                conn.rollback();
                e.printStackTrace();
                return -1;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        }
    }

    public boolean amendPrescription(Prescription p, String authorizedDoctorId, String changeSummary) {
        String updateRx = "UPDATE prescriptions SET diagnosis = ?, instructions = ?, follow_up_date = ?, status = 'AMENDED', updated_at = CURRENT_TIMESTAMP " +
                "WHERE id = ? AND doctor_id = ?";
        String deleteMeds = "DELETE FROM prescription_medicines WHERE prescription_id = ?";
        String insertMed = "INSERT INTO prescription_medicines (prescription_id, medicine_name, dosage, frequency, duration, notes) VALUES (?, ?, ?, ?, ?, ?)";
        String insertAudit = "INSERT INTO prescription_audit_logs (prescription_id, doctor_id, action, change_summary) VALUES (?, ?, 'AMENDED', ?)";

        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateRx)) {
                    ps.setString(1, p.getDiagnosis());
                    ps.setString(2, p.getInstructions());
                    if (p.getFollowUpDate() != null && !p.getFollowUpDate().trim().isEmpty()) {
                        ps.setDate(3, Date.valueOf(p.getFollowUpDate().trim()));
                    } else {
                        ps.setNull(3, Types.DATE);
                    }
                    ps.setInt(4, p.getId());
                    ps.setString(5, authorizedDoctorId);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return false;
                    }
                }

                try (PreparedStatement del = conn.prepareStatement(deleteMeds)) {
                    del.setInt(1, p.getId());
                    del.executeUpdate();
                }

                insertMedicines(conn, p.getId(), p.getMedicines(), insertMed);

                try (PreparedStatement audit = conn.prepareStatement(insertAudit)) {
                    audit.setInt(1, p.getId());
                    audit.setString(2, authorizedDoctorId);
                    audit.setString(3, (changeSummary != null && !changeSummary.trim().isEmpty())
                            ? changeSummary.trim() : "Prescription amended.");
                    audit.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException | IllegalArgumentException e) {
                conn.rollback();
                e.printStackTrace();
                return false;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public Prescription getPrescriptionById(int id) {
        String sql = baseSelectSql() + " WHERE p.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Prescription p = mapPrescription(rs);
                    p.setMedicines(getMedicines(conn, p.getId()));
                    p.setAuditLogs(getAuditLogs(conn, p.getId()));
                    return p;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Prescription getLatestByAppointmentId(int appointmentId) {
        String sql = baseSelectSql() + " WHERE p.appointment_id = ? ORDER BY p.id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Prescription p = mapPrescription(rs);
                    p.setMedicines(getMedicines(conn, p.getId()));
                    p.setAuditLogs(getAuditLogs(conn, p.getId()));
                    return p;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Prescription> getPrescriptionsByDoctorId(String doctorId) {
        return queryList(baseSelectSql() + " WHERE p.doctor_id = ? ORDER BY p.issued_at DESC, p.id DESC", doctorId);
    }

    public boolean updatePrescriptionFile(int prescriptionId, String filePath) {
        String sql = "UPDATE prescriptions SET prescription_file = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, filePath);
            ps.setInt(2, prescriptionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Prescription> getPrescriptionsByUserId(int userId) {
        return getPrescriptionsByUserIdFiltered(userId, null, null);
    }

    public List<Prescription> getPrescriptionsByUserIdFiltered(int userId, String doctorQuery, String dateFilter) {
        List<Prescription> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(baseSelectSql() + " WHERE p.user_id = ?");
        if (doctorQuery != null && !doctorQuery.trim().isEmpty()) {
            sql.append(" AND (LOWER(d.name) LIKE LOWER(?) OR LOWER(d.speciality) LIKE LOWER(?))");
        }
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            sql.append(" AND a.appointment_date = ?");
        }
        sql.append(" ORDER BY p.issued_at DESC, p.id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setInt(idx++, userId);
            if (doctorQuery != null && !doctorQuery.trim().isEmpty()) {
                String like = "%" + doctorQuery.trim() + "%";
                ps.setString(idx++, like);
                ps.setString(idx++, like);
            }
            if (dateFilter != null && !dateFilter.trim().isEmpty()) {
                ps.setDate(idx, Date.valueOf(dateFilter.trim()));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Prescription p = mapPrescription(rs);
                    p.setMedicines(getMedicines(conn, p.getId()));
                    list.add(p);
                }
            }
        } catch (SQLException | IllegalArgumentException e) {
            e.printStackTrace();
        }
        return list;
    }

    public java.util.Map<Integer, Prescription> getPrescriptionMapByUserId(int userId) {
        java.util.Map<Integer, Prescription> map = new java.util.HashMap<>();
        for (Prescription p : getPrescriptionsByUserId(userId)) {
            map.putIfAbsent(p.getAppointmentId(), p);
        }
        return map;
    }

    public List<Prescription> getAllPrescriptions() {
        List<Prescription> list = new ArrayList<>();
        String sql = baseSelectSql() + " ORDER BY p.issued_at DESC, p.id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapPrescription(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private List<Prescription> queryList(String sql, Object param) {
        List<Prescription> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param instanceof Integer) {
                ps.setInt(1, (Integer) param);
            } else {
                ps.setString(1, String.valueOf(param));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPrescription(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private String baseSelectSql() {
        return "SELECT p.*, d.name AS doctor_name, d.speciality AS doctor_speciality, d.degree AS doctor_degree, d.email AS doctor_email, " +
                "u.name AS patient_name, u.email AS patient_email, u.gender AS patient_gender, u.dob AS patient_dob, " +
                "a.appointment_date, a.appointment_time " +
                "FROM prescriptions p " +
                "JOIN doctors d ON p.doctor_id = d.id " +
                "JOIN users u ON p.user_id = u.id " +
                "JOIN appointments a ON p.appointment_id = a.id";
    }

    private void insertMedicines(Connection conn, int rxId, List<PrescriptionMedicine> meds, String sql) throws SQLException {
        if (meds == null || meds.isEmpty()) return;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (PrescriptionMedicine m : meds) {
                if (m.getMedicineName() == null || m.getMedicineName().trim().isEmpty()) continue;
                ps.setInt(1, rxId);
                ps.setString(2, m.getMedicineName().trim());
                ps.setString(3, m.getDosage());
                ps.setString(4, m.getFrequency());
                ps.setString(5, m.getDuration());
                ps.setString(6, m.getNotes());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private List<PrescriptionMedicine> getMedicines(Connection conn, int rxId) throws SQLException {
        List<PrescriptionMedicine> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM prescription_medicines WHERE prescription_id = ? ORDER BY id ASC")) {
            ps.setInt(1, rxId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PrescriptionMedicine m = new PrescriptionMedicine();
                    m.setId(rs.getInt("id"));
                    m.setPrescriptionId(rxId);
                    m.setMedicineName(rs.getString("medicine_name"));
                    m.setDosage(rs.getString("dosage"));
                    m.setFrequency(rs.getString("frequency"));
                    m.setDuration(rs.getString("duration"));
                    m.setNotes(rs.getString("notes"));
                    list.add(m);
                }
            }
        }
        return list;
    }

    private List<PrescriptionAuditLog> getAuditLogs(Connection conn, int rxId) throws SQLException {
        List<PrescriptionAuditLog> list = new ArrayList<>();
        String sql = "SELECT l.*, d.name AS doctor_name FROM prescription_audit_logs l " +
                "JOIN doctors d ON l.doctor_id = d.id " +
                "WHERE l.prescription_id = ? ORDER BY l.created_at DESC, l.id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rxId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PrescriptionAuditLog l = new PrescriptionAuditLog();
                    l.setId(rs.getInt("id"));
                    l.setPrescriptionId(rxId);
                    l.setDoctorId(rs.getString("doctor_id"));
                    l.setDoctorName(rs.getString("doctor_name"));
                    l.setAction(rs.getString("action"));
                    l.setChangeSummary(rs.getString("change_summary"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    l.setCreatedAt(ts != null ? ts.toLocalDateTime().toString().replace('T', ' ') : "");
                    list.add(l);
                }
            }
        }
        return list;
    }

    private Prescription mapPrescription(ResultSet rs) throws SQLException {
        Prescription p = new Prescription();
        p.setId(rs.getInt("id"));
        p.setPrescriptionCode(rs.getString("prescription_code"));
        p.setAppointmentId(rs.getInt("appointment_id"));
        p.setDoctorId(rs.getString("doctor_id"));
        p.setUserId(rs.getInt("user_id"));
        p.setDiagnosis(rs.getString("diagnosis"));
        p.setInstructions(rs.getString("instructions"));
        Date followUp = rs.getDate("follow_up_date");
        p.setFollowUpDate(followUp != null ? followUp.toString() : null);
        p.setStatus(rs.getString("status"));
        try {
            p.setPrescriptionFile(rs.getString("prescription_file"));
        } catch (SQLException ignored) {}
        Timestamp issued = rs.getTimestamp("issued_at");
        p.setIssuedAt(issued != null ? issued.toLocalDateTime().toString().replace('T', ' ') : "");
        Timestamp updated = rs.getTimestamp("updated_at");
        p.setUpdatedAt(updated != null ? updated.toLocalDateTime().toString().replace('T', ' ') : "");

        p.setDoctorName(rs.getString("doctor_name"));
        p.setDoctorSpeciality(rs.getString("doctor_speciality"));
        p.setDoctorDegree(rs.getString("doctor_degree"));
        p.setDoctorEmail(rs.getString("doctor_email"));
        p.setPatientName(rs.getString("patient_name"));
        p.setPatientEmail(rs.getString("patient_email"));
        p.setPatientGender(rs.getString("patient_gender"));
        Date dob = rs.getDate("patient_dob");
        p.setPatientDob(dob != null ? dob.toString() : null);
        Date ad = rs.getDate("appointment_date");
        p.setAppointmentDate(ad != null ? ad.toString() : "");
        p.setAppointmentTime(rs.getString("appointment_time"));
        return p;
    }
}
