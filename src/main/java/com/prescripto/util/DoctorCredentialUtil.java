package com.prescripto.util;

import java.util.Locale;

/**
 * Generates normalized demo-mode doctor login emails and default passwords from the doctor's first name.
 * Examples:
 *   "Arvind Sharma"     -> firstName="arvind", email="arvind@gmail.com", password="arvind123"
 *   "Dr. Priya Singh"   -> firstName="priya",  email="priya@gmail.com",  password="priya123"
 */
public final class DoctorCredentialUtil {

    private DoctorCredentialUtil() {}

    public static String extractFirstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "doctor";
        }
        String cleaned = fullName.trim()
                .replaceFirst("(?i)^dr\\.?\\s+", "")
                .trim();
        if (cleaned.isEmpty()) {
            return "doctor";
        }
        String firstToken = cleaned.split("\\s+")[0];
        String alphaNum = firstToken.toLowerCase(Locale.ENGLISH).replaceAll("[^a-z0-9]", "");
        return alphaNum.isEmpty() ? "doctor" : alphaNum;
    }

    public static String generateEmailFromFirstName(String firstName, int suffix) {
        String base = (firstName == null || firstName.isEmpty()) ? "doctor" : firstName.toLowerCase(Locale.ENGLISH);
        return (suffix <= 1 ? base : base + suffix) + "@gmail.com";
    }

    public static String generateDemoPassword(String fullName) {
        return extractFirstName(fullName) + "123";
    }
}
