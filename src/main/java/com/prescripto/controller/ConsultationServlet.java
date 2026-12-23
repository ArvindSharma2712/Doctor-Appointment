package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.ConsultationDAO;
import com.prescripto.dao.NotificationDAO;
import com.prescripto.model.Appointment;
import com.prescripto.model.Consultation;
import com.prescripto.model.Doctor;
import com.prescripto.model.User;
import com.prescripto.util.AppConfig;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/consultation")
public class ConsultationServlet extends HttpServlet {
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final ConsultationDAO consultationDAO = new ConsultationDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("login.jsp");
            return;
        }
        User sessionUser = (User) session.getAttribute("user");
        Doctor sessionDoctor = (Doctor) session.getAttribute("doctor");
        if (sessionUser == null && sessionDoctor == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Only the authorized patient or doctor may join this consultation.");
            return;
        }

        int apptId;
        try {
            apptId = Integer.parseInt(request.getParameter("appointmentId"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid appointmentId.");
            return;
        }

        Appointment appt = appointmentDAO.getAppointmentById(apptId);
        if (appt == null || !"ONLINE".equalsIgnoreCase(appt.getConsultationType())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Online consultation not found.");
            return;
        }

        boolean isPatient = sessionUser != null && sessionUser.getId() == appt.getUserId();
        boolean isDoctor = sessionDoctor != null && sessionDoctor.getId().equals(appt.getDoctorId());
        if (!isPatient && !isDoctor) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "You are not an authorized participant in this consultation.");
            return;
        }

        if ("Cancelled".equalsIgnoreCase(appt.getStatus()) || "Rejected".equalsIgnoreCase(appt.getStatus())) {
            response.sendError(HttpServletResponse.SC_GONE, "This appointment has been cancelled.");
            return;
        }

        Consultation consultation = consultationDAO.createOrGetForAppointment(appt);
        String displayName = isDoctor ? sessionDoctor.getName() : sessionUser.getName();

        request.setAttribute("appointment", appt);
        request.setAttribute("consultation", consultation);
        request.setAttribute("jitsiDomain", AppConfig.getJitsiDomain());
        request.setAttribute("displayName", displayName);
        request.setAttribute("isDoctor", isDoctor);
        request.getRequestDispatcher("consultation.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Doctor doctor = session != null ? (Doctor) session.getAttribute("doctor") : null;
        if (doctor == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Only the assigned doctor can start or end a consultation.");
            return;
        }

        int apptId;
        try {
            apptId = Integer.parseInt(request.getParameter("appointmentId"));
        } catch (NumberFormatException e) {
            response.sendRedirect("doctorDashboard?view=appointments");
            return;
        }

        String action = request.getParameter("action");
        Appointment appt = appointmentDAO.getAppointmentById(apptId);
        if (appt == null || !appt.getDoctorId().equals(doctor.getId())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized appointment.");
            return;
        }

        if ("start".equals(action)) {
            consultationDAO.createOrGetForAppointment(appt);
            if (consultationDAO.startConsultation(apptId, doctor.getId())) {
                notificationDAO.createNotification("PATIENT", String.valueOf(appt.getUserId()),
                        "Online Consultation Started",
                        doctor.getName() + " has started your online consultation. Open My Appointments to join now.",
                        "CONSULTATION", apptId);
            }
            response.sendRedirect("consultation?appointmentId=" + apptId);
            return;
        }

        if ("end".equals(action)) {
            if (consultationDAO.endConsultation(apptId, doctor.getId())) {
                notificationDAO.createNotification("PATIENT", String.valueOf(appt.getUserId()),
                        "Consultation Completed",
                        "Your online consultation with " + doctor.getName() + " has ended. Check My Prescriptions for any issued prescription.",
                        "CONSULTATION", apptId);
            }
            response.sendRedirect("prescription?action=form&appointmentId=" + apptId);
            return;
        }

        response.sendRedirect("consultation?appointmentId=" + apptId);
    }
}
