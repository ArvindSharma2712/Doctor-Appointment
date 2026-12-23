package com.prescripto.controller;

import com.prescripto.dao.AdminDAO;
import com.prescripto.model.Admin;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/adminAuth")
public class AdminAuthServlet extends HttpServlet {
    private final AdminDAO adminDAO = new AdminDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String username = SecurityUtil.trimToNull(request.getParameter("username"));
        String password = request.getParameter("password");

        if (username == null || password == null || password.isEmpty()) {
            request.setAttribute("error", "Username and password are required.");
            request.getRequestDispatcher("admin-login.jsp").forward(request, response);
            return;
        }

        Admin admin = adminDAO.loginAdmin(username, password);
        if (admin != null) {
            HttpSession oldSession = request.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession newSession = request.getSession(true);
            newSession.setAttribute("admin", admin);
            SecurityUtil.getOrCreateCsrfToken(newSession);
            response.sendRedirect("adminDashboard");
        } else {
            request.setAttribute("error", "Invalid admin credentials");
            request.getRequestDispatcher("admin-login.jsp").forward(request, response);
        }
    }
}
