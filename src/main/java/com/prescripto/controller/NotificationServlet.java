package com.prescripto.controller;

import com.google.gson.Gson;
import com.prescripto.dao.NotificationDAO;
import com.prescripto.model.Admin;
import com.prescripto.model.Doctor;
import com.prescripto.model.User;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@WebServlet("/notifications")
public class NotificationServlet extends HttpServlet {
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final Gson gson = new Gson();

    private String[] resolvePrincipal(HttpSession session, String requestedRole) {
        if (session == null) return null;
        if ("DOCTOR".equalsIgnoreCase(requestedRole) && session.getAttribute("doctor") != null) {
            Doctor d = (Doctor) session.getAttribute("doctor");
            return new String[]{"DOCTOR", d.getId()};
        }
        if ("ADMIN".equalsIgnoreCase(requestedRole) && session.getAttribute("admin") != null) {
            Admin a = (Admin) session.getAttribute("admin");
            return new String[]{"ADMIN", String.valueOf(a.getId())};
        }
        if (session.getAttribute("user") != null && (requestedRole == null || "PATIENT".equalsIgnoreCase(requestedRole))) {
            User u = (User) session.getAttribute("user");
            return new String[]{"PATIENT", String.valueOf(u.getId())};
        }
        if (session.getAttribute("doctor") != null) {
            Doctor d = (Doctor) session.getAttribute("doctor");
            return new String[]{"DOCTOR", d.getId()};
        }
        if (session.getAttribute("admin") != null) {
            Admin a = (Admin) session.getAttribute("admin");
            return new String[]{"ADMIN", String.valueOf(a.getId())};
        }
        return null;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json; charset=UTF-8");
        String[] principal = resolvePrincipal(request.getSession(false), request.getParameter("role"));
        Map<String, Object> payload = new HashMap<>();
        if (principal == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            payload.put("error", "Not authenticated");
            response.getWriter().write(gson.toJson(payload));
            return;
        }
        payload.put("unreadCount", notificationDAO.getUnreadCount(principal[0], principal[1]));
        payload.put("notifications", notificationDAO.getNotifications(principal[0], principal[1], 20));
        response.getWriter().write(gson.toJson(payload));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json; charset=UTF-8");
        String[] principal = resolvePrincipal(request.getSession(false), request.getParameter("role"));
        Map<String, Object> payload = new HashMap<>();
        if (principal == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            payload.put("error", "Not authenticated");
            response.getWriter().write(gson.toJson(payload));
            return;
        }

        String action = request.getParameter("action");
        if ("markAllRead".equals(action)) {
            notificationDAO.markAllAsRead(principal[0], principal[1]);
            payload.put("ok", true);
        } else if ("markRead".equals(action)) {
            try {
                int id = Integer.parseInt(request.getParameter("id"));
                payload.put("ok", notificationDAO.markAsRead(id, principal[0], principal[1]));
            } catch (NumberFormatException e) {
                payload.put("ok", false);
            }
        } else {
            payload.put("ok", false);
        }
        payload.put("unreadCount", notificationDAO.getUnreadCount(principal[0], principal[1]));
        response.getWriter().write(gson.toJson(payload));
    }
}
