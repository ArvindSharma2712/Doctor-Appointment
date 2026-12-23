<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.Prescription" %>
<%@ page import="com.prescripto.model.User" %>
<%@ page import="com.prescripto.dao.AppointmentDAO" %>
<%@ page import="com.prescripto.dao.PrescriptionDAO" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%@ page import="com.prescripto.util.SpecializationCatalog" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null) {
        response.sendRedirect("login.jsp");
        return;
    }
    AppointmentDAO apptDao = new AppointmentDAO();
    PrescriptionDAO rxDao = new PrescriptionDAO();
    List<Appointment> appointments = apptDao.getAppointmentsByUserId(user.getId());
    Map<Integer, Prescription> rxByAppt = rxDao.getPrescriptionMapByUserId(user.getId());
    String csrfToken = SecurityUtil.getCsrfToken(request);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Appointments - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <link rel="stylesheet" href="css/home.css">
    <link rel="stylesheet" href="css/user.css?v=3">
</head>
<body>
    <nav class="navbar custom-container">
        <a href="index.jsp" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links-center">
            <a href="index.jsp">HOME</a>
            <a href="doctors">ALL DOCTORS</a>
            <a href="about.jsp">ABOUT</a>
            <a href="contact.jsp">CONTACT</a>
        </div>
        <div class="navbar-actions" style="display:flex;align-items:center;gap:0.75rem;">
            <jsp:include page="includes/notification-bell.jsp">
                <jsp:param name="role" value="PATIENT"/>
            </jsp:include>
            <div class="profile-dropdown-container" style="cursor: pointer; display: flex; align-items: center; gap: 0.5rem;">
                <img src="images/profile_pic.png" alt="Profile" style="width: 40px; height: 40px; border-radius: 50%;">
                <img src="images/dropdown_icon.svg" alt="Dropdown">
                <div class="profile-dropdown-menu">
                    <a href="profile" class="profile-dropdown-item">My Profile</a>
                    <a href="my-appointments.jsp" class="profile-dropdown-item">My Appointments</a>
                    <a href="prescription" class="profile-dropdown-item">My Prescriptions</a>
                    <a href="logout" class="profile-dropdown-item">Logout</a>
                </div>
            </div>
        </div>
    </nav>

    <div class="custom-container appt-list-container">
        <h1 class="page-title-left">My Appointments</h1>

        <% if ("true".equals(request.getParameter("cancelled"))) { %>
            <div class="alert alert-success">Appointment cancelled successfully.</div>
        <% } %>
        <% if ("true".equals(request.getParameter("rescheduled"))) { %>
            <div class="alert alert-success">Appointment rescheduled successfully! Your previous slot has been released.</div>
        <% } %>
        <% if ("success".equals(request.getParameter("booking"))) { %>
            <div class="alert alert-success">Appointment booked successfully!</div>
        <% } %>
        <% if (request.getParameter("error") != null) { %>
            <div class="alert alert-error">Unable to complete that action. Please try again.</div>
        <% } %>

        <% if (appointments != null && !appointments.isEmpty()) { %>
            <% for (Appointment appt : appointments) {
                String status = appt.getStatus() != null ? appt.getStatus() : "Pending";
                boolean isCancelled = "Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status) || "Rescheduled".equalsIgnoreCase(status);
                boolean isCompleted = "Completed".equalsIgnoreCase(status);
                String consultType = appt.getConsultationType() != null ? appt.getConsultationType() : "OFFLINE";
                Prescription linkedRx = rxByAppt.get(appt.getId());
                String rxStatus = linkedRx != null ? linkedRx.getStatus() : "Pending";
            %>
            <div class="appt-item">
                <div class="appt-doc-img">
                    <img src="<%= SecurityUtil.safeImageSrc(appt.getDoctorImage()) %>" alt="<%= SecurityUtil.escapeHtml(appt.getDoctorName()) %>">
                </div>
                <div class="appt-info">
                    <h4><%= SecurityUtil.escapeHtml(appt.getDoctorName()) %></h4>
                    <p><strong><%= SecurityUtil.escapeHtml(SpecializationCatalog.getCommonName(appt.getDoctorSpeciality())) %></strong> &bull; <span style="color:var(--text-muted);"><%= SecurityUtil.escapeHtml(SpecializationCatalog.getMedicalName(appt.getDoctorSpeciality())) %></span></p>
                    <p class="label">Address:</p>
                    <p>
                        <%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(appt.getDoctorAddressLine1())) %>
                        <% if (appt.getDoctorAddressLine2() != null && !appt.getDoctorAddressLine2().trim().isEmpty()) { %>
                            <br><%= SecurityUtil.escapeHtml(appt.getDoctorAddressLine2()) %>
                        <% } %>
                    </p>
                    <p class="label" style="margin-top: 1rem;">Date &amp; Time:
                        <span style="font-weight: 400; color: var(--text-light);">
                            <%= SecurityUtil.escapeHtml(appt.getAppointmentDate()) %> | <%= SecurityUtil.escapeHtml(appt.getAppointmentTime()) %>
                        </span>
                    </p>
                    <p style="margin-top: 0.35rem; font-size: 0.85rem;">
                        Status: <strong><%= SecurityUtil.escapeHtml(status) %></strong>
                        &nbsp;|&nbsp; Mode: <strong><%= "ONLINE".equalsIgnoreCase(consultType) ? "Online" : "In-Clinic" %></strong>
                    </p>
                    <p style="margin-top: 0.3rem; font-size: 0.85rem;">
                        Prescription: <strong style="color: <%= linkedRx != null ? "#059669" : "#6b7280" %>;"><%= SecurityUtil.escapeHtml(rxStatus) %></strong>
                        <% if (linkedRx != null) { %>
                            &nbsp;|&nbsp; Issued: <span><%= SecurityUtil.escapeHtml(linkedRx.getIssuedAt()) %></span>
                            (<%= SecurityUtil.escapeHtml(linkedRx.getPrescriptionCode()) %>)
                        <% } %>
                    </p>
                </div>
                <div class="appt-actions">
                    <% if (linkedRx != null) { %>
                        <a href="prescription?action=pdf&id=<%= linkedRx.getId() %>" class="btn-appt" style="background:#059669;color:#fff;border-color:#059669;">Download Rx PDF</a>
                        <a href="prescription?action=view&id=<%= linkedRx.getId() %>" class="btn-appt">View Prescription</a>
                    <% } %>
                    <% if (isCompleted) { %>
                        <button class="btn-appt" style="background: #dcfce7; color: #166534; border: 1px solid #bbf7d0; cursor: default;" disabled>Completed</button>
                    <% } else if (isCancelled) { %>
                        <button class="btn-appt" style="background: #fee2e2; color: #991b1b; border: 1px solid #fecaca; cursor: default;" disabled><%= SecurityUtil.escapeHtml(status) %></button>
                    <% } else { %>
                        <% if ("ONLINE".equalsIgnoreCase(consultType)) { %>
                            <a href="consultation?appointmentId=<%= appt.getId() %>" class="btn-appt" style="background:#5f6fff;color:#fff;border-color:#5f6fff;">Join Online</a>
                        <% } %>
                        <a href="reschedule?appointmentId=<%= appt.getId() %>" class="btn-appt">Reschedule</a>
                        <form action="cancelAppointment" method="POST" style="margin: 0;" onsubmit="return confirm('Cancel this appointment?');">
                            <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                            <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                            <button type="submit" class="btn-appt cancel" style="width: 100%;">Cancel appointment</button>
                        </form>
                    <% } %>
                </div>
            </div>
            <% } %>
        <% } else { %>
            <p>You have no appointments yet. <a href="doctors" style="color: var(--primary-color);">Browse doctors</a> to book your first visit.</p>
        <% } %>
    </div>

    <footer class="footer custom-container">
        <div class="footer-content">
            <div class="footer-col-1">
                <img src="images/logo.svg" alt="Logo" class="footer-logo">
                <p>Prescripto is a smart doctor appointment booking platform designed to simplify healthcare access.</p>
            </div>
            <div class="footer-col-2">
                <h3>COMPANY</h3>
                <ul>
                    <li><a href="index.jsp">Home</a></li>
                    <li><a href="about.jsp">About us</a></li>
                    <li><a href="contact.jsp">Contact us</a></li>
                </ul>
            </div>
            <div class="footer-col-3">
                <h3>GET IN TOUCH</h3>
                <ul>
                    <li>+91-9876543210</li>
                    <li>care@prescripto.local</li>
                </ul>
            </div>
        </div>
        <div class="footer-bottom">
            <p>Copyright © Prescripto - All Right Reserved.</p>
        </div>
    </footer>
    <script src="js/profile-dropdown.js?v=2"></script>
</body>
</html>
