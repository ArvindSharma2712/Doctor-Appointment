package com.prescripto.dao;

import com.prescripto.model.Appointment;
import com.prescripto.model.Consultation;
import com.prescripto.util.AppConfig;
import com.prescripto.util.DBConnection;
import com.prescripto.util.SecurityUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ConsultationDAO {

    /**
     * Creates a cryptographically unpredictable Jitsi Meet room for an online appointment,
     * or returns the existing consultation record if already created.
     */
    public Consultation createOrGetForAppointment(Appointment appt) {
        if (appt == null) return null;
        Consultation existing = getByAppointmentId(appt.getId());
        if (existing != null) {
            return existing;
        }
        String roomName = "prescripto-" + SecurityUtil.generateToken(24);
        String domain = AppConfig.getJitsiDomain();
        String meetingUrl = "https://" + domain + "/" + roomName;

        String sql = "INSERT INTO consultations (appointment_id, doctor_id, user_id, room_name, meeting_url, status) " +
                "VALUES (?, ?, ?, ?, ?, 'SCHEDULED')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appt.getId());
            ps.setString(2, appt.getDoctorId());
            ps.setInt(3, appt.getUserId());
            ps.setString(4, roomName);
            ps.setString(5, meetingUrl);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return getByAppointmentId(appt.getId());
    }

    public Consultation getByAppointmentId(int appointmentId) {
        String sql = baseSelectSql() + " WHERE c.appointment_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapConsultation(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean startConsultation(int appointmentId, String doctorId) {
        String updConsult = "UPDATE consultations SET status = 'STARTED', started_at = COALESCE(started_at, CURRENT_TIMESTAMP) " +
                "WHERE appointment_id = ? AND doctor_id = ? AND status IN ('SCHEDULED', 'STARTED')";
        String updAppt = "UPDATE appointments SET status = 'In Progress', updated_at = CURRENT_TIMESTAMP " +
                "WHERE id = ? AND doctor_id = ? AND UPPER(status) NOT IN ('COMPLETED', 'CANCELLED', 'REJECTED')";
        return updatePair(updConsult, updAppt, appointmentId, doctorId);
    }

    public boolean endConsultation(int appointmentId, String doctorId) {
        String updConsult = "UPDATE consultations SET status = 'ENDED', ended_at = CURRENT_TIMESTAMP " +
                "WHERE appointment_id = ? AND doctor_id = ? AND status IN ('SCHEDULED', 'STARTED', 'ENDED')";
        String updAppt = "UPDATE appointments SET status = 'Completed', updated_at = CURRENT_TIMESTAMP " +
                "WHERE id = ? AND doctor_id = ? AND UPPER(status) NOT IN ('CANCELLED', 'REJECTED')";
        return updatePair(updConsult, updAppt, appointmentId, doctorId);
    }

    public boolean cancelConsultation(int appointmentId) {
        String sql = "UPDATE consultations SET status = 'CANCELLED' WHERE appointment_id = ? AND status IN ('SCHEDULED', 'STARTED')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Consultation> getAllConsultations() {
        List<Consultation> list = new ArrayList<>();
        String sql = baseSelectSql() + " ORDER BY c.id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapConsultation(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private boolean updatePair(String consultSql, String apptSql, int appointmentId, String doctorId) {
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int cRows;
                try (PreparedStatement ps = conn.prepareStatement(consultSql)) {
                    ps.setInt(1, appointmentId);
                    ps.setString(2, doctorId);
                    cRows = ps.executeUpdate();
                }
                if (cRows == 0) {
                    conn.rollback();
                    return false;
                }
                try (PreparedStatement ps = conn.prepareStatement(apptSql)) {
                    ps.setInt(1, appointmentId);
                    ps.setString(2, doctorId);
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private String baseSelectSql() {
        return "SELECT c.*, d.name AS doctor_name, u.name AS patient_name, a.appointment_date, a.appointment_time " +
                "FROM consultations c " +
                "JOIN doctors d ON c.doctor_id = d.id " +
                "JOIN users u ON c.user_id = u.id " +
                "JOIN appointments a ON c.appointment_id = a.id";
    }

    private Consultation mapConsultation(ResultSet rs) throws SQLException {
        Consultation c = new Consultation();
        c.setId(rs.getInt("id"));
        c.setAppointmentId(rs.getInt("appointment_id"));
        c.setDoctorId(rs.getString("doctor_id"));
        c.setUserId(rs.getInt("user_id"));
        c.setRoomName(rs.getString("room_name"));
        c.setMeetingUrl(rs.getString("meeting_url"));
        c.setStatus(rs.getString("status"));
        Timestamp s = rs.getTimestamp("started_at");
        c.setStartedAt(s != null ? s.toLocalDateTime().toString().replace('T', ' ') : "");
        Timestamp e = rs.getTimestamp("ended_at");
        c.setEndedAt(e != null ? e.toLocalDateTime().toString().replace('T', ' ') : "");
        Timestamp cr = rs.getTimestamp("created_at");
        c.setCreatedAt(cr != null ? cr.toLocalDateTime().toString().replace('T', ' ') : "");
        c.setDoctorName(rs.getString("doctor_name"));
        c.setPatientName(rs.getString("patient_name"));
        Date ad = rs.getDate("appointment_date");
        c.setAppointmentDate(ad != null ? ad.toString() : "");
        c.setAppointmentTime(rs.getString("appointment_time"));
        return c;
    }
}
