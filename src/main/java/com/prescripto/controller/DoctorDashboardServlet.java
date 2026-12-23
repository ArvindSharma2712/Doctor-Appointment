package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.AvailabilityDAO;
import com.prescripto.dao.DoctorDAO;
import com.prescripto.dao.PrescriptionDAO;
import com.prescripto.model.Doctor;
import com.prescripto.util.NotificationService;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@WebServlet("/doctorDashboard")
public class DoctorDashboardServlet extends HttpServlet {
    private static final Set<String> ALLOWED_DOCTOR_STATUSES = new HashSet<>(Arrays.asList(
            "Confirmed", "Completed", "Cancelled", "Rejected"
    ));

    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final AvailabilityDAO availabilityDAO = new AvailabilityDAO();
    private final PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("doctor") == null) {
            response.sendRedirect("doctor-login.jsp");
            return;
        }

        Doctor doctor = (Doctor) session.getAttribute("doctor");
        String doctorId = doctor.getId();

        String view = request.getParameter("view");
        if (view == null || view.trim().isEmpty()) {
            view = "dashboard";
        }

        if ("availability".equals(view)) {
            request.setAttribute("weeklySchedule", availabilityDAO.getWeeklySchedule(doctorId));
            request.setAttribute("blockedDates", availabilityDAO.getBlockedDates(doctorId));
        } else if ("prescriptions".equals(view)) {
            request.setAttribute("prescriptions", prescriptionDAO.getPrescriptionsByDoctorId(doctorId));
        }

        request.setAttribute("view", view);
        request.setAttribute("appointments", appointmentDAO.getAppointmentsByDoctorId(doctorId));
        request.setAttribute("earnings", appointmentDAO.getDoctorEarnings(doctorId));
        request.setAttribute("appointmentCount", appointmentDAO.getDoctorAppointmentCount(doctorId));
        request.setAttribute("patientCount", appointmentDAO.getDoctorPatientCount(doctorId));

        request.getRequestDispatcher("doctor-dashboard.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("doctor") == null) {
            response.sendRedirect("doctor-login.jsp");
            return;
        }

        Doctor doctor = (Doctor) session.getAttribute("doctor");
        String action = request.getParameter("action");

        if ("updateStatus".equals(action)) {
            String apptIdParam = request.getParameter("appointmentId");
            String status = SecurityUtil.trimToNull(request.getParameter("status"));
            try {
                int appointmentId = Integer.parseInt(apptIdParam);
                if (status != null && ALLOWED_DOCTOR_STATUSES.contains(status)) {
                    // Ownership-checked update (prevents IDOR)
                    boolean updated = appointmentDAO.updateStatusForDoctor(appointmentId, doctor.getId(), status);
                    if (updated && ("Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))) {
                        notificationService.onAppointmentCancelled(appointmentId, "by doctor");
                    } else if (updated && "Completed".equalsIgnoreCase(status)) {
                        notificationService.onAppointmentCompleted(appointmentId);
                    }
                }
            } catch (NumberFormatException ignored) {}
            response.sendRedirect("doctorDashboard");
            return;
        } else if ("updateProfile".equals(action)) {
            String name = SecurityUtil.trimToNull(request.getParameter("name"));
            String feesStr = request.getParameter("fees");
            String about = SecurityUtil.trimToEmpty(request.getParameter("about"));
            String addr1 = SecurityUtil.trimToEmpty(request.getParameter("addressLine1"));
            String addr2 = SecurityUtil.trimToEmpty(request.getParameter("addressLine2"));

            if (name != null && feesStr != null) {
                try {
                    int fees = Integer.parseInt(feesStr);
                    if (fees >= 0) {
                        doctor.setName(name);
                        doctor.setFees(fees);
                        doctor.setAbout(about);
                        doctor.setAddressLine1(addr1);
                        doctor.setAddressLine2(addr2);
                        if (doctorDAO.updateDoctorProfile(doctor)) {
                            session.setAttribute("doctor", doctor);
                        }
                    }
                } catch (NumberFormatException ignored) {}
            }
            response.sendRedirect("doctorDashboard?view=profile");
            return;
        } else if ("changePassword".equals(action)) {
            String currentPass = request.getParameter("currentPassword");
            String newPass = request.getParameter("newPassword");
            if (newPass == null || newPass.length() < 6) {
                response.sendRedirect("doctorDashboard?view=profile&pwd=short");
                return;
            }
            if (doctorDAO.updateDoctorOwnPassword(doctor.getId(), currentPass, newPass)) {
                doctor.setMustChangePassword(false);
                session.setAttribute("doctor", doctor);
                response.sendRedirect("doctorDashboard?view=profile&pwd=updated");
            } else {
                response.sendRedirect("doctorDashboard?view=profile&pwd=wrong");
            }
            return;
        }

        response.sendRedirect("doctorDashboard");
    }
}
