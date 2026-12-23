package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.DoctorDAO;
import com.prescripto.model.User;
import com.prescripto.util.SpecializationCatalog;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {
    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        User user = (User) session.getAttribute("user");
        request.setAttribute("specializations", SpecializationCatalog.getAll());
        request.setAttribute("specCounts", doctorDAO.getDoctorCountsBySpeciality());
        request.setAttribute("doctors", doctorDAO.getActiveDoctors());
        request.setAttribute("appointments", appointmentDAO.getAppointmentsByUserId(user.getId()));

        request.getRequestDispatcher("dashboard.jsp").forward(request, response);
    }
}
