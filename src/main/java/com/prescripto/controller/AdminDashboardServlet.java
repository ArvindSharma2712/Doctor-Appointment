package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.AvailabilityDAO;
import com.prescripto.dao.ClinicSettingsDAO;
import com.prescripto.dao.ConsultationDAO;
import com.prescripto.dao.DoctorDAO;
import com.prescripto.dao.PrescriptionDAO;
import com.prescripto.dao.ReminderDAO;
import com.prescripto.dao.UserDAO;
import com.prescripto.model.Appointment;
import com.prescripto.model.Doctor;
import com.prescripto.util.DoctorCredentialUtil;
import com.prescripto.util.NotificationService;
import com.prescripto.util.SecurityUtil;
import com.prescripto.util.SpecializationCatalog;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@WebServlet("/adminDashboard")
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024,      // 1 MB
        maxFileSize = 1024 * 1024 * 5,        // 5 MB
        maxRequestSize = 1024 * 1024 * 10     // 10 MB
)
public class AdminDashboardServlet extends HttpServlet {
    private static final Set<String> ALLOWED_ADMIN_STATUSES = new HashSet<>(Arrays.asList(
            "Pending", "Confirmed", "Completed", "Cancelled"
    ));

    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final AvailabilityDAO availabilityDAO = new AvailabilityDAO();
    private final ConsultationDAO consultationDAO = new ConsultationDAO();
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final UserDAO userDAO = new UserDAO();
    private final ReminderDAO reminderDAO = new ReminderDAO();
    private final PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
    private final ClinicSettingsDAO clinicSettingsDAO = new ClinicSettingsDAO();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("admin") == null) {
            response.sendRedirect("admin-login.jsp");
            return;
        }

        List<Appointment> allAppointments = appointmentDAO.getAllAppointments();
        String view = request.getParameter("view");
        if (view == null || view.trim().isEmpty()) {
            view = "dashboard";
        }

        if ("doctors".equals(view)) {
            String filterSpec = SecurityUtil.trimToNull(request.getParameter("speciality"));
            List<Doctor> docs = (filterSpec != null)
                    ? doctorDAO.searchDoctors(null, filterSpec)
                    : doctorDAO.getAllDoctors();
            request.setAttribute("doctors", docs);
            request.setAttribute("filterSpeciality", filterSpec);
            request.setAttribute("specializations", SpecializationCatalog.getAll());
        } else if ("add-doctor".equals(view)) {
            request.setAttribute("specializations", SpecializationCatalog.getAll());
        } else if ("availability".equals(view)) {
            request.setAttribute("doctors", doctorDAO.getAllDoctors());
            request.setAttribute("upcomingBlocks", availabilityDAO.getAllUpcomingBlockedDates());
        } else if ("reminders".equals(view)) {
            request.setAttribute("reminders", reminderDAO.getRecentReminders(100));
            request.setAttribute("reminderStats", reminderDAO.getStatusCounts());
        } else if ("prescriptions".equals(view)) {
            request.setAttribute("prescriptions", prescriptionDAO.getAllPrescriptions());
        } else if ("consultations".equals(view)) {
            request.setAttribute("consultations", consultationDAO.getAllConsultations());
        } else if ("patients".equals(view)) {
            request.setAttribute("patients", userDAO.getAllUsers());
        } else if ("reports".equals(view)) {
            request.setAttribute("periodReports", clinicSettingsDAO.getAllPeriodReports());
            request.setAttribute("specialityCounts", clinicSettingsDAO.getSpecialityCounts());
        } else if ("settings".equals(view)) {
            request.setAttribute("clinicSettings", clinicSettingsDAO.getAllSettings());
        }

        request.setAttribute("view", view);
        request.setAttribute("appointments", allAppointments);
        request.setAttribute("doctorCount", doctorDAO.getDoctorCount());
        request.setAttribute("appointmentCount", appointmentDAO.getAppointmentCount());
        request.setAttribute("patientCount", userDAO.getUserCount());

        request.getRequestDispatcher("admin-dashboard.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("admin") == null) {
            response.sendRedirect("admin-login.jsp");
            return;
        }

        String action = request.getParameter("action");
        if ("updateStatus".equals(action)) {
            try {
                int appointmentId = Integer.parseInt(request.getParameter("appointmentId"));
                String status = SecurityUtil.trimToNull(request.getParameter("status"));
                if (status != null && ALLOWED_ADMIN_STATUSES.contains(status)) {
                    boolean updated = appointmentDAO.updateStatus(appointmentId, status);
                    if (updated && "Cancelled".equalsIgnoreCase(status)) {
                        notificationService.onAppointmentCancelled(appointmentId, "by admin");
                    } else if (updated && "Completed".equalsIgnoreCase(status)) {
                        notificationService.onAppointmentCompleted(appointmentId);
                    }
                }
            } catch (NumberFormatException ignored) {}
            response.sendRedirect("adminDashboard?view=appointments");
            return;
        } else if ("deleteAppointment".equals(action)) {
            try {
                int appointmentId = Integer.parseInt(request.getParameter("appointmentId"));
                appointmentDAO.deleteAppointment(appointmentId);
            } catch (NumberFormatException ignored) {}
            response.sendRedirect("adminDashboard?view=appointments");
            return;
        } else if ("toggleDoctorActive".equals(action)) {
            String doctorId = SecurityUtil.trimToNull(request.getParameter("doctorId"));
            boolean active = "true".equalsIgnoreCase(request.getParameter("active"));
            if (doctorId != null) {
                doctorDAO.setDoctorActive(doctorId, active);
            }
            response.sendRedirect("adminDashboard?view=doctors");
            return;
        } else if ("addDoctor".equals(action)) {
            String name = SecurityUtil.trimToNull(request.getParameter("name"));
            String rawEmail = SecurityUtil.trimToNull(request.getParameter("email"));
            String rawPassword = request.getParameter("password");
            String feesStr = request.getParameter("fees");

            if (name == null) {
                response.sendRedirect("adminDashboard?view=add-doctor&error=invalid");
                return;
            }

            // Automatic demo-mode credential generation from doctor's first name when left blank
            String email = (rawEmail != null && SecurityUtil.isValidEmail(rawEmail))
                    ? rawEmail.toLowerCase()
                    : doctorDAO.generateUniqueDoctorEmail(name);
            boolean autoPassword = (rawPassword == null || rawPassword.trim().isEmpty());
            String password = autoPassword ? DoctorCredentialUtil.generateDemoPassword(name) : rawPassword;

            int fees = 0;
            try {
                fees = Math.max(0, Integer.parseInt(feesStr));
            } catch (NumberFormatException e) {
                response.sendRedirect("adminDashboard?view=add-doctor&error=fees");
                return;
            }

            Doctor doc = new Doctor();
            doc.setId("doc" + System.currentTimeMillis());
            doc.setName(name);
            doc.setEmail(email);
            doc.setPassword(password);
            doc.setMustChangePassword(autoPassword);
            doc.setSpeciality(SecurityUtil.trimToEmpty(request.getParameter("speciality")));
            doc.setDegree(SecurityUtil.trimToEmpty(request.getParameter("degree")));
            doc.setExperience(SecurityUtil.trimToEmpty(request.getParameter("experience")));
            doc.setAbout(SecurityUtil.trimToEmpty(request.getParameter("about")));
            doc.setFees(fees);
            doc.setAddressLine1(SecurityUtil.trimToEmpty(request.getParameter("address1")));
            doc.setAddressLine2(SecurityUtil.trimToEmpty(request.getParameter("address2")));

            String imageValue = "doc1.png";
            Part filePart = request.getPart("image");
            if (filePart != null && filePart.getSize() > 0) {
                String submittedName = filePart.getSubmittedFileName();
                String contentType = filePart.getContentType();
                if (!SecurityUtil.isValidImageUpload(submittedName, contentType, filePart.getSize())) {
                    response.sendRedirect("adminDashboard?view=add-doctor&error=image");
                    return;
                }
                try (InputStream is = filePart.getInputStream();
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = is.read(buffer)) != -1) {
                        baos.write(buffer, 0, read);
                    }
                    String base64Image = Base64.getEncoder().encodeToString(baos.toByteArray());
                    imageValue = "data:" + contentType + ";base64," + base64Image;
                }
            }
            doc.setImage(imageValue);

            boolean added = doctorDAO.addDoctor(doc);
            if (added) {
                String encodedEmail = java.net.URLEncoder.encode(email, "UTF-8");
                String demoHint = autoPassword ? "&autoPwd=" + java.net.URLEncoder.encode(password, "UTF-8") : "";
                response.sendRedirect("adminDashboard?view=doctors&createdEmail=" + encodedEmail + demoHint);
            } else {
                response.sendRedirect("adminDashboard?view=add-doctor&error=email_exists");
            }
            return;
        } else if ("resetDoctorPassword".equals(action)) {
            String doctorId = SecurityUtil.trimToNull(request.getParameter("doctorId"));
            if (doctorId != null) {
                Doctor doc = doctorDAO.getDoctorById(doctorId);
                if (doc != null) {
                    String newPass = DoctorCredentialUtil.generateDemoPassword(doc.getName());
                    if (doctorDAO.resetDoctorPassword(doctorId, newPass)) {
                        String encodedEmail = java.net.URLEncoder.encode(doc.getEmail(), "UTF-8");
                        String encodedPass = java.net.URLEncoder.encode(newPass, "UTF-8");
                        response.sendRedirect("adminDashboard?view=doctors&resetEmail=" + encodedEmail + "&resetPwd=" + encodedPass);
                        return;
                    }
                }
            }
            response.sendRedirect("adminDashboard?view=doctors");
            return;
        } else if ("saveSettings".equals(action)) {
            java.util.Map<String, String> settings = new java.util.LinkedHashMap<>();
            String[] keys = {"clinic_name", "clinic_address", "clinic_phone", "clinic_email", "timezone", "jitsi_domain",
                    "smtp_host", "smtp_port", "smtp_user", "smtp_from", "smtp_tls"};
            for (String key : keys) {
                String val = SecurityUtil.trimToNull(request.getParameter(key));
                if (val != null) {
                    settings.put(key, val);
                }
            }
            // Only overwrite smtp_pass if admin typed a new value (never blank out existing secret)
            String smtpPass = SecurityUtil.trimToNull(request.getParameter("smtp_pass"));
            if (smtpPass != null) {
                settings.put("smtp_pass", smtpPass);
            }
            clinicSettingsDAO.saveSettings(settings);
            response.sendRedirect("adminDashboard?view=settings&saved=true");
            return;
        } else if ("deleteDoctor".equals(action)) {
            String doctorId = SecurityUtil.trimToNull(request.getParameter("doctorId"));
            if (doctorId != null) {
                doctorDAO.deleteDoctor(doctorId);
            }
            response.sendRedirect("adminDashboard?view=doctors");
            return;
        }

        response.sendRedirect("adminDashboard");
    }
}
