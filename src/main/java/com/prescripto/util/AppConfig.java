package com.prescripto.util;

import java.time.ZoneId;

public final class AppConfig {
    public static final String TIMEZONE_ID = getEnv("APP_TIMEZONE", "Asia/Kolkata");
    public static final ZoneId APP_ZONE = ZoneId.of(TIMEZONE_ID);

    private AppConfig() {}

    public static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.trim().isEmpty()) {
            value = System.getProperty(key);
        }
        return (value == null || value.trim().isEmpty()) ? defaultValue : value.trim();
    }

    public static int getIntEnv(String key, int defaultValue) {
        String value = getEnv(key, null);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static String getDbUrl() {
        String defaultPath = System.getProperty("user.home").replace("\\", "/") + "/prescripto_db";
        String defaultUrl = "jdbc:h2:" + defaultPath + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE";
        return getEnv("PRESCRIPTO_DB_URL", defaultUrl);
    }

    public static String getDbUser() {
        return getEnv("PRESCRIPTO_DB_USER", "sa");
    }

    public static String getDbPassword() {
        return getEnv("PRESCRIPTO_DB_PASSWORD", "");
    }

    public static String getAppBaseUrl() {
        return getEnv("APP_BASE_URL", "http://localhost:8080/doctor-appointment");
    }

    public static String getJitsiDomain() {
        return getEnv("JITSI_DOMAIN", "meet.jit.si");
    }
}
