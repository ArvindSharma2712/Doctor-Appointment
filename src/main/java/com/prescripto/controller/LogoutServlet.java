package com.prescripto.controller;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        String target = "login.jsp";
        if (session != null) {
            if (session.getAttribute("admin") != null) {
                target = "admin-login.jsp";
            } else if (session.getAttribute("doctor") != null) {
                target = "doctor-login.jsp";
            }
            session.invalidate();
        }
        response.sendRedirect(target);
    }
}
