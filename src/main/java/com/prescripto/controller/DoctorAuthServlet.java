package com.prescripto.controller;

import com.prescripto.dao.DoctorDAO;
import com.prescripto.model.Doctor;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/doctorAuth")
public class DoctorAuthServlet extends HttpServlet {
    private final DoctorDAO doctorDAO = new DoctorDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");

        if ("login".equals(action)) {
            String email = SecurityUtil.trimToNull(request.getParameter("email"));
            String password = request.getParameter("password");

            if (email == null || password == null || password.isEmpty()) {
                request.setAttribute("error", "Email and password are required.");
                request.getRequestDispatcher("doctor-login.jsp").forward(request, response);
                return;
            }

            Doctor doctor = doctorDAO.loginDoctor(email, password);
            if (doctor != null) {
                HttpSession oldSession = request.getSession(false);
                if (oldSession != null) {
                    oldSession.invalidate();
                }
                HttpSession newSession = request.getSession(true);
                newSession.setAttribute("doctor", doctor);
                SecurityUtil.getOrCreateCsrfToken(newSession);
                response.sendRedirect("doctorDashboard");
            } else {
                request.setAttribute("error", "Invalid email or password");
                request.getRequestDispatcher("doctor-login.jsp").forward(request, response);
            }
        } else {
            response.sendRedirect("doctor-login.jsp");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");
        if ("logout".equals(action)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect("doctor-login.jsp");
        } else {
            response.sendRedirect("doctor-login.jsp");
        }
    }
}
