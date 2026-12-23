package com.prescripto.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

public final class SecurityUtil {
    public static final String CSRF_SESSION_ATTR = "prescriptoCsrfToken";
    public static final String CSRF_PARAM_NAME = "csrfToken";
    public static final String CSRF_HEADER_NAME = "X-CSRF-Token";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Set<String> ALLOWED_IMAGE_MIME_TYPES = new HashSet<>(Arrays.asList(
            "image/png", "image/jpeg", "image/jpg", "image/webp", "image/gif", "image/svg+xml"
    ));
    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg"
    ));
    private static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L; // 5 MB

    private SecurityUtil() {}

    public static String escapeHtml(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#x27;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String safeImageSrc(String imageValue) {
        if (imageValue == null || imageValue.trim().isEmpty()) {
            return "images/doc1.png";
        }
        String trimmed = imageValue.trim();
        if (trimmed.startsWith("data:image/")) {
            return escapeHtml(trimmed);
        }
        return "images/" + escapeHtml(trimmed);
    }

    public static String generateToken(int byteLength) {
        byte[] bytes = new byte[byteLength];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String getOrCreateCsrfToken(HttpSession session) {
        Object existing = session.getAttribute(CSRF_SESSION_ATTR);
        if (existing instanceof String && !((String) existing).isEmpty()) {
            return (String) existing;
        }
        String token = generateToken(32);
        session.setAttribute(CSRF_SESSION_ATTR, token);
        return token;
    }

    public static String getCsrfToken(HttpServletRequest request) {
        return getOrCreateCsrfToken(request.getSession(true));
    }

    public static boolean isValidCsrfToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return false;
        Object expectedObj = session.getAttribute(CSRF_SESSION_ATTR);
        if (!(expectedObj instanceof String)) return false;
        String expected = (String) expectedObj;

        String provided = request.getHeader(CSRF_HEADER_NAME);
        if (provided == null || provided.isEmpty()) {
            provided = request.getParameter(CSRF_PARAM_NAME);
        }
        if (provided == null || provided.isEmpty()) {
            return false;
        }
        return constantTimeEquals(expected, provided);
    }

    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static boolean isValidImageExtension(String filename) {
        if (filename == null || filename.trim().isEmpty()) return false;
        String lower = filename.toLowerCase();
        int dot = lower.lastIndexOf('.');
        if (dot < 0) return false;
        return ALLOWED_IMAGE_EXTENSIONS.contains(lower.substring(dot));
    }

    public static boolean isValidImageUpload(String filename, String contentType, long size) {
        if (size <= 0 || size > MAX_IMAGE_BYTES) return false;
        if (!isValidImageExtension(filename)) return false;
        if (contentType == null) return false;
        String normalized = contentType.toLowerCase().trim();
        return ALLOWED_IMAGE_MIME_TYPES.contains(normalized);
    }

    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        String trimmed = email.trim();
        return trimmed.length() >= 5 && trimmed.length() <= 100
                && trimmed.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    public static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static boolean isSafeRelativeRedirect(String path) {
        if (path == null || path.isEmpty()) return false;
        return !path.startsWith("http://") && !path.startsWith("https://")
                && !path.startsWith("//") && !path.contains("\r") && !path.contains("\n");
    }
}
