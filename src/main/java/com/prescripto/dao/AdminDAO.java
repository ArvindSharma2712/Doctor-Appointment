package com.prescripto.dao;

import com.prescripto.model.Admin;
import com.prescripto.util.DBConnection;
import com.prescripto.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AdminDAO {

    public Admin loginAdmin(String username, String password) {
        if (username == null || password == null) return null;

        String sql = "SELECT id, username, password FROM admins WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String stored = rs.getString("password");
                    if (PasswordUtil.verifyPassword(password, stored)) {
                        int adminId = rs.getInt("id");
                        // Upgrade legacy plain-text password transparently to BCrypt
                        if (!PasswordUtil.isBCryptHash(stored)) {
                            updatePasswordHash(conn, adminId, PasswordUtil.hashPassword(password));
                        }
                        return new Admin(adminId, rs.getString("username"), null);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void updatePasswordHash(Connection conn, int adminId, String bcryptHash) {
        String sql = "UPDATE admins SET password = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bcryptHash);
            ps.setInt(2, adminId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
