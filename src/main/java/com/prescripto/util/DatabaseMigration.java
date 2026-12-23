package com.prescripto.util;

import java.io.File;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Idempotent, versioned database migrations preserving all existing data.
 */
public final class DatabaseMigration {

    private DatabaseMigration() {}

    public static synchronized void runMigrations() {
        try (Connection conn = DBConnection.getConnection()) {
            ensureBaseSchema(conn);
            ensureMigrationTable(conn);

            applyIfNeeded(conn, "V1", "Extend users, doctors, and appointments columns", DatabaseMigration::migrationV1);
            applyIfNeeded(conn, "V2", "Create clinic_settings table and default values", DatabaseMigration::migrationV2);
            applyIfNeeded(conn, "V3", "Create doctor_availability, doctor_blocked_dates, and appointment_slots tables", DatabaseMigration::migrationV3);
            applyIfNeeded(conn, "V4", "Create notifications and appointment_reminders tables", DatabaseMigration::migrationV4);
            applyIfNeeded(conn, "V5", "Create prescriptions, prescription_medicines, and prescription_audit_logs tables", DatabaseMigration::migrationV5);
            applyIfNeeded(conn, "V6", "Create consultations table for Jitsi Meet online appointments", DatabaseMigration::migrationV6);
            applyIfNeeded(conn, "V7", "Ensure requested admin account Arun exists with BCrypt hash", DatabaseMigration::migrationV7);
            applyIfNeeded(conn, "V8", "Generate unique firstname@gmail.com credentials for existing doctors", DatabaseMigration::migrationV8);
            applyIfNeeded(conn, "V9", "Add prescription_file column to prescriptions table", DatabaseMigration::migrationV9);
            applyIfNeeded(conn, "V10", "Add email notification tracking flags to appointments table", DatabaseMigration::migrationV10);
        } catch (SQLException e) {
            throw new RuntimeException("Database migration failed: " + e.getMessage(), e);
        }
    }

    private static void ensureBaseSchema(Connection conn) throws SQLException {
        if (!tableExists(conn, "doctors")) {
            File schemaFile = new File(System.getProperty("user.dir"), "schema.sql");
            if (schemaFile.exists()) {
                String path = schemaFile.getAbsolutePath().replace("\\", "/");
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("RUNSCRIPT FROM '" + path + "'");
                }
            } else {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                            "id INT AUTO_INCREMENT PRIMARY KEY, " +
                            "name VARCHAR(100) NOT NULL, " +
                            "email VARCHAR(100) UNIQUE NOT NULL, " +
                            "password VARCHAR(255) NOT NULL)");
                    stmt.execute("CREATE TABLE IF NOT EXISTS admins (" +
                            "id INT AUTO_INCREMENT PRIMARY KEY, " +
                            "username VARCHAR(100) UNIQUE NOT NULL, " +
                            "password VARCHAR(255) NOT NULL)");
                    stmt.execute("CREATE TABLE IF NOT EXISTS doctors (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "name VARCHAR(100) NOT NULL, " +
                            "email VARCHAR(100) UNIQUE NOT NULL, " +
                            "password VARCHAR(255) NOT NULL, " +
                            "speciality VARCHAR(100) NOT NULL, " +
                            "degree VARCHAR(100), " +
                            "experience VARCHAR(50), " +
                            "about TEXT, " +
                            "fees INT, " +
                            "address_line1 VARCHAR(255), " +
                            "address_line2 VARCHAR(255), " +
                            "image LONGTEXT)");
                    stmt.execute("CREATE TABLE IF NOT EXISTS appointments (" +
                            "id INT AUTO_INCREMENT PRIMARY KEY, " +
                            "user_id INT NOT NULL, " +
                            "doctor_id VARCHAR(50) NOT NULL, " +
                            "appointment_date DATE NOT NULL, " +
                            "appointment_time VARCHAR(20) NOT NULL, " +
                            "status VARCHAR(30) DEFAULT 'Pending', " +
                            "FOREIGN KEY (user_id) REFERENCES users(id), " +
                            "FOREIGN KEY (doctor_id) REFERENCES doctors(id))");
                }
            }
        }
        // Optional env-driven bootstrap admin ONLY if admins table is empty
        ensureInitialAdminIfEmpty(conn);
    }

    private static void ensureInitialAdminIfEmpty(Connection conn) throws SQLException {
        String envUser = AppConfig.getEnv("PRESCRIPTO_ADMIN_USERNAME", null);
        String envPass = AppConfig.getEnv("PRESCRIPTO_ADMIN_PASSWORD", null);
        if (envUser == null || envPass == null) {
            return;
        }
        try (PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) FROM admins");
             ResultSet rs = check.executeQuery()) {
            if (rs.next() && rs.getInt(1) == 0) {
                try (PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO admins (username, password) VALUES (?, ?)")) {
                    insert.setString(1, envUser);
                    insert.setString(2, PasswordUtil.hashPassword(envPass));
                    insert.executeUpdate();
                }
            }
        }
    }

    private static void ensureMigrationTable(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS schema_migrations (" +
                    "version VARCHAR(50) PRIMARY KEY, " +
                    "description VARCHAR(255) NOT NULL, " +
                    "applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        }
    }

    @FunctionalInterface
    private interface MigrationStep {
        void apply(Connection conn) throws SQLException;
    }

    private static void applyIfNeeded(Connection conn, String version, String description, MigrationStep step) throws SQLException {
        if (isApplied(conn, version)) {
            return;
        }
        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            step.apply(conn);
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO schema_migrations (version, description) VALUES (?, ?)")) {
                ps.setString(1, version);
                ps.setString(2, description);
                ps.executeUpdate();
            }
            conn.commit();
            System.out.println("[Migration] Applied " + version + ": " + description);
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private static boolean isApplied(Connection conn, String version) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM schema_migrations WHERE version = ?")) {
            ps.setString(1, version);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void migrationV1(Connection conn) throws SQLException {
        // Users profile columns
        addColumnIfMissing(conn, "users", "phone", "VARCHAR(30)");
        addColumnIfMissing(conn, "users", "address", "VARCHAR(500)");
        addColumnIfMissing(conn, "users", "gender", "VARCHAR(20)");
        addColumnIfMissing(conn, "users", "dob", "DATE");
        addColumnIfMissing(conn, "users", "role", "VARCHAR(20) DEFAULT 'PATIENT'");
        addColumnIfMissing(conn, "users", "created_at", "TIMESTAMP DEFAULT CURRENT_TIMESTAMP");

        // Doctors management columns
        addColumnIfMissing(conn, "doctors", "is_active", "BOOLEAN DEFAULT TRUE");
        addColumnIfMissing(conn, "doctors", "slot_duration_minutes", "INT DEFAULT 30");
        addColumnIfMissing(conn, "doctors", "created_at", "TIMESTAMP DEFAULT CURRENT_TIMESTAMP");

        // Backfill doctors.is_active for existing rows
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("UPDATE doctors SET is_active = TRUE WHERE is_active IS NULL");
            stmt.execute("UPDATE doctors SET slot_duration_minutes = 30 WHERE slot_duration_minutes IS NULL");
            stmt.execute("UPDATE users SET role = 'PATIENT' WHERE role IS NULL");
        }

        // Appointments extensions
        addColumnIfMissing(conn, "appointments", "consultation_type", "VARCHAR(20) DEFAULT 'OFFLINE'");
        addColumnIfMissing(conn, "appointments", "reason", "TEXT");
        addColumnIfMissing(conn, "appointments", "payment_status", "VARCHAR(20) DEFAULT 'UNPAID'");
        addColumnIfMissing(conn, "appointments", "rescheduled_from_id", "INT");
        addColumnIfMissing(conn, "appointments", "created_at", "TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
        addColumnIfMissing(conn, "appointments", "updated_at", "TIMESTAMP DEFAULT CURRENT_TIMESTAMP");

        // Expand status column from ENUM to VARCHAR(30) so new statuses work seamlessly
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE appointments ALTER COLUMN status VARCHAR(30) DEFAULT 'Pending'");
        } catch (SQLException e) {
            System.out.println("[Migration] Note while widening appointments.status: " + e.getMessage());
        }
    }

    private static void migrationV2(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS clinic_settings (" +
                    "setting_key VARCHAR(100) PRIMARY KEY, " +
                    "setting_value VARCHAR(1000), " +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        }
        String[][] defaults = {
                {"clinic_name", "Prescripto Health Clinic"},
                {"clinic_address", "17th Cross, Richmond Circle, Ring Road"},
                {"clinic_phone", "+91-9876543210"},
                {"clinic_email", "care@prescripto.local"},
                {"timezone", AppConfig.TIMEZONE_ID},
                {"jitsi_domain", AppConfig.getJitsiDomain()}
        };
        try (PreparedStatement check = conn.prepareStatement("SELECT 1 FROM clinic_settings WHERE setting_key = ?");
             PreparedStatement insert = conn.prepareStatement("INSERT INTO clinic_settings (setting_key, setting_value) VALUES (?, ?)")) {
            for (String[] pair : defaults) {
                check.setString(1, pair[0]);
                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) {
                        insert.setString(1, pair[0]);
                        insert.setString(2, pair[1]);
                        insert.executeUpdate();
                    }
                }
            }
        }
    }

    private static void migrationV3(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS doctor_availability (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "doctor_id VARCHAR(50) NOT NULL, " +
                    "day_of_week INT NOT NULL, " +
                    "is_working BOOLEAN DEFAULT TRUE, " +
                    "start_time VARCHAR(10) NOT NULL DEFAULT '09:00', " +
                    "end_time VARCHAR(10) NOT NULL DEFAULT '17:00', " +
                    "break_start VARCHAR(10), " +
                    "break_end VARCHAR(10), " +
                    "slot_duration_minutes INT NOT NULL DEFAULT 30, " +
                    "CONSTRAINT uq_doc_day UNIQUE (doctor_id, day_of_week), " +
                    "FOREIGN KEY (doctor_id) REFERENCES doctors(id))");

            stmt.execute("CREATE TABLE IF NOT EXISTS doctor_blocked_dates (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "doctor_id VARCHAR(50) NOT NULL, " +
                    "blocked_date DATE NOT NULL, " +
                    "start_time VARCHAR(10), " +
                    "end_time VARCHAR(10), " +
                    "reason VARCHAR(255), " +
                    "block_type VARCHAR(30) DEFAULT 'HOLIDAY', " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (doctor_id) REFERENCES doctors(id))");

            // active_slot_key is non-null only while BOOKED; NULL when RELEASED so cancelled slots can be re-booked
            // while keeping full appointment history.
            stmt.execute("CREATE TABLE IF NOT EXISTS appointment_slots (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "doctor_id VARCHAR(50) NOT NULL, " +
                    "slot_date DATE NOT NULL, " +
                    "slot_time VARCHAR(20) NOT NULL, " +
                    "appointment_id INT, " +
                    "status VARCHAR(20) NOT NULL DEFAULT 'BOOKED', " +
                    "active_slot_key VARCHAR(120) UNIQUE, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (doctor_id) REFERENCES doctors(id), " +
                    "FOREIGN KEY (appointment_id) REFERENCES appointments(id))");
        }

        // Seed default Mon-Sat schedule (9 AM - 5 PM, 1 PM - 2 PM break, 30 min slots) for existing doctors
        try (PreparedStatement docs = conn.prepareStatement("SELECT id FROM doctors");
             ResultSet rs = docs.executeQuery();
             PreparedStatement check = conn.prepareStatement(
                     "SELECT 1 FROM doctor_availability WHERE doctor_id = ? AND day_of_week = ?");
             PreparedStatement insert = conn.prepareStatement(
                     "INSERT INTO doctor_availability (doctor_id, day_of_week, is_working, start_time, end_time, break_start, break_end, slot_duration_minutes) " +
                             "VALUES (?, ?, ?, '09:00', '17:00', '13:00', '14:00', 30)")) {
            while (rs.next()) {
                String docId = rs.getString("id");
                for (int day = 1; day <= 7; day++) {
                    check.setString(1, docId);
                    check.setInt(2, day);
                    try (ResultSet crs = check.executeQuery()) {
                        if (!crs.next()) {
                            insert.setString(1, docId);
                            insert.setInt(2, day);
                            insert.setBoolean(3, day <= 6); // Mon-Sat working, Sun off
                            insert.executeUpdate();
                        }
                    }
                }
            }
        }
    }

    private static void migrationV4(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS notifications (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "recipient_role VARCHAR(20) NOT NULL, " +
                    "recipient_id VARCHAR(50) NOT NULL, " +
                    "title VARCHAR(150) NOT NULL, " +
                    "message VARCHAR(1000) NOT NULL, " +
                    "type VARCHAR(40) NOT NULL DEFAULT 'INFO', " +
                    "reference_id INT, " +
                    "is_read BOOLEAN DEFAULT FALSE, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            stmt.execute("CREATE TABLE IF NOT EXISTS appointment_reminders (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "appointment_id INT NOT NULL, " +
                    "recipient_role VARCHAR(20) NOT NULL, " +
                    "recipient_email VARCHAR(150) NOT NULL, " +
                    "reminder_type VARCHAR(40) NOT NULL, " +
                    "subject VARCHAR(255) NOT NULL, " +
                    "body_html TEXT NOT NULL, " +
                    "scheduled_for TIMESTAMP NOT NULL, " +
                    "sent_at TIMESTAMP, " +
                    "status VARCHAR(20) NOT NULL DEFAULT 'PENDING', " +
                    "retry_count INT NOT NULL DEFAULT 0, " +
                    "last_error VARCHAR(500), " +
                    "dedup_key VARCHAR(200) UNIQUE NOT NULL, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (appointment_id) REFERENCES appointments(id))");
        }
    }

    private static void migrationV5(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS prescriptions (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "prescription_code VARCHAR(40) UNIQUE NOT NULL, " +
                    "appointment_id INT NOT NULL, " +
                    "doctor_id VARCHAR(50) NOT NULL, " +
                    "user_id INT NOT NULL, " +
                    "diagnosis TEXT NOT NULL, " +
                    "instructions TEXT, " +
                    "follow_up_date DATE, " +
                    "status VARCHAR(20) NOT NULL DEFAULT 'ISSUED', " +
                    "issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (appointment_id) REFERENCES appointments(id), " +
                    "FOREIGN KEY (doctor_id) REFERENCES doctors(id), " +
                    "FOREIGN KEY (user_id) REFERENCES users(id))");

            stmt.execute("CREATE TABLE IF NOT EXISTS prescription_medicines (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "prescription_id INT NOT NULL, " +
                    "medicine_name VARCHAR(150) NOT NULL, " +
                    "dosage VARCHAR(80), " +
                    "frequency VARCHAR(80), " +
                    "duration VARCHAR(80), " +
                    "notes VARCHAR(255), " +
                    "FOREIGN KEY (prescription_id) REFERENCES prescriptions(id))");

            stmt.execute("CREATE TABLE IF NOT EXISTS prescription_audit_logs (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "prescription_id INT NOT NULL, " +
                    "doctor_id VARCHAR(50) NOT NULL, " +
                    "action VARCHAR(30) NOT NULL, " +
                    "change_summary VARCHAR(500), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (prescription_id) REFERENCES prescriptions(id), " +
                    "FOREIGN KEY (doctor_id) REFERENCES doctors(id))");
        }
    }

    private static void migrationV6(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS consultations (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "appointment_id INT UNIQUE NOT NULL, " +
                    "doctor_id VARCHAR(50) NOT NULL, " +
                    "user_id INT NOT NULL, " +
                    "room_name VARCHAR(120) UNIQUE NOT NULL, " +
                    "meeting_url VARCHAR(255) NOT NULL, " +
                    "status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED', " +
                    "started_at TIMESTAMP, " +
                    "ended_at TIMESTAMP, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (appointment_id) REFERENCES appointments(id), " +
                    "FOREIGN KEY (doctor_id) REFERENCES doctors(id), " +
                    "FOREIGN KEY (user_id) REFERENCES users(id))");
        }
    }

    private static void migrationV7(Connection conn) throws SQLException {
        // BCrypt hash stored directly in the database (no plain-text password or hardcoded DAO bypass)
        String bcryptHash = "$2a$10$KEwp5SVKGlWhW6r/clX2e.ZgeK.yWnI7udy.nviRIkNYpoWXqXaPu";
        try (PreparedStatement check = conn.prepareStatement("SELECT id FROM admins WHERE username = ?")) {
            check.setString(1, "Arun");
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) {
                    try (PreparedStatement upd = conn.prepareStatement("UPDATE admins SET password = ? WHERE username = ?")) {
                        upd.setString(1, bcryptHash);
                        upd.setString(2, "Arun");
                        upd.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ins = conn.prepareStatement("INSERT INTO admins (username, password) VALUES (?, ?)")) {
                        ins.setString(1, "Arun");
                        ins.setString(2, bcryptHash);
                        ins.executeUpdate();
                    }
                }
            }
        }
    }

    private static void migrationV8(Connection conn) throws SQLException {
        addColumnIfMissing(conn, "doctors", "must_change_password", "BOOLEAN DEFAULT FALSE");

        // Assign unique firstname@gmail.com emails and BCrypt(firstname123) passwords to existing doctors
        java.util.List<String[]> existing = new java.util.ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT id, name FROM doctors ORDER BY id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                existing.add(new String[]{rs.getString("id"), rs.getString("name")});
            }
        }

        java.util.Set<String> usedEmails = new java.util.HashSet<>();
        try (PreparedStatement upd = conn.prepareStatement(
                "UPDATE doctors SET email = ?, password = ?, must_change_password = TRUE WHERE id = ?")) {
            for (String[] row : existing) {
                String docId = row[0];
                String docName = row[1];
                String firstName = DoctorCredentialUtil.extractFirstName(docName);
                int suffix = 1;
                String candidate = DoctorCredentialUtil.generateEmailFromFirstName(firstName, suffix);
                while (usedEmails.contains(candidate.toLowerCase())) {
                    suffix++;
                    candidate = DoctorCredentialUtil.generateEmailFromFirstName(firstName, suffix);
                }
                usedEmails.add(candidate.toLowerCase());

                String demoPass = DoctorCredentialUtil.generateDemoPassword(docName);
                upd.setString(1, candidate);
                upd.setString(2, PasswordUtil.hashPassword(demoPass));
                upd.setString(3, docId);
                upd.executeUpdate();
            }
        }
    }

    private static void migrationV9(Connection conn) throws SQLException {
        addColumnIfMissing(conn, "prescriptions", "prescription_file", "VARCHAR(500)");
    }

    private static void migrationV10(Connection conn) throws SQLException {
        addColumnIfMissing(conn, "appointments", "confirm_email_sent", "BOOLEAN DEFAULT FALSE");
        addColumnIfMissing(conn, "appointments", "reminder_1h_sent", "BOOLEAN DEFAULT FALSE");
        addColumnIfMissing(conn, "appointments", "reminder_start_sent", "BOOLEAN DEFAULT FALSE");
    }

    private static boolean tableExists(Connection conn, String tableName) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        for (String candidate : new String[]{tableName.toLowerCase(), tableName.toUpperCase()}) {
            try (ResultSet rs = meta.getTables(null, null, candidate, new String[]{"TABLE"})) {
                if (rs.next()) return true;
            }
        }
        return false;
    }

    private static boolean columnExists(Connection conn, String tableName, String columnName) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        for (String t : new String[]{tableName.toLowerCase(), tableName.toUpperCase()}) {
            for (String c : new String[]{columnName.toLowerCase(), columnName.toUpperCase()}) {
                try (ResultSet rs = meta.getColumns(null, null, t, c)) {
                    if (rs.next()) return true;
                }
            }
        }
        return false;
    }

    private static void addColumnIfMissing(Connection conn, String tableName, String columnName, String definition) throws SQLException {
        if (!columnExists(conn, tableName, columnName)) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + definition);
            }
        }
    }
}
