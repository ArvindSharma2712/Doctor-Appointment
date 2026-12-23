package com.prescripto.util;

import com.google.gson.Gson;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Simple Brevo email sender supporting BOTH:
 *   - Brevo SMTP key (xsmtpsib-...) via smtp-relay.brevo.com:587
 *   - Brevo HTTP API key (xkeysib-...) via https://api.brevo.com/v3/smtp/email
 *
 * Works on localhost with your verified Brevo Gmail sender (no custom domain required)
 * and delivers dynamically to ANY patient (users.email) and doctor (doctors.email).
 */
public class EmailService {
    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final Gson GSON = new Gson();
    private static Map<String, String> dotEnvCache;

    private static synchronized Map<String, String> loadDotEnv() {
        if (dotEnvCache != null) return dotEnvCache;
        Map<String, String> map = new LinkedHashMap<>();
        Path envPath = Paths.get(System.getProperty("user.dir"), ".env");
        if (Files.exists(envPath)) {
            try {
                for (String line : Files.readAllLines(envPath, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim().replace("\uFEFF", "");
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                    int eq = trimmed.indexOf('=');
                    if (eq <= 0) continue;
                    String key = trimmed.substring(0, eq).trim();
                    String val = trimmed.substring(eq + 1).trim();
                    if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                        val = val.substring(1, val.length() - 1);
                    }
                    if (!val.isEmpty()) map.put(key, val);
                }
            } catch (IOException ignored) {}
        }
        dotEnvCache = map;
        return dotEnvCache;
    }

    private String getConfig(String key) {
        String env = AppConfig.getEnv(key, null);
        if (env != null && !env.isEmpty()) return env;
        String fromFile = loadDotEnv().get(key);
        return (fromFile == null || fromFile.trim().isEmpty()) ? null : fromFile.trim();
    }

    public boolean isSmtpConfigured() {
        String key = getConfig("BREVO_API_KEY");
        String from = getConfig("EMAIL_FROM");
        return key != null && from != null && !from.contains("your-signup-gmail");
    }

    public void sendHtmlEmail(String toEmail, String subject, String htmlBody) throws MessagingException {
        String key = getConfig("BREVO_API_KEY");
        String fromEmail = getConfig("EMAIL_FROM");
        String fromName = getConfig("EMAIL_FROM_NAME");
        if (fromName == null) fromName = "Prescripto Healthcare";

        if (key == null || fromEmail == null || fromEmail.contains("your-signup-gmail")) {
            throw new MessagingException("Brevo not configured. Set BREVO_API_KEY and your real EMAIL_FROM in .env.");
        }
        if (toEmail == null || toEmail.trim().isEmpty()) {
            throw new MessagingException("Recipient email is missing.");
        }

        // If user provided a Brevo SMTP key (xsmtpsib-...), send via Brevo SMTP relay
        if (key.startsWith("xsmtpsib-")) {
            sendViaBrevoSmtp(key, fromEmail, fromName, toEmail.trim(), subject, htmlBody);
            return;
        }

        // Otherwise use Brevo HTTP API (xkeysib-...)
        sendViaBrevoApi(key, fromEmail, fromName, toEmail.trim(), subject, htmlBody);
    }

    private void sendViaBrevoSmtp(String smtpKey, String fromEmail, String fromName,
                                  String toEmail, String subject, String htmlBody) throws MessagingException {
        String host = getConfig("BREVO_SMTP_HOST");
        if (host == null) host = "smtp-relay.brevo.com";
        String port = getConfig("BREVO_SMTP_PORT");
        if (port == null) port = "587";
        String login = getConfig("BREVO_SMTP_LOGIN");
        if (login == null) {
            throw new MessagingException("BREVO_SMTP_LOGIN is required when using an xsmtpsib-... SMTP key.");
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(login, smtpKey);
            }
        });

        try {
            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(fromEmail, fromName, StandardCharsets.UTF_8.name()));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            msg.setSubject(subject, StandardCharsets.UTF_8.name());
            msg.setContent(htmlBody, "text/html; charset=UTF-8");
            Transport.send(msg);
        } catch (IOException e) {
            throw new MessagingException("Failed to build email sender address: " + e.getMessage(), e);
        }
    }

    private void sendViaBrevoApi(String apiKey, String fromEmail, String fromName,
                                 String toEmail, String subject, String htmlBody) throws MessagingException {
        Map<String, Object> sender = new LinkedHashMap<>();
        sender.put("name", fromName);
        sender.put("email", fromEmail);

        Map<String, Object> recipient = new LinkedHashMap<>();
        recipient.put("email", toEmail);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", sender);
        payload.put("to", Collections.singletonList(recipient));
        payload.put("subject", subject);
        payload.put("htmlContent", htmlBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BREVO_API_URL))
                .timeout(Duration.ofSeconds(15))
                .header("api-key", apiKey)
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code = response.statusCode();
            if (code < 200 || code >= 300) {
                throw new MessagingException("Brevo API error HTTP " + code + ": " + response.body());
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new MessagingException("Brevo API request failed: " + e.getMessage(), e);
        }
    }

    public static String wrapTemplate(String heading, String intro, String detailsHtml, String footerNote) {
        return "<!DOCTYPE html><html><body style=\"margin:0;padding:0;background:#f8fafc;font-family:Arial,sans-serif;color:#1f2937;\">" +
                "<div style=\"max-width:600px;margin:24px auto;background:#ffffff;border:1px solid #e5e7eb;border-radius:12px;overflow:hidden;\">" +
                "<div style=\"background:#5f6fff;color:#ffffff;padding:20px 28px;\">" +
                "<h2 style=\"margin:0;font-size:20px;\">Prescripto Healthcare</h2>" +
                "<p style=\"margin:4px 0 0;font-size:13px;opacity:0.9;\">Smart Doctor Appointment Management</p>" +
                "</div>" +
                "<div style=\"padding:24px 28px;\">" +
                "<h3 style=\"margin:0 0 12px;color:#111827;\">" + SecurityUtil.escapeHtml(heading) + "</h3>" +
                "<p style=\"margin:0 0 16px;line-height:1.6;color:#4b5563;\">" + SecurityUtil.escapeHtml(intro) + "</p>" +
                "<div style=\"background:#f8f9fd;border:1px solid #e5e7eb;border-radius:8px;padding:16px;margin-bottom:16px;\">" +
                detailsHtml +
                "</div>" +
                "<p style=\"margin:0;font-size:12px;color:#6b7280;\">" + SecurityUtil.escapeHtml(footerNote) + "</p>" +
                "</div>" +
                "<div style=\"background:#f8fafc;border-top:1px solid #e5e7eb;padding:14px 28px;font-size:11px;color:#9ca3af;text-align:center;\">" +
                "Timezone: " + SecurityUtil.escapeHtml(AppConfig.TIMEZONE_ID) + " &bull; Prescripto Automated Notification" +
                "</div></div></body></html>";
    }
}
