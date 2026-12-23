package com.prescripto.dao;

import com.prescripto.util.AppConfig;
import com.prescripto.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class ClinicSettingsDAO {

    public Map<String, String> getAllSettings() {
        Map<String, String> map = new LinkedHashMap<>();
        String sql = "SELECT setting_key, setting_value FROM clinic_settings ORDER BY setting_key ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    public boolean saveSettings(Map<String, String> settings) {
        String sql = "MERGE INTO clinic_settings (setting_key, setting_value, updated_at) KEY (setting_key) VALUES (?, ?, CURRENT_TIMESTAMP)";
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<String, String> e : settings.entrySet()) {
                    ps.setString(1, e.getKey());
                    ps.setString(2, e.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    public Map<String, Integer> getReportSummary(LocalDate fromDate, LocalDate toDate) {
        Map<String, Integer> stats = new LinkedHashMap<>();
        stats.put("total", 0);
        stats.put("completed", 0);
        stats.put("pending", 0);
        stats.put("cancelled", 0);
        stats.put("online", 0);
        stats.put("offline", 0);
        stats.put("revenue", 0);

        String sql = "SELECT a.status, a.consultation_type, d.fees " +
                "FROM appointments a JOIN doctors d ON a.doctor_id = d.id " +
                "WHERE a.appointment_date BETWEEN ? AND ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fromDate));
            ps.setDate(2, Date.valueOf(toDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stats.put("total", stats.get("total") + 1);
                    String status = rs.getString("status");
                    String type = rs.getString("consultation_type");
                    int fees = rs.getInt("fees");
                    if ("Completed".equalsIgnoreCase(status)) {
                        stats.put("completed", stats.get("completed") + 1);
                        stats.put("revenue", stats.get("revenue") + fees);
                    } else if ("Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)) {
                        stats.put("cancelled", stats.get("cancelled") + 1);
                    } else {
                        stats.put("pending", stats.get("pending") + 1);
                    }
                    if ("ONLINE".equalsIgnoreCase(type)) {
                        stats.put("online", stats.get("online") + 1);
                    } else {
                        stats.put("offline", stats.get("offline") + 1);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    public Map<String, Integer> getSpecialityCounts() {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT d.speciality, COUNT(*) AS cnt FROM appointments a " +
                "JOIN doctors d ON a.doctor_id = d.id " +
                "GROUP BY d.speciality ORDER BY cnt DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("speciality"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    public Map<String, Map<String, Integer>> getAllPeriodReports() {
        LocalDate today = LocalDate.now(AppConfig.APP_ZONE);
        Map<String, Map<String, Integer>> reports = new LinkedHashMap<>();
        reports.put("Daily", getReportSummary(today, today));
        reports.put("Weekly", getReportSummary(today.minusDays(6), today));
        reports.put("Monthly", getReportSummary(today.minusDays(29), today));
        return reports;
    }
}
