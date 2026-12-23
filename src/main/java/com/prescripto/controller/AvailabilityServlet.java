package com.prescripto.controller;

import com.google.gson.Gson;
import com.prescripto.dao.AvailabilityDAO;
import com.prescripto.model.AppointmentSlot;
import com.prescripto.model.Doctor;
import com.prescripto.model.DoctorAvailability;
import com.prescripto.model.DoctorBlockedDate;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/availability")
public class AvailabilityServlet extends HttpServlet {
    private final AvailabilityDAO availabilityDAO = new AvailabilityDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json; charset=UTF-8");
        String doctorId = SecurityUtil.trimToNull(request.getParameter("doctorId"));
        String date = SecurityUtil.trimToNull(request.getParameter("date"));

        Map<String, Object> payload = new HashMap<>();
        if (doctorId == null || date == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            payload.put("error", "doctorId and date are required.");
            response.getWriter().write(gson.toJson(payload));
            return;
        }

        List<AppointmentSlot> slots = availabilityDAO.generateSlotsForDate(doctorId, date);
        payload.put("doctorId", doctorId);
        payload.put("date", date);
        payload.put("slots", slots);
        response.getWriter().write(gson.toJson(payload));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("doctor") == null) {
            response.sendRedirect("doctor-login.jsp");
            return;
        }

        Doctor doctor = (Doctor) session.getAttribute("doctor");
        String action = request.getParameter("action");

        if ("saveSchedule".equals(action)) {
            List<DoctorAvailability> list = new ArrayList<>();
            int defaultDuration = parseInt(request.getParameter("slotDuration"), 30);
            for (int day = 1; day <= 7; day++) {
                DoctorAvailability da = new DoctorAvailability();
                da.setDoctorId(doctor.getId());
                da.setDayOfWeek(day);
                da.setWorking("on".equalsIgnoreCase(request.getParameter("working_" + day))
                        || "true".equalsIgnoreCase(request.getParameter("working_" + day)));
                da.setStartTime(defaultStr(request.getParameter("start_" + day), "09:00"));
                da.setEndTime(defaultStr(request.getParameter("end_" + day), "17:00"));
                da.setBreakStart(SecurityUtil.trimToNull(request.getParameter("breakStart_" + day)));
                da.setBreakEnd(SecurityUtil.trimToNull(request.getParameter("breakEnd_" + day)));
                da.setSlotDurationMinutes(defaultDuration);
                list.add(da);
            }
            availabilityDAO.saveWeeklySchedule(doctor.getId(), list);
            response.sendRedirect("doctorDashboard?view=availability&saved=schedule");
            return;
        } else if ("addBlock".equals(action)) {
            String blockedDate = SecurityUtil.trimToNull(request.getParameter("blockedDate"));
            if (blockedDate != null) {
                DoctorBlockedDate b = new DoctorBlockedDate();
                b.setDoctorId(doctor.getId());
                b.setBlockedDate(blockedDate);
                b.setStartTime(SecurityUtil.trimToNull(request.getParameter("startTime")));
                b.setEndTime(SecurityUtil.trimToNull(request.getParameter("endTime")));
                b.setReason(SecurityUtil.trimToEmpty(request.getParameter("reason")));
                b.setBlockType(b.isFullDay() ? "HOLIDAY" : "BLOCKED_SLOT");
                availabilityDAO.addBlockedDate(b);
            }
            response.sendRedirect("doctorDashboard?view=availability&saved=block");
            return;
        } else if ("deleteBlock".equals(action)) {
            try {
                int blockId = Integer.parseInt(request.getParameter("blockId"));
                availabilityDAO.deleteBlockedDate(blockId, doctor.getId());
            } catch (NumberFormatException ignored) {}
            response.sendRedirect("doctorDashboard?view=availability&saved=deleted");
            return;
        }

        response.sendRedirect("doctorDashboard?view=availability");
    }

    private int parseInt(String val, int fallback) {
        try {
            return Integer.parseInt(val);
        } catch (Exception e) {
            return fallback;
        }
    }

    private String defaultStr(String val, String fallback) {
        String trimmed = SecurityUtil.trimToNull(val);
        return trimmed != null ? trimmed : fallback;
    }
}
