package com.prescripto.dao;

import com.prescripto.model.AppointmentSlot;
import com.prescripto.model.DoctorAvailability;
import com.prescripto.model.DoctorBlockedDate;
import com.prescripto.util.AppConfig;
import com.prescripto.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AvailabilityDAO {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_24_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public static String buildActiveSlotKey(String doctorId, String dateStr, String slotTime) {
        return doctorId.trim() + "|" + dateStr.trim() + "|" + slotTime.trim().toUpperCase(Locale.ENGLISH);
    }

    public List<DoctorAvailability> getWeeklySchedule(String doctorId) {
        ensureDefaultSchedule(doctorId);
        List<DoctorAvailability> list = new ArrayList<>();
        String sql = "SELECT * FROM doctor_availability WHERE doctor_id = ? ORDER BY day_of_week ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAvailability(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public DoctorAvailability getDaySchedule(String doctorId, int dayOfWeek) {
        ensureDefaultSchedule(doctorId);
        String sql = "SELECT * FROM doctor_availability WHERE doctor_id = ? AND day_of_week = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            ps.setInt(2, dayOfWeek);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAvailability(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean saveWeeklySchedule(String doctorId, List<DoctorAvailability> schedule) {
        String upsert = "MERGE INTO doctor_availability (doctor_id, day_of_week, is_working, start_time, end_time, break_start, break_end, slot_duration_minutes) " +
                        "KEY (doctor_id, day_of_week) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(upsert)) {
                for (DoctorAvailability da : schedule) {
                    int dur = Math.max(10, Math.min(180, da.getSlotDurationMinutes()));
                    ps.setString(1, doctorId);
                    ps.setInt(2, da.getDayOfWeek());
                    ps.setBoolean(3, da.isWorking());
                    ps.setString(4, da.getStartTime());
                    ps.setString(5, da.getEndTime());
                    ps.setString(6, emptyToNull(da.getBreakStart()));
                    ps.setString(7, emptyToNull(da.getBreakEnd()));
                    ps.setInt(8, dur);
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
            } finally {
                conn.setAutoCommit(oldAuto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void ensureDefaultSchedule(String doctorId) {
        String checkSql = "SELECT COUNT(*) FROM doctor_availability WHERE doctor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement check = conn.prepareStatement(checkSql)) {
            check.setString(1, doctorId);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next() && rs.getInt(1) >= 7) {
                    return;
                }
            }
            String insertSql = "INSERT INTO doctor_availability (doctor_id, day_of_week, is_working, start_time, end_time, break_start, break_end, slot_duration_minutes) " +
                               "VALUES (?, ?, ?, '09:00', '17:00', '13:00', '14:00', 30)";
            String existsDay = "SELECT 1 FROM doctor_availability WHERE doctor_id = ? AND day_of_week = ?";
            try (PreparedStatement ed = conn.prepareStatement(existsDay);
                 PreparedStatement ins = conn.prepareStatement(insertSql)) {
                for (int d = 1; d <= 7; d++) {
                    ed.setString(1, doctorId);
                    ed.setInt(2, d);
                    try (ResultSet ers = ed.executeQuery()) {
                        if (!ers.next()) {
                            ins.setString(1, doctorId);
                            ins.setInt(2, d);
                            ins.setBoolean(3, d <= 6);
                            ins.executeUpdate();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean addBlockedDate(DoctorBlockedDate block) {
        String sql = "INSERT INTO doctor_blocked_dates (doctor_id, blocked_date, start_time, end_time, reason, block_type) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, block.getDoctorId());
            ps.setDate(2, Date.valueOf(block.getBlockedDate()));
            ps.setString(3, emptyToNull(block.getStartTime()));
            ps.setString(4, emptyToNull(block.getEndTime()));
            ps.setString(5, block.getReason());
            ps.setString(6, block.getBlockType() != null ? block.getBlockType() : "HOLIDAY");
            return ps.executeUpdate() > 0;
        } catch (SQLException | IllegalArgumentException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean deleteBlockedDate(int id, String doctorId) {
        String sql = "DELETE FROM doctor_blocked_dates WHERE id = ? AND doctor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, doctorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<DoctorBlockedDate> getBlockedDates(String doctorId) {
        List<DoctorBlockedDate> list = new ArrayList<>();
        String sql = "SELECT b.*, d.name AS doctor_name FROM doctor_blocked_dates b " +
                     "JOIN doctors d ON b.doctor_id = d.id " +
                     "WHERE b.doctor_id = ? ORDER BY b.blocked_date ASC, b.start_time ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBlocked(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<DoctorBlockedDate> getAllUpcomingBlockedDates() {
        List<DoctorBlockedDate> list = new ArrayList<>();
        String sql = "SELECT b.*, d.name AS doctor_name FROM doctor_blocked_dates b " +
                     "JOIN doctors d ON b.doctor_id = d.id " +
                     "WHERE b.blocked_date >= CURRENT_DATE ORDER BY b.blocked_date ASC, d.name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapBlocked(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<AppointmentSlot> generateSlotsForDate(String doctorId, String dateStr) {
        List<AppointmentSlot> slots = new ArrayList<>();
        LocalDate date;
        try {
            date = LocalDate.parse(dateStr);
        } catch (Exception e) {
            return slots;
        }

        LocalDate today = LocalDate.now(AppConfig.APP_ZONE);
        if (date.isBefore(today)) {
            return slots;
        }

        DoctorAvailability schedule = getDaySchedule(doctorId, date.getDayOfWeek().getValue());
        if (schedule == null || !schedule.isWorking()) {
            return slots;
        }

        List<DoctorBlockedDate> blocks = getBlocksForDate(doctorId, date);
        for (DoctorBlockedDate b : blocks) {
            if (b.isFullDay()) {
                return slots; // Full-day holiday
            }
        }

        LocalTime start = parseTime(schedule.getStartTime(), LocalTime.of(9, 0));
        LocalTime end = parseTime(schedule.getEndTime(), LocalTime.of(17, 0));
        LocalTime breakStart = parseOptionalTime(schedule.getBreakStart());
        LocalTime breakEnd = parseOptionalTime(schedule.getBreakEnd());
        int duration = schedule.getSlotDurationMinutes() > 0 ? schedule.getSlotDurationMinutes() : 30;

        Set<String> bookedTimes = getBookedSlotTimes(doctorId, dateStr);
        LocalTime nowTime = LocalTime.now(AppConfig.APP_ZONE);

        LocalTime current = start;
        while (!current.plusMinutes(duration).isAfter(end)) {
            LocalTime slotEnd = current.plusMinutes(duration);
            String formatted = current.format(DISPLAY_FMT).toUpperCase(Locale.ENGLISH);

            // Check break overlap
            boolean inBreak = breakStart != null && breakEnd != null
                    && current.isBefore(breakEnd) && slotEnd.isAfter(breakStart);

            // Check partial-day block overlap
            boolean isBlocked = false;
            for (DoctorBlockedDate b : blocks) {
                if (!b.isFullDay()) {
                    LocalTime bs = parseOptionalTime(b.getStartTime());
                    LocalTime be = parseOptionalTime(b.getEndTime());
                    if (bs != null && be != null && current.isBefore(be) && slotEnd.isAfter(bs)) {
                        isBlocked = true;
                        break;
                    }
                }
            }

            boolean isPast = date.equals(today) && !current.isAfter(nowTime);
            boolean isBooked = bookedTimes.contains(formatted);

            if (isBooked) {
                slots.add(new AppointmentSlot(formatted, false, "BOOKED"));
            } else if (isBlocked) {
                slots.add(new AppointmentSlot(formatted, false, "BLOCKED"));
            } else if (inBreak) {
                // Omit break slots from selectable grid
                current = slotEnd;
                continue;
            } else if (isPast) {
                slots.add(new AppointmentSlot(formatted, false, "PAST"));
            } else {
                slots.add(new AppointmentSlot(formatted, true, "AVAILABLE"));
            }

            current = slotEnd;
        }

        return slots;
    }

    public boolean isSlotBookable(String doctorId, String dateStr, String slotTime) {
        if (doctorId == null || dateStr == null || slotTime == null) return false;
        String target = slotTime.trim().toUpperCase(Locale.ENGLISH);
        for (AppointmentSlot s : generateSlotsForDate(doctorId, dateStr)) {
            if (s.getTime().equalsIgnoreCase(target) && s.isAvailable()) {
                return true;
            }
        }
        return false;
    }

    private Set<String> getBookedSlotTimes(String doctorId, String dateStr) {
        Set<String> booked = new HashSet<>();
        String slotSql = "SELECT slot_time FROM appointment_slots WHERE doctor_id = ? AND slot_date = ? AND status = 'BOOKED'";
        String apptSql = "SELECT appointment_time FROM appointments WHERE doctor_id = ? AND appointment_date = ? " +
                         "AND UPPER(status) NOT IN ('CANCELLED', 'REJECTED', 'RESCHEDULED')";
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(slotSql)) {
                ps.setString(1, doctorId);
                ps.setDate(2, Date.valueOf(dateStr));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        booked.add(rs.getString(1).trim().toUpperCase(Locale.ENGLISH));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(apptSql)) {
                ps.setString(1, doctorId);
                ps.setDate(2, Date.valueOf(dateStr));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        booked.add(rs.getString(1).trim().toUpperCase(Locale.ENGLISH));
                    }
                }
            }
        } catch (SQLException | IllegalArgumentException e) {
            e.printStackTrace();
        }
        return booked;
    }

    private List<DoctorBlockedDate> getBlocksForDate(String doctorId, LocalDate date) {
        List<DoctorBlockedDate> blocks = new ArrayList<>();
        String sql = "SELECT b.*, d.name AS doctor_name FROM doctor_blocked_dates b " +
                     "JOIN doctors d ON b.doctor_id = d.id " +
                     "WHERE b.doctor_id = ? AND b.blocked_date = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    blocks.add(mapBlocked(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return blocks;
    }

    private LocalTime parseTime(String timeStr, LocalTime fallback) {
        LocalTime parsed = parseOptionalTime(timeStr);
        return parsed != null ? parsed : fallback;
    }

    private LocalTime parseOptionalTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) return null;
        try {
            return LocalTime.parse(timeStr.trim(), TIME_24_FMT);
        } catch (Exception e) {
            return null;
        }
    }

    private String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private DoctorAvailability mapAvailability(ResultSet rs) throws SQLException {
        DoctorAvailability da = new DoctorAvailability();
        da.setId(rs.getInt("id"));
        da.setDoctorId(rs.getString("doctor_id"));
        da.setDayOfWeek(rs.getInt("day_of_week"));
        da.setWorking(rs.getBoolean("is_working"));
        da.setStartTime(rs.getString("start_time"));
        da.setEndTime(rs.getString("end_time"));
        da.setBreakStart(rs.getString("break_start"));
        da.setBreakEnd(rs.getString("break_end"));
        da.setSlotDurationMinutes(rs.getInt("slot_duration_minutes"));
        return da;
    }

    private DoctorBlockedDate mapBlocked(ResultSet rs) throws SQLException {
        DoctorBlockedDate b = new DoctorBlockedDate();
        b.setId(rs.getInt("id"));
        b.setDoctorId(rs.getString("doctor_id"));
        try { b.setDoctorName(rs.getString("doctor_name")); } catch (SQLException ignored) {}
        b.setBlockedDate(rs.getDate("blocked_date").toString());
        b.setStartTime(rs.getString("start_time"));
        b.setEndTime(rs.getString("end_time"));
        b.setReason(rs.getString("reason"));
        b.setBlockType(rs.getString("block_type"));
        return b;
    }
}
