<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="com.prescripto.model.Prescription" %>
<%@ page import="com.prescripto.model.PrescriptionMedicine" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%
    if (session.getAttribute("user") == null) {
        response.sendRedirect("login.jsp");
        return;
    }
    List<Prescription> prescriptions = (List<Prescription>) request.getAttribute("prescriptions");
    if (prescriptions == null) {
        response.sendRedirect("prescription");
        return;
    }
    String filterDoctor = (String) request.getAttribute("filterDoctor");
    String filterDate = (String) request.getAttribute("filterDate");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Prescriptions - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <link rel="stylesheet" href="css/home.css">
    <link rel="stylesheet" href="css/user.css">
</head>
<body>
    <nav class="navbar custom-container">
        <a href="index.jsp" class="logo"><img src="images/logo.svg" alt="Prescripto Logo" width="150"></a>
        <div class="navbar-links-center">
            <a href="index.jsp">HOME</a>
            <a href="doctors">ALL DOCTORS</a>
            <a href="my-appointments.jsp">MY APPOINTMENTS</a>
            <a href="prescription" class="active">PRESCRIPTIONS</a>
        </div>
        <div class="navbar-actions" style="display:flex;align-items:center;gap:0.75rem;">
            <jsp:include page="includes/notification-bell.jsp">
                <jsp:param name="role" value="PATIENT"/>
            </jsp:include>
            <a href="logout" class="btn-outline" style="text-decoration:none;">Logout</a>
        </div>
    </nav>

    <div class="custom-container" style="max-width:1100px;margin-bottom:4rem;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:1rem;margin-bottom:1.5rem;">
            <h1 class="page-title-left" style="margin:0;border:none;padding:0;">My Digital Prescriptions</h1>
            <form action="prescription" method="GET" style="display:flex;gap:0.5rem;flex-wrap:wrap;">
                <input type="text" name="doctor" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(filterDoctor)) %>" placeholder="Search doctor or speciality..." style="padding:0.5rem 0.9rem;border:1px solid var(--border-color);border-radius:999px;min-width:210px;">
                <input type="date" name="date" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(filterDate)) %>" style="padding:0.5rem 0.9rem;border:1px solid var(--border-color);border-radius:999px;">
                <button type="submit" class="btn-primary">Filter</button>
                <% if (filterDoctor != null || filterDate != null) { %>
                    <a href="prescription" class="btn-outline" style="text-decoration:none;display:inline-flex;align-items:center;">Clear</a>
                <% } %>
            </form>
        </div>

        <% if (prescriptions.isEmpty()) { %>
            <p style="color:var(--text-light);padding:2rem 0;">No prescriptions found.</p>
        <% } else { %>
            <table class="data-table">
                <thead>
                    <tr>
                        <th>ID / Code</th>
                        <th>Doctor</th>
                        <th>Appt Date</th>
                        <th>Issue Date</th>
                        <th>Diagnosis &amp; Medicines</th>
                        <th>Status</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                    <% for (Prescription rx : prescriptions) { %>
                    <tr>
                        <td><strong><%= SecurityUtil.escapeHtml(rx.getPrescriptionCode()) %></strong><br><small style="color:var(--text-muted);">Appt #<%= rx.getAppointmentId() %></small></td>
                        <td><%= SecurityUtil.escapeHtml(rx.getDoctorName()) %><br><small style="color:var(--text-muted);"><%= SecurityUtil.escapeHtml(rx.getDoctorSpeciality()) %></small></td>
                        <td><%= SecurityUtil.escapeHtml(rx.getAppointmentDate()) %></td>
                        <td><%= SecurityUtil.escapeHtml(rx.getIssuedAt()) %></td>
                        <td style="max-width:280px;font-size:0.85rem;">
                            <strong><%= SecurityUtil.escapeHtml(rx.getDiagnosis()) %></strong>
                            <% if (rx.getMedicines() != null && !rx.getMedicines().isEmpty()) { %>
                                <ul style="margin:0.25rem 0 0 1rem;color:var(--text-light);">
                                    <% for (PrescriptionMedicine m : rx.getMedicines()) { %>
                                        <li><%= SecurityUtil.escapeHtml(m.getMedicineName()) %> <%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getDosage())) %> (<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getFrequency())) %>)</li>
                                    <% } %>
                                </ul>
                            <% } %>
                        </td>
                        <td><strong><%= SecurityUtil.escapeHtml(rx.getStatus()) %></strong></td>
                        <td style="display:flex;flex-direction:column;gap:0.4rem;">
                            <a href="prescription?action=view&id=<%= rx.getId() %>" class="btn-outline" style="text-decoration:none;padding:0.35rem 0.9rem;font-size:0.8rem;text-align:center;">View</a>
                            <a href="prescription?action=pdf&id=<%= rx.getId() %>" class="btn-primary" style="text-decoration:none;padding:0.35rem 0.9rem;font-size:0.8rem;text-align:center;">Download PDF</a>
                        </td>
                    </tr>
                    <% } %>
                </tbody>
            </table>
        <% } %>
    </div>
</body>
</html>
