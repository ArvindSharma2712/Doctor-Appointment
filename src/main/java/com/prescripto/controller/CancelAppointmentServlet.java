package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.model.User;
import com.prescripto.util.NotificationService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/cancelAppointment")
public class CancelAppointmentServlet extends HttpServlet {
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        User user = (User) session.getAttribute("user");
        String idParam = request.getParameter("appointmentId");
        try {
            int apptId = Integer.parseInt(idParam);
            boolean cancelled = appointmentDAO.cancelAppointmentForUser(apptId, user.getId());
            if (cancelled) {
                notificationService.onAppointmentCancelled(apptId, "by patient");
                response.sendRedirect("my-appointments.jsp?cancelled=true");
                return;
            }
        } catch (NumberFormatException ignored) {}

        response.sendRedirect("my-appointments.jsp?error=cancel_failed");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.sendRedirect("my-appointments.jsp");
    }
}
