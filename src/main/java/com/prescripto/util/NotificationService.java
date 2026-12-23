package com.prescripto.util;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.ConsultationDAO;
import com.prescripto.dao.DoctorDAO;
import com.prescripto.dao.NotificationDAO;
import com.prescripto.dao.PrescriptionDAO;
import com.prescripto.dao.ReminderDAO;
import com.prescripto.model.Appointment;
import com.prescripto.model.Consultation;
import com.prescripto.model.Doctor;
import com.prescripto.model.Prescription;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Coordinates in-app notifications and persistent email scheduling for:
 *   1. Immediate Booking Confirmation (Patient & Doctor)
 *   2. One-Hour-Before Reminder (Patient & Doctor)
 *   3. Appointment Starting-Time Notification (Patient & Doctor)
 *   4. Cancellation, Rescheduling, and Prescription Issuance
 */
public final class NotificationService {
    private static final DateTimeFormatter DISPLAY_TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final ReminderDAO reminderDAO = new ReminderDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final ConsultationDAO consultationDAO = new ConsultationDAO();
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final PrescriptionDAO prescriptionDAO = new PrescriptionDAO();

    public void onAppointmentBooked(int appointmentId) {
        Appointment appt = appointmentDAO.getAppointmentById(appointmentId);
        if (appt == null) return;
        Doctor doc = doctorDAO.getDoctorById(appt.getDoctorId());
        String docEmail = doc != null ? doc.getEmail() : null;
        String mode = "ONLINE".equalsIgnoreCase(appt.getConsultationType()) ? "Online Consultation" : "In-Clinic Visit";

        String locationHtml = buildLocationHtml(appt, doc);
        LocalDateTime now = LocalDateTime.now(AppConfig.APP_ZONE);

        // In-app notifications
        notificationDAO.createNotification("PATIENT", String.valueOf(appt.getUserId()),
                "Appointment Booked",
                "Your appointment (#" + appt.getId() + ") with " + appt.getDoctorName() + " is scheduled for " + appt.getAppointmentDate() + " at " + appt.getAppointmentTime() + ".",
                "BOOKING", appt.getId());
        notificationDAO.createNotification("DOCTOR", appt.getDoctorId(),
                "New Appointment Booking",
                appt.getUserName() + " (" + appt.getUserEmail() + ") booked Appointment #" + appt.getId() + " on " + appt.getAppointmentDate() + " at " + appt.getAppointmentTime() + ".",
                "BOOKING", appt.getId());

        // 1. Immediate Booking Confirmation — Patient
        String patientDetails = "<p style='margin:4px 0'><strong>Appointment ID:</strong> #" + appt.getId() + "</p>" +
                "<p style='margin:4px 0'><strong>Doctor:</strong> " + SecurityUtil.escapeHtml(appt.getDoctorName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Specialization:</strong> " + SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(appt.getDoctorSpeciality())) + "</p>" +
                "<p style='margin:4px 0'><strong>Date &amp; Time:</strong> " + SecurityUtil.escapeHtml(appt.getAppointmentDate()) + " at " + SecurityUtil.escapeHtml(appt.getAppointmentTime()) + "</p>" +
                "<p style='margin:4px 0'><strong>Mode:</strong> " + mode + "</p>" +
                "<p style='margin:4px 0'><strong>Status:</strong> " + SecurityUtil.escapeHtml(appt.getStatus()) + "</p>" +
                locationHtml;

        String pHtml = EmailService.wrapTemplate("Appointment Successfully Booked!",
                "Hello " + appt.getUserName() + ", your doctor appointment has been confirmed in Prescripto.",
                patientDetails,
                "You will receive a reminder one hour before and when your appointment time starts.");
        reminderDAO.scheduleReminder(appt.getId(), "PATIENT", appt.getUserEmail(), "BOOKING_CONFIRM",
                "Appointment Successfully Booked!", pHtml, now,
                appt.getId() + "|PATIENT|BOOKING_CONFIRM");

        // 1. Immediate Booking Confirmation — Doctor
        String doctorDetails = "<p style='margin:4px 0'><strong>Appointment ID:</strong> #" + appt.getId() + "</p>" +
                "<p style='margin:4px 0'><strong>Patient:</strong> " + SecurityUtil.escapeHtml(appt.getUserName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Patient Email:</strong> " + SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(appt.getUserEmail())) + "</p>" +
                "<p style='margin:4px 0'><strong>Date &amp; Time:</strong> " + SecurityUtil.escapeHtml(appt.getAppointmentDate()) + " at " + SecurityUtil.escapeHtml(appt.getAppointmentTime()) + "</p>" +
                "<p style='margin:4px 0'><strong>Mode:</strong> " + mode + "</p>" +
                (appt.getReason() != null && !appt.getReason().isEmpty()
                        ? "<p style='margin:4px 0'><strong>Notes/Reason:</strong> " + SecurityUtil.escapeHtml(appt.getReason()) + "</p>" : "") +
                locationHtml;

        String dHtml = EmailService.wrapTemplate("New Appointment Booking!",
                "Hello " + appt.getDoctorName() + ", a new appointment has been scheduled with you.",
                doctorDetails,
                "Log in to your Doctor Dashboard to review or manage this appointment.");
        reminderDAO.scheduleReminder(appt.getId(), "DOCTOR", docEmail, "BOOKING_CONFIRM",
                "New Appointment Booking!", dHtml, now,
                appt.getId() + "|DOCTOR|BOOKING_CONFIRM");

        // 2 & 3. Schedule 1-Hour Reminder & Starting-Time Notification (with fast test mode support)
        scheduleReminderPair(appt, doc, docEmail, locationHtml, now);

        // Trigger immediate async delivery of booking confirmation
        ReminderScheduler.triggerImmediateAsync();
    }

    public void onAppointmentCancelled(int appointmentId, String cancelledByRole) {
        Appointment appt = appointmentDAO.getAppointmentById(appointmentId);
        if (appt == null) return;
        Doctor doc = doctorDAO.getDoctorById(appt.getDoctorId());
        String docEmail = doc != null ? doc.getEmail() : null;
        LocalDateTime now = LocalDateTime.now(AppConfig.APP_ZONE);

        reminderDAO.cancelOutdatedReminders(appointmentId);
        consultationDAO.cancelConsultation(appointmentId);

        String details = "<p style='margin:4px 0'><strong>Appointment ID:</strong> #" + appt.getId() + "</p>" +
                "<p style='margin:4px 0'><strong>Doctor:</strong> " + SecurityUtil.escapeHtml(appt.getDoctorName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Patient:</strong> " + SecurityUtil.escapeHtml(appt.getUserName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Original Slot:</strong> " + SecurityUtil.escapeHtml(appt.getAppointmentDate()) + " at " + SecurityUtil.escapeHtml(appt.getAppointmentTime()) + "</p>";

        notificationDAO.createNotification("PATIENT", String.valueOf(appt.getUserId()),
                "Appointment Cancelled",
                "Your appointment (#" + appt.getId() + ") with " + appt.getDoctorName() + " was cancelled.",
                "CANCELLED", appt.getId());
        notificationDAO.createNotification("DOCTOR", appt.getDoctorId(),
                "Appointment Cancelled",
                "Appointment #" + appt.getId() + " with " + appt.getUserName() + " was cancelled.",
                "CANCELLED", appt.getId());

        String pHtml = EmailService.wrapTemplate("Appointment Cancelled",
                "Your appointment has been cancelled (" + cancelledByRole + "). All future reminders have been stopped.", details,
                "You may book a new slot anytime from Prescripto.");
        reminderDAO.scheduleReminder(appt.getId(), "PATIENT", appt.getUserEmail(), "CANCELLED",
                "Appointment Cancelled #" + appt.getId() + " - " + appt.getDoctorName(), pHtml, now,
                appt.getId() + "|PATIENT|CANCELLED");

        String dHtml = EmailService.wrapTemplate("Appointment Cancelled",
                "An appointment slot has been released after cancellation.", details,
                "Your schedule and reminders have been updated automatically.");
        reminderDAO.scheduleReminder(appt.getId(), "DOCTOR", docEmail, "CANCELLED",
                "Appointment Cancelled #" + appt.getId() + ": " + appt.getUserName(), dHtml, now,
                appt.getId() + "|DOCTOR|CANCELLED");

        ReminderScheduler.triggerImmediateAsync();
    }

    public void onAppointmentRescheduled(int oldAppointmentId, int newAppointmentId) {
        reminderDAO.cancelOutdatedReminders(oldAppointmentId);
        consultationDAO.cancelConsultation(oldAppointmentId);

        Appointment newAppt = appointmentDAO.getAppointmentById(newAppointmentId);
        if (newAppt == null) return;
        Doctor doc = doctorDAO.getDoctorById(newAppt.getDoctorId());
        String docEmail = doc != null ? doc.getEmail() : null;
        String locationHtml = buildLocationHtml(newAppt, doc);
        LocalDateTime now = LocalDateTime.now(AppConfig.APP_ZONE);

        String details = "<p style='margin:4px 0'><strong>New Appointment ID:</strong> #" + newAppt.getId() + " (replaces #" + oldAppointmentId + ")</p>" +
                "<p style='margin:4px 0'><strong>Doctor:</strong> " + SecurityUtil.escapeHtml(newAppt.getDoctorName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Patient:</strong> " + SecurityUtil.escapeHtml(newAppt.getUserName()) + "</p>" +
                "<p style='margin:4px 0'><strong>New Date &amp; Time:</strong> " + SecurityUtil.escapeHtml(newAppt.getAppointmentDate()) + " at " + SecurityUtil.escapeHtml(newAppt.getAppointmentTime()) + "</p>" +
                locationHtml;

        notificationDAO.createNotification("PATIENT", String.valueOf(newAppt.getUserId()),
                "Appointment Rescheduled",
                "Your appointment moved to " + newAppt.getAppointmentDate() + " at " + newAppt.getAppointmentTime() + " (#" + newAppt.getId() + ").",
                "RESCHEDULED", newAppt.getId());
        notificationDAO.createNotification("DOCTOR", newAppt.getDoctorId(),
                "Appointment Rescheduled",
                newAppt.getUserName() + " rescheduled to " + newAppt.getAppointmentDate() + " at " + newAppt.getAppointmentTime() + " (#" + newAppt.getId() + ").",
                "RESCHEDULED", newAppt.getId());

        String pHtml = EmailService.wrapTemplate("Appointment Rescheduled",
                "Your appointment has been rescheduled. Previous reminders have been cancelled and new ones scheduled.", details,
                "Please be ready for your updated slot.");
        reminderDAO.scheduleReminder(newAppt.getId(), "PATIENT", newAppt.getUserEmail(), "RESCHEDULED",
                "Appointment Rescheduled #" + newAppt.getId() + " - " + newAppt.getDoctorName(), pHtml, now,
                newAppt.getId() + "|PATIENT|RESCHEDULED");

        String dHtml = EmailService.wrapTemplate("Appointment Rescheduled",
                "A patient has rescheduled their appointment with you.", details,
                "The previous slot has been released.");
        reminderDAO.scheduleReminder(newAppt.getId(), "DOCTOR", docEmail, "RESCHEDULED",
                "Appointment Rescheduled #" + newAppt.getId() + ": " + newAppt.getUserName(), dHtml, now,
                newAppt.getId() + "|DOCTOR|RESCHEDULED");

        scheduleReminderPair(newAppt, doc, docEmail, locationHtml, now);
        ReminderScheduler.triggerImmediateAsync();
    }

    public void onAppointmentCompleted(int appointmentId) {
        reminderDAO.cancelOutdatedReminders(appointmentId);
    }

    public void onPrescriptionIssued(int prescriptionId, boolean isAmendment) {
        Prescription rx = prescriptionDAO.getPrescriptionById(prescriptionId);
        if (rx == null) return;
        LocalDateTime now = LocalDateTime.now(AppConfig.APP_ZONE);
        String actionLabel = isAmendment ? "Amended" : "Issued";

        notificationDAO.createNotification("PATIENT", String.valueOf(rx.getUserId()),
                "Prescription " + actionLabel,
                rx.getDoctorName() + " has " + actionLabel.toLowerCase() + " your prescription (" + rx.getPrescriptionCode() + ") for Appointment #" + rx.getAppointmentId() + ".",
                "PRESCRIPTION", rx.getId());

        String details = "<p style='margin:4px 0'><strong>Prescription Code:</strong> " + SecurityUtil.escapeHtml(rx.getPrescriptionCode()) + "</p>" +
                "<p style='margin:4px 0'><strong>Appointment ID:</strong> #" + rx.getAppointmentId() + "</p>" +
                "<p style='margin:4px 0'><strong>Doctor:</strong> " + SecurityUtil.escapeHtml(rx.getDoctorName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Diagnosis:</strong> " + SecurityUtil.escapeHtml(rx.getDiagnosis()) + "</p>" +
                "<p style='margin:4px 0'><strong>Medicines:</strong> " + rx.getMedicines().size() + " item(s)</p>";

        String html = EmailService.wrapTemplate("Digital Prescription " + actionLabel,
                "Hello " + rx.getPatientName() + ", your prescription is ready to view and download as PDF.",
                details, "Sign in to your Prescripto account to download the official PDF.");

        String dedupKey = rx.getId() + "|PATIENT|PRESCRIPTION_" + (isAmendment ? "AMEND_" + System.currentTimeMillis() : "ISSUED");
        reminderDAO.scheduleReminder(rx.getAppointmentId(), "PATIENT", rx.getPatientEmail(),
                "PRESCRIPTION_ISSUED",
                "Prescription " + actionLabel + " - " + rx.getPrescriptionCode(),
                html, now, dedupKey);

        ReminderScheduler.triggerImmediateAsync();
    }

    private void scheduleReminderPair(Appointment appt, Doctor doc, String docEmail, String locationHtml, LocalDateTime now) {
        LocalDateTime oneHourAt;
        LocalDateTime startAt;

        if (ReminderScheduler.isTestMode()) {
            int offset1hSec = AppConfig.getIntEnv("REMINDER_TEST_1H_OFFSET_SEC", 60);
            int offsetStartSec = AppConfig.getIntEnv("REMINDER_TEST_START_OFFSET_SEC", 120);
            oneHourAt = now.plusSeconds(Math.max(1, offset1hSec));
            startAt = now.plusSeconds(Math.max(2, offsetStartSec));
        } else {
            LocalDateTime apptDateTime = parseAppointmentDateTime(appt.getAppointmentDate(), appt.getAppointmentTime());
            if (apptDateTime == null) return;
            oneHourAt = apptDateTime.minusHours(1);
            startAt = apptDateTime;
        }

        String commonDetails = "<p style='margin:4px 0'><strong>Appointment ID:</strong> #" + appt.getId() + "</p>" +
                "<p style='margin:4px 0'><strong>Patient:</strong> " + SecurityUtil.escapeHtml(appt.getUserName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Doctor:</strong> " + SecurityUtil.escapeHtml(appt.getDoctorName()) + "</p>" +
                "<p style='margin:4px 0'><strong>Date:</strong> " + SecurityUtil.escapeHtml(appt.getAppointmentDate()) + "</p>" +
                "<p style='margin:4px 0'><strong>Time:</strong> " + SecurityUtil.escapeHtml(appt.getAppointmentTime()) + "</p>" +
                locationHtml;

        // 2. One-Hour-Before Reminder
        if (oneHourAt.isAfter(now)) {
            String sub1h = "Your Appointment Starts in One Hour!";
            String p1h = EmailService.wrapTemplate(sub1h,
                    "Hello " + appt.getUserName() + ", please be ready for your upcoming consultation in one hour.",
                    commonDetails, "Arrive at the clinic or join online a few minutes early.");
            reminderDAO.scheduleReminder(appt.getId(), "PATIENT", appt.getUserEmail(), "REMINDER_1H",
                    sub1h, p1h, oneHourAt, appt.getId() + "|PATIENT|REMINDER_1H");

            String d1h = EmailService.wrapTemplate(sub1h,
                    "Hello " + appt.getDoctorName() + ", your scheduled appointment with " + appt.getUserName() + " starts in one hour.",
                    commonDetails, "Open your Doctor Dashboard to prepare for the consultation.");
            reminderDAO.scheduleReminder(appt.getId(), "DOCTOR", docEmail, "REMINDER_1H",
                    sub1h, d1h, oneHourAt, appt.getId() + "|DOCTOR|REMINDER_1H");
        }

        // 3. Appointment Starting-Time Notification
        if (startAt.isAfter(now)) {
            String subStart = "Your Appointment Has Started!";
            boolean isOnline = "ONLINE".equalsIgnoreCase(appt.getConsultationType());
            String instruction = isOnline
                    ? "Your scheduled online consultation slot has started. Please join using the consultation link above (login required)."
                    : "Your scheduled in-clinic appointment slot has started. Please proceed to the clinic reception at the address above.";

            String pStart = EmailService.wrapTemplate(subStart,
                    "Hello " + appt.getUserName() + ", " + instruction,
                    commonDetails, "Thank you for choosing Prescripto Healthcare.");
            reminderDAO.scheduleReminder(appt.getId(), "PATIENT", appt.getUserEmail(), "REMINDER_START",
                    subStart, pStart, startAt, appt.getId() + "|PATIENT|REMINDER_START");

            String dStart = EmailService.wrapTemplate(subStart,
                    "Hello " + appt.getDoctorName() + ", your appointment slot with " + appt.getUserName() + " has started now.",
                    commonDetails, instruction);
            reminderDAO.scheduleReminder(appt.getId(), "DOCTOR", docEmail, "REMINDER_START",
                    subStart, dStart, startAt, appt.getId() + "|DOCTOR|REMINDER_START");
        }
    }

    private String buildLocationHtml(Appointment appt, Doctor doc) {
        if ("ONLINE".equalsIgnoreCase(appt.getConsultationType())) {
            Consultation c = consultationDAO.createOrGetForAppointment(appt);
            if (c != null) {
                String joinUrl = AppConfig.getAppBaseUrl() + "/consultation?appointmentId=" + appt.getId();
                return "<p style='margin:6px 0'><strong>Online Consultation Link:</strong> <a href='" +
                        SecurityUtil.escapeHtml(joinUrl) + "'>Join Consultation Room</a> (login required)</p>";
            }
            return "<p style='margin:6px 0'><strong>Mode:</strong> Online Consultation (available from My Appointments)</p>";
        }
        String addr1 = doc != null ? SecurityUtil.trimToEmpty(doc.getAddressLine1()) : SecurityUtil.trimToEmpty(appt.getDoctorAddressLine1());
        String addr2 = doc != null ? SecurityUtil.trimToEmpty(doc.getAddressLine2()) : SecurityUtil.trimToEmpty(appt.getDoctorAddressLine2());
        String fullAddr = (addr1 + (addr2.isEmpty() ? "" : ", " + addr2)).trim();
        return fullAddr.isEmpty() ? "" : "<p style='margin:6px 0'><strong>Clinic Address:</strong> " + SecurityUtil.escapeHtml(fullAddr) + "</p>";
    }

    private LocalDateTime parseAppointmentDateTime(String dateStr, String timeStr) {
        try {
            LocalDate date = LocalDate.parse(dateStr.trim());
            LocalTime time = LocalTime.parse(timeStr.trim().toUpperCase(Locale.ENGLISH), DISPLAY_TIME_FMT);
            return LocalDateTime.of(date, time);
        } catch (Exception e) {
            return null;
        }
    }
}
