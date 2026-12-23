<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.User" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null) {
        response.sendRedirect("login.jsp");
        return;
    }
    Appointment appt = (Appointment) request.getAttribute("appointment");
    if (appt == null) {
        response.sendRedirect("my-appointments.jsp");
        return;
    }
    String csrfToken = SecurityUtil.getCsrfToken(request);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Reschedule Appointment - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <nav class="navbar">
        <a href="dashboard" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links">
            <a href="my-appointments.jsp" class="btn-outline">Back to Appointments</a>
        </div>
    </nav>

    <div class="container" style="max-width: 720px;">
        <div class="booking-form-card">
            <h2 style="margin-bottom: 0.5rem;">Reschedule Appointment</h2>
            <p style="color: var(--text-light); margin-bottom: 1.5rem;">
                Current booking with <strong><%= SecurityUtil.escapeHtml(appt.getDoctorName()) %></strong>
                (<%= SecurityUtil.escapeHtml(appt.getDoctorSpeciality()) %>) on
                <strong><%= SecurityUtil.escapeHtml(appt.getAppointmentDate()) %></strong> at
                <strong><%= SecurityUtil.escapeHtml(appt.getAppointmentTime()) %></strong>.
            </p>

            <% if (request.getParameter("error") != null) { %>
                <div class="alert alert-error">That slot is no longer available. Please choose another time.</div>
            <% } %>

            <form action="reschedule" method="POST">
                <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">

                <div class="form-group">
                    <label>New Date</label>
                    <input type="date" name="date" id="rescheduleDate" required>
                </div>

                <div class="form-group">
                    <div style="display: flex; justify-content: space-between; align-items: center;">
                        <label style="margin-bottom: 0;">Select New Time Slot</label>
                        <span id="slotStatus" style="font-size: 0.85rem; color: var(--primary-color); font-weight: 500;"></span>
                    </div>
                    <div class="time-slots" id="timeSlotsContainer"></div>
                </div>

                <div style="display: flex; gap: 1rem;">
                    <button type="submit" class="btn-primary" style="padding: 0.75rem 2rem;">Confirm Reschedule</button>
                    <a href="my-appointments.jsp" class="btn-outline" style="text-decoration: none; display: inline-flex; align-items: center;">Cancel</a>
                </div>
            </form>
        </div>
    </div>

    <script src="js/availability.js"></script>
    <script>
        initDynamicSlots({
            doctorId: '<%= SecurityUtil.escapeHtml(appt.getDoctorId()) %>',
            dateInputId: 'rescheduleDate',
            slotsContainerId: 'timeSlotsContainer',
            statusId: 'slotStatus'
        });
    </script>
</body>
</html>
