package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.DoctorDAO;
import com.prescripto.model.Appointment;
import com.prescripto.model.Doctor;
import com.prescripto.model.User;
import com.prescripto.util.NotificationService;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/bookAppointment")
public class BookingServlet extends HttpServlet {
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        String doctorId = SecurityUtil.trimToNull(request.getParameter("doctorId"));
        if (doctorId != null) {
            Doctor doctor = doctorDAO.getDoctorById(doctorId);
            if (doctor != null && doctor.isActive()) {
                request.setAttribute("doctor", doctor);
                request.getRequestDispatcher("book-appointment.jsp").forward(request, response);
                return;
            }
        }
        response.sendRedirect("doctors");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        User user = (User) session.getAttribute("user");
        String doctorId = SecurityUtil.trimToNull(request.getParameter("doctorId"));
        String date = SecurityUtil.trimToNull(request.getParameter("date"));
        String time = SecurityUtil.trimToNull(request.getParameter("time"));
        String consultationType = SecurityUtil.trimToNull(request.getParameter("consultationType"));
        String reason = SecurityUtil.trimToNull(request.getParameter("reason"));

        if (doctorId == null || date == null || time == null) {
            request.setAttribute("error", "Please select a date and an available time slot.");
            doGet(request, response);
            return;
        }

        if (!"ONLINE".equalsIgnoreCase(consultationType)) {
            consultationType = "OFFLINE";
        } else {
            consultationType = "ONLINE";
        }

        Appointment appt = new Appointment();
        appt.setUserId(user.getId());
        appt.setDoctorId(doctorId);
        appt.setAppointmentDate(date);
        appt.setAppointmentTime(time);
        appt.setConsultationType(consultationType);
        appt.setReason(reason);
        appt.setPaymentStatus("PAID");

        int newId = appointmentDAO.bookAppointmentTransactional(appt);
        if (newId > 0) {
            notificationService.onAppointmentBooked(newId);
            response.sendRedirect("my-appointments.jsp?booking=success");
        } else {
            request.setAttribute("error", "That slot is no longer available. Please choose another available time slot.");
            doGet(request, response);
        }
    }
}
