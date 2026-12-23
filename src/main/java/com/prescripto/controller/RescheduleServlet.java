package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.model.Appointment;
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

@WebServlet("/reschedule")
public class RescheduleServlet extends HttpServlet {
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }
        User user = (User) session.getAttribute("user");
        try {
            int apptId = Integer.parseInt(request.getParameter("appointmentId"));
            Appointment appt = appointmentDAO.getAppointmentById(apptId);
            if (appt != null && appt.getUserId() == user.getId()) {
                request.setAttribute("appointment", appt);
                request.getRequestDispatcher("reschedule-appointment.jsp").forward(request, response);
                return;
            }
        } catch (NumberFormatException ignored) {}
        response.sendRedirect("my-appointments.jsp?error=not_found");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }
        User user = (User) session.getAttribute("user");
        String apptIdStr = request.getParameter("appointmentId");
        String newDate = SecurityUtil.trimToNull(request.getParameter("date"));
        String newTime = SecurityUtil.trimToNull(request.getParameter("time"));

        if (apptIdStr == null || newDate == null || newTime == null) {
            response.sendRedirect("my-appointments.jsp?error=invalid_reschedule");
            return;
        }

        try {
            int apptId = Integer.parseInt(apptIdStr);
            int newApptId = appointmentDAO.rescheduleAppointmentForUser(apptId, user.getId(), newDate, newTime);
            if (newApptId > 0) {
                notificationService.onAppointmentRescheduled(apptId, newApptId);
                response.sendRedirect("my-appointments.jsp?rescheduled=true");
                return;
            }
            response.sendRedirect("reschedule?appointmentId=" + apptId + "&error=slot_unavailable");
        } catch (NumberFormatException e) {
            response.sendRedirect("my-appointments.jsp?error=invalid_reschedule");
        }
    }
}
