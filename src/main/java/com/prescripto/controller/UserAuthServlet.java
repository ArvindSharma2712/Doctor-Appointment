package com.prescripto.controller;

import com.prescripto.dao.UserDAO;
import com.prescripto.model.User;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/userAuth")
public class UserAuthServlet extends HttpServlet {
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");

        if ("login".equals(action)) {
            String email = SecurityUtil.trimToNull(request.getParameter("email"));
            String password = request.getParameter("password");

            if (email == null || password == null || password.isEmpty()) {
                request.setAttribute("error", "Email and password are required.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            User user = userDAO.loginUser(email, password);
            if (user != null) {
                HttpSession oldSession = request.getSession(false);
                if (oldSession != null) {
                    oldSession.invalidate();
                }
                HttpSession newSession = request.getSession(true);
                newSession.setAttribute("user", user);
                SecurityUtil.getOrCreateCsrfToken(newSession);
                response.sendRedirect("dashboard");
            } else {
                request.setAttribute("error", "Invalid email or password");
                request.getRequestDispatcher("login.jsp").forward(request, response);
            }
        } else if ("register".equals(action)) {
            String name = SecurityUtil.trimToNull(request.getParameter("name"));
            String email = SecurityUtil.trimToNull(request.getParameter("email"));
            String password = request.getParameter("password");

            if (name == null || name.length() < 2) {
                request.setAttribute("error", "Please enter a valid full name.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }
            if (!SecurityUtil.isValidEmail(email)) {
                request.setAttribute("error", "Please enter a valid email address.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }
            if (password == null || password.length() < 6) {
                request.setAttribute("error", "Password must be at least 6 characters long.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            User user = new User(0, name, email, password);
            if (userDAO.registerUser(user)) {
                response.sendRedirect("login.jsp?registered=true");
            } else {
                request.setAttribute("error", "Registration failed. Email might already exist.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
            }
        } else {
            response.sendRedirect("login.jsp");
        }
    }
}
