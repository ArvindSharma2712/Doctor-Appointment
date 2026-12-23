package com.prescripto.dao;

import com.prescripto.model.AppointmentReminder;
import com.prescripto.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReminderDAO {
    public static final int MAX_RETRIES = 3;

    /**
     * Inserts a reminder record using dedup_key to prevent duplicate emails.
     * Returns true if inserted, false if already existed or failed.
     */
    public boolean scheduleReminder(int appointmentId, String recipientRole, String recipientEmail,
                                    String reminderType, String subject, String bodyHtml,
                                    LocalDateTime scheduledFor, String dedupKey) {
        if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
            return false;
        }
        String sql = "INSERT INTO appointment_reminders " +
                "(appointment_id, recipient_role, recipient_email, reminder_type, subject, body_html, scheduled_for, status, retry_count, dedup_key) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING', 0, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            ps.setString(2, recipientRole);
            ps.setString(3, recipientEmail.trim());
            ps.setString(4, reminderType);
            ps.setString(5, subject);
            ps.setString(6, bodyHtml);
            ps.setTimestamp(7, Timestamp.valueOf(scheduledFor));
            ps.setString(8, dedupKey);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // Expected when dedup_key already exists (prevents duplicates)
            return false;
        }
    }

    public int cancelOutdatedReminders(int appointmentId) {
        String sql = "UPDATE appointment_reminders SET status = 'CANCELLED' " +
                "WHERE appointment_id = ? AND status IN ('PENDING', 'FAILED') " +
                "AND reminder_type IN ('REMINDER_24H', 'REMINDER_1H', 'REMINDER_START')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public void markCancelled(int reminderId, String reason) {
        String sql = "UPDATE appointment_reminders SET status = 'CANCELLED', last_error = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reason);
            ps.setInt(2, reminderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<AppointmentReminder> getDueReminders(LocalDateTime now, int limit) {
        List<AppointmentReminder> list = new ArrayList<>();
        String sql = "SELECT * FROM appointment_reminders " +
                "WHERE ((status = 'PENDING' AND scheduled_for <= ?) OR (status = 'FAILED' AND retry_count < ?)) " +
                "ORDER BY scheduled_for ASC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(now));
            ps.setInt(2, MAX_RETRIES);
            ps.setInt(3, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReminder(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void markSent(int reminderId, LocalDateTime sentAt) {
        markSent(reminderId, 0, null, sentAt);
    }

    public void markSent(int reminderId, int appointmentId, String reminderType, LocalDateTime sentAt) {
        String sql = "UPDATE appointment_reminders SET status = 'SENT', sent_at = ?, last_error = NULL WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(sentAt));
            ps.setInt(2, reminderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        if (appointmentId > 0 && reminderType != null) {
            String flagCol = null;
            if ("BOOKING_CONFIRM".equals(reminderType)) flagCol = "confirm_email_sent";
            else if ("REMINDER_1H".equals(reminderType)) flagCol = "reminder_1h_sent";
            else if ("REMINDER_START".equals(reminderType)) flagCol = "reminder_start_sent";
            if (flagCol != null) {
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(
                             "UPDATE appointments SET " + flagCol + " = TRUE WHERE id = ?")) {
                    ps.setInt(1, appointmentId);
                    ps.executeUpdate();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void markFailed(int reminderId, String errorMessage) {
        String trimmedError = errorMessage == null ? "Unknown error" :
                (errorMessage.length() > 480 ? errorMessage.substring(0, 480) : errorMessage);
        String sql = "UPDATE appointment_reminders SET status = 'FAILED', retry_count = retry_count + 1, last_error = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmedError);
            ps.setInt(2, reminderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<AppointmentReminder> getRecentReminders(int limit) {
        List<AppointmentReminder> list = new ArrayList<>();
        String sql = "SELECT * FROM appointment_reminders ORDER BY id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, Math.min(200, limit)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReminder(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Map<String, Integer> getStatusCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("PENDING", 0);
        counts.put("SENT", 0);
        counts.put("FAILED", 0);
        counts.put("CANCELLED", 0);
        String sql = "SELECT status, COUNT(*) AS cnt FROM appointment_reminders GROUP BY status";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return counts;
    }

    private AppointmentReminder mapReminder(ResultSet rs) throws SQLException {
        AppointmentReminder r = new AppointmentReminder();
        r.setId(rs.getInt("id"));
        r.setAppointmentId(rs.getInt("appointment_id"));
        r.setRecipientRole(rs.getString("recipient_role"));
        r.setRecipientEmail(rs.getString("recipient_email"));
        r.setReminderType(rs.getString("reminder_type"));
        r.setSubject(rs.getString("subject"));
        r.setBodyHtml(rs.getString("body_html"));
        Timestamp sched = rs.getTimestamp("scheduled_for");
        r.setScheduledFor(sched != null ? sched.toLocalDateTime().toString().replace('T', ' ') : "");
        Timestamp sent = rs.getTimestamp("sent_at");
        r.setSentAt(sent != null ? sent.toLocalDateTime().toString().replace('T', ' ') : "");
        r.setStatus(rs.getString("status"));
        r.setRetryCount(rs.getInt("retry_count"));
        r.setLastError(rs.getString("last_error"));
        r.setDedupKey(rs.getString("dedup_key"));
        return r;
    }
}
