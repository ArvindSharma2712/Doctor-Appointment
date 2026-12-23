package com.prescripto.dao;

import com.prescripto.model.Doctor;
import com.prescripto.util.DBConnection;
import com.prescripto.util.DoctorCredentialUtil;
import com.prescripto.util.PasswordUtil;
import com.prescripto.util.SpecializationCatalog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DoctorDAO {

    public List<Doctor> getAllDoctors() {
        List<Doctor> doctors = new ArrayList<>();
        String sql = "SELECT * FROM doctors ORDER BY name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Doctor d = mapDoctor(rs);
                d.setPassword(null);
                doctors.add(d);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return doctors;
    }

    public List<Doctor> getActiveDoctors() {
        List<Doctor> doctors = new ArrayList<>();
        String sql = "SELECT * FROM doctors WHERE is_active = TRUE OR is_active IS NULL ORDER BY name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Doctor d = mapDoctor(rs);
                d.setPassword(null);
                doctors.add(d);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return doctors;
    }

    public List<Doctor> searchDoctors(String query, String speciality) {
        Map<String, Doctor> deduplicated = new LinkedHashMap<>();
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM doctors WHERE (is_active = TRUE OR is_active IS NULL)");
        List<String> params = new ArrayList<>();

        if (speciality != null && !speciality.trim().isEmpty()) {
            List<String> catVals = SpecializationCatalog.getMatchingDbValuesForCategory(speciality);
            if (!catVals.isEmpty()) {
                sql.append(" AND LOWER(speciality) IN (");
                for (int i = 0; i < catVals.size(); i++) {
                    if (i > 0) sql.append(",");
                    sql.append("?");
                    params.add(catVals.get(i).toLowerCase());
                }
                sql.append(")");
            }
        }
        if (query != null && !query.trim().isEmpty()) {
            String trimmedQ = query.trim();
            String like = "%" + trimmedQ + "%";
            List<String> matchedSpecs = SpecializationCatalog.getMatchingDbValuesForSearch(trimmedQ);

            sql.append(" AND (LOWER(name) LIKE LOWER(?) OR LOWER(speciality) LIKE LOWER(?)");
            params.add(like);
            params.add(like);
            if (!matchedSpecs.isEmpty()) {
                sql.append(" OR LOWER(speciality) IN (");
                for (int i = 0; i < matchedSpecs.size(); i++) {
                    if (i > 0) sql.append(",");
                    sql.append("?");
                    params.add(matchedSpecs.get(i).toLowerCase());
                }
                sql.append(")");
            }
            sql.append(")");
        }
        sql.append(" ORDER BY name ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Doctor d = mapDoctor(rs);
                    d.setPassword(null);
                    deduplicated.putIfAbsent(d.getId(), d);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new ArrayList<>(deduplicated.values());
    }

    public Map<String, Integer> getDoctorCountsBySpeciality() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        String sql = "SELECT speciality, COUNT(*) AS cnt FROM doctors WHERE is_active = TRUE OR is_active IS NULL GROUP BY speciality";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String canonical = SpecializationCatalog.getMedicalName(rs.getString("speciality"));
                counts.merge(canonical, rs.getInt("cnt"), Integer::sum);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return counts;
    }

    public Doctor getDoctorById(String id) {
        String sql = "SELECT * FROM doctors WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Doctor d = mapDoctor(rs);
                    d.setPassword(null);
                    return d;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public int getDoctorCount() {
        String sql = "SELECT COUNT(*) FROM doctors WHERE is_active = TRUE OR is_active IS NULL";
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

    public String generateUniqueDoctorEmail(String fullName) {
        String firstName = DoctorCredentialUtil.extractFirstName(fullName);
        int suffix = 1;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM doctors WHERE LOWER(email) = LOWER(?)")) {
            while (suffix < 1000) {
                String candidate = DoctorCredentialUtil.generateEmailFromFirstName(firstName, suffix);
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return candidate;
                    }
                }
                suffix++;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return firstName + System.currentTimeMillis() + "@gmail.com";
    }

    public boolean resetDoctorPassword(String doctorId, String newPlainPassword) {
        String sql = "UPDATE doctors SET password = ?, must_change_password = TRUE WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hashPassword(newPlainPassword));
            ps.setString(2, doctorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateDoctorOwnPassword(String doctorId, String currentPassword, String newPassword) {
        String sql = "SELECT password FROM doctors WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String stored = rs.getString("password");
                    if (!PasswordUtil.verifyPassword(currentPassword, stored)) {
                        return false;
                    }
                    try (PreparedStatement upd = conn.prepareStatement(
                            "UPDATE doctors SET password = ?, must_change_password = FALSE WHERE id = ?")) {
                        upd.setString(1, PasswordUtil.hashPassword(newPassword));
                        upd.setString(2, doctorId);
                        return upd.executeUpdate() > 0;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean addDoctor(Doctor doctor) {
        String sql = "INSERT INTO doctors (id, name, email, password, speciality, degree, experience, about, fees, address_line1, address_line2, image, is_active, slot_duration_minutes, must_change_password) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, doctor.getId());
            stmt.setString(2, doctor.getName());
            stmt.setString(3, doctor.getEmail().toLowerCase().trim());
            stmt.setString(4, PasswordUtil.hashPassword(doctor.getPassword()));
            stmt.setString(5, doctor.getSpeciality());
            stmt.setString(6, doctor.getDegree());
            stmt.setString(7, doctor.getExperience());
            stmt.setString(8, doctor.getAbout());
            stmt.setInt(9, doctor.getFees());
            stmt.setString(10, doctor.getAddressLine1());
            stmt.setString(11, doctor.getAddressLine2());
            stmt.setString(12, doctor.getImage());
            stmt.setInt(13, doctor.getSlotDurationMinutes() > 0 ? doctor.getSlotDurationMinutes() : 30);
            stmt.setBoolean(14, doctor.isMustChangePassword());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public Doctor loginDoctor(String email, String password) {
        if (email == null || password == null) return null;
        String sql = "SELECT * FROM doctors WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Doctor d = mapDoctor(rs);
                    if (!d.isActive()) {
                        return null;
                    }
                    String stored = d.getPassword();
                    if (PasswordUtil.verifyPassword(password, stored)) {
                        // Upgrade legacy plain-text password transparently to BCrypt
                        if (!PasswordUtil.isBCryptHash(stored)) {
                            updatePasswordHash(conn, d.getId(), PasswordUtil.hashPassword(password));
                        }
                        d.setPassword(null);
                        return d;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean setDoctorActive(String id, boolean active) {
        String sql = "UPDATE doctors SET is_active = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBoolean(1, active);
            stmt.setString(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Soft-deactivates doctor when appointments reference them, preserving history.
     */
    public boolean deleteDoctor(String id) {
        String checkSql = "SELECT COUNT(*) FROM appointments WHERE doctor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            checkStmt.setString(1, id);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return setDoctorActive(id, false);
                }
            }
            try (PreparedStatement deleteStmt = conn.prepareStatement("DELETE FROM doctors WHERE id = ?")) {
                deleteStmt.setString(1, id);
                return deleteStmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateDoctorProfile(Doctor doctor) {
        String sql = "UPDATE doctors SET name=?, fees=?, about=?, address_line1=?, address_line2=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, doctor.getName());
            stmt.setInt(2, doctor.getFees());
            stmt.setString(3, doctor.getAbout());
            stmt.setString(4, doctor.getAddressLine1());
            stmt.setString(5, doctor.getAddressLine2());
            stmt.setString(6, doctor.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void updatePasswordHash(Connection conn, String doctorId, String bcryptHash) {
        String sql = "UPDATE doctors SET password = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bcryptHash);
            ps.setString(2, doctorId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private Doctor mapDoctor(ResultSet rs) throws SQLException {
        Doctor d = new Doctor();
        d.setId(rs.getString("id"));
        d.setName(rs.getString("name"));
        d.setEmail(rs.getString("email"));
        d.setPassword(rs.getString("password"));
        d.setSpeciality(rs.getString("speciality"));
        d.setDegree(rs.getString("degree"));
        d.setExperience(rs.getString("experience"));
        d.setAbout(rs.getString("about"));
        d.setFees(rs.getInt("fees"));
        d.setAddressLine1(rs.getString("address_line1"));
        d.setAddressLine2(rs.getString("address_line2"));
        d.setImage(rs.getString("image"));
        try {
            Object activeObj = rs.getObject("is_active");
            d.setActive(activeObj == null || rs.getBoolean("is_active"));
        } catch (SQLException ignored) {
            d.setActive(true);
        }
        try {
            int dur = rs.getInt("slot_duration_minutes");
            d.setSlotDurationMinutes(dur > 0 ? dur : 30);
        } catch (SQLException ignored) {
            d.setSlotDurationMinutes(30);
        }
        try {
            d.setMustChangePassword(rs.getBoolean("must_change_password"));
        } catch (SQLException ignored) {
            d.setMustChangePassword(false);
        }
        return d;
    }
}
