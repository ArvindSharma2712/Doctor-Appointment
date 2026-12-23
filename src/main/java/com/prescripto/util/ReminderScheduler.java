package com.prescripto.util;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.ReminderDAO;
import com.prescripto.model.Appointment;
import com.prescripto.model.AppointmentReminder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Independent backend scheduler processing booking confirmations, 1-hour reminders,
 * and appointment-start notifications in Asia/Kolkata timezone.
 *
 * Configurable env vars:
 *   REMINDER_POLL_SECONDS          (default 30)
 *   REMINDER_TEST_MODE             (true/false, default false)
 *   REMINDER_TEST_1H_OFFSET_SEC    (default 60 when test mode enabled)
 *   REMINDER_TEST_START_OFFSET_SEC (default 120 when test mode enabled)
 */
public final class ReminderScheduler {
    private static ScheduledExecutorService scheduler;
    private static final ReminderDAO reminderDAO = new ReminderDAO();
    private static final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private static final EmailService emailService = new EmailService();

    private ReminderScheduler() {}

    public static synchronized void start() {
        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }
        int pollSeconds = Math.max(5, AppConfig.getIntEnv("REMINDER_POLL_SECONDS", 30));
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "PrescriptoReminderScheduler");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            try {
                processDueRemindersNow();
            } catch (Throwable t) {
                System.err.println("[ReminderScheduler] Error: " + t.getMessage());
            }
        }, 5, pollSeconds, TimeUnit.SECONDS);
        System.out.println("[ReminderScheduler] Started (poll=" + pollSeconds + "s, tz=" + AppConfig.TIMEZONE_ID
                + ", smtpConfigured=" + emailService.isSmtpConfigured()
                + ", testMode=" + isTestMode() + ").");
    }

    public static boolean isTestMode() {
        return "true".equalsIgnoreCase(AppConfig.getEnv("REMINDER_TEST_MODE", "false"));
    }

    public static void triggerImmediateAsync() {
        Thread t = new Thread(() -> {
            try {
                processDueRemindersNow();
            } catch (Throwable ex) {
                System.err.println("[Email] Immediate dispatch error: " + ex.getMessage());
            }
        }, "PrescriptoImmediateEmail");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    public static int processDueRemindersNow() {
        return processDueRemindersNow(emailService);
    }

    public static int processDueRemindersNow(EmailService service) {
        LocalDateTime now = LocalDateTime.now(AppConfig.APP_ZONE);
        List<AppointmentReminder> due = reminderDAO.getDueReminders(now, 25);
        int sentCount = 0;

        for (AppointmentReminder r : due) {
            // Double-check live appointment status before sending scheduled reminders
            if (isScheduledReminderType(r.getReminderType())) {
                Appointment appt = appointmentDAO.getAppointmentById(r.getAppointmentId());
                if (appt == null || isStoppedStatus(appt.getStatus())) {
                    reminderDAO.markCancelled(r.getId(), "Stopped: appointment status is "
                            + (appt == null ? "DELETED" : appt.getStatus()));
                    System.out.println("[Email] CANCELLED id=" + r.getId()
                            + " appt=#" + r.getAppointmentId() + " type=" + r.getReminderType()
                            + " reason=status_stopped");
                    continue;
                }
            }

            try {
                service.sendHtmlEmail(r.getRecipientEmail(), r.getSubject(), r.getBodyHtml());
                reminderDAO.markSent(r.getId(), r.getAppointmentId(), r.getReminderType(), now);
                sentCount++;
                System.out.println("[Email] SENT id=" + r.getId()
                        + " appt=#" + r.getAppointmentId()
                        + " role=" + r.getRecipientRole()
                        + " type=" + r.getReminderType()
                        + " to=" + r.getRecipientEmail());
            } catch (Exception e) {
                reminderDAO.markFailed(r.getId(), e.getMessage());
                System.err.println("[Email] FAILED id=" + r.getId()
                        + " appt=#" + r.getAppointmentId()
                        + " type=" + r.getReminderType()
                        + " retry=" + (r.getRetryCount() + 1) + "/" + ReminderDAO.MAX_RETRIES
                        + " to=" + r.getRecipientEmail()
                        + " err=" + e.getMessage());
            }
        }
        return sentCount;
    }

    private static boolean isScheduledReminderType(String type) {
        return "REMINDER_24H".equals(type) || "REMINDER_1H".equals(type) || "REMINDER_START".equals(type);
    }

    private static boolean isStoppedStatus(String status) {
        if (status == null) return false;
        String up = status.toUpperCase(Locale.ENGLISH);
        return "CANCELLED".equals(up) || "REJECTED".equals(up) || "RESCHEDULED".equals(up) || "COMPLETED".equals(up);
    }
}
