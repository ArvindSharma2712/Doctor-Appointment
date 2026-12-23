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

@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }
        User sessionUser = (User) session.getAttribute("user");
        User fresh = userDAO.getUserById(sessionUser.getId());
        if (fresh != null) {
            session.setAttribute("user", fresh);
        }
        request.getRequestDispatcher("my-profile.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        User user = (User) session.getAttribute("user");
        String name = SecurityUtil.trimToNull(request.getParameter("name"));
        String phone = SecurityUtil.trimToNull(request.getParameter("phone"));
        String address = SecurityUtil.trimToNull(request.getParameter("address"));
        String gender = SecurityUtil.trimToNull(request.getParameter("gender"));
        String dob = SecurityUtil.trimToNull(request.getParameter("dob"));

        if (name == null || name.length() < 2) {
            request.setAttribute("error", "Name must be at least 2 characters.");
            request.getRequestDispatcher("my-profile.jsp").forward(request, response);
            return;
        }

        user.setName(name);
        user.setPhone(phone);
        user.setAddress(address);
        user.setGender(gender);
        user.setDob(dob);

        if (userDAO.updateUserProfile(user)) {
            session.setAttribute("user", user);
            response.sendRedirect("profile?updated=true");
        } else {
            request.setAttribute("error", "Could not update profile. Please check your inputs.");
            request.getRequestDispatcher("my-profile.jsp").forward(request, response);
        }
    }
}
