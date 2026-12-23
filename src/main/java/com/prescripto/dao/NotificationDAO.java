package com.prescripto.dao;

import com.prescripto.model.Notification;
import com.prescripto.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public boolean createNotification(String role, String recipientId, String title, String message, String type, Integer referenceId) {
        String sql = "INSERT INTO notifications (recipient_role, recipient_id, title, message, type, reference_id, is_read) " +
                     "VALUES (?, ?, ?, ?, ?, ?, FALSE)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, recipientId);
            ps.setString(3, title);
            ps.setString(4, message);
            ps.setString(5, type != null ? type : "INFO");
            if (referenceId != null) {
                ps.setInt(6, referenceId);
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Notification> getNotifications(String role, String recipientId, int limit) {
        List<Notification> list = new ArrayList<>();
        String sql = "SELECT * FROM notifications WHERE recipient_role = ? AND recipient_id = ? " +
                     "ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, recipientId);
            ps.setInt(3, Math.max(1, Math.min(100, limit)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getInt("id"));
                    n.setRecipientRole(rs.getString("recipient_role"));
                    n.setRecipientId(rs.getString("recipient_id"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setType(rs.getString("type"));
                    int ref = rs.getInt("reference_id");
                    n.setReferenceId(rs.wasNull() ? null : ref);
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    n.setCreatedAt(ts != null ? ts.toLocalDateTime().toString().replace('T', ' ') : "");
                    list.add(n);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public int getUnreadCount(String role, String recipientId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE recipient_role = ? AND recipient_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public boolean markAsRead(int notificationId, String role, String recipientId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ? AND recipient_role = ? AND recipient_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setString(2, role);
            ps.setString(3, recipientId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean markAllAsRead(String role, String recipientId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE recipient_role = ? AND recipient_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, recipientId);
            return ps.executeUpdate() >= 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
