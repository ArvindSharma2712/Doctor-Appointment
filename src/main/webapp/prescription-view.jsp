<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.model.Prescription" %>
<%@ page import="com.prescripto.model.PrescriptionMedicine" %>
<%@ page import="com.prescripto.model.PrescriptionAuditLog" %>
<%@ page import="com.prescripto.model.Doctor" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%
    Prescription rx = (Prescription) request.getAttribute("prescription");
    if (rx == null) {
        response.sendRedirect("index.jsp");
        return;
    }
    Doctor sessionDoc = (Doctor) session.getAttribute("doctor");
    boolean isOwningDoctor = sessionDoc != null && sessionDoc.getId().equals(rx.getDoctorId());
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Prescription <%= SecurityUtil.escapeHtml(rx.getPrescriptionCode()) %> - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <nav class="navbar">
        <a href="index.jsp" class="logo"><img src="images/logo.svg" alt="Prescripto Logo" width="150"></a>
        <div style="display:flex;gap:0.75rem;align-items:center;">
            <a href="prescription?action=pdf&id=<%= rx.getId() %>" class="btn-primary" style="text-decoration:none;">Download PDF</a>
            <% if (isOwningDoctor) { %>
                <a href="prescription?action=form&appointmentId=<%= rx.getAppointmentId() %>" class="btn-outline" style="text-decoration:none;">Amend</a>
            <% } %>
            <a href="javascript:history.back()" class="btn-outline" style="text-decoration:none;">Back</a>
        </div>
    </nav>

    <div class="container" style="max-width: 860px;">
        <% if ("issued".equals(request.getParameter("saved"))) { %>
            <div class="alert alert-success">Prescription issued successfully and patient has been notified by email.</div>
        <% } else if ("amended".equals(request.getParameter("saved"))) { %>
            <div class="alert alert-success">Prescription amended. Audit log updated and patient notified.</div>
        <% } %>

        <div style="background:#fff;border:1px solid var(--border-color);border-radius:1rem;overflow:hidden;">
            <div style="background:var(--primary-color);color:#fff;padding:1.75rem 2rem;display:flex;justify-content:space-between;flex-wrap:wrap;gap:1rem;">
                <div>
                    <h2 style="margin:0;font-size:1.5rem;">PRESCRIPTO HEALTH CLINIC</h2>
                    <p style="margin:0.25rem 0 0;opacity:0.9;font-size:0.9rem;">Digital Medical Prescription</p>
                </div>
                <div style="text-align:right;">
                    <div style="font-size:1.15rem;font-weight:700;"><%= SecurityUtil.escapeHtml(rx.getPrescriptionCode()) %></div>
                    <div style="font-size:0.85rem;opacity:0.9;">Status: <%= SecurityUtil.escapeHtml(rx.getStatus()) %></div>
                    <div style="font-size:0.8rem;opacity:0.85;">Issued: <%= SecurityUtil.escapeHtml(rx.getIssuedAt()) %></div>
                </div>
            </div>

            <div style="padding:2rem;">
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:1.5rem;background:#f8f9fd;border:1px solid var(--border-color);border-radius:0.75rem;padding:1.25rem;margin-bottom:1.5rem;">
                    <div>
                        <div style="font-size:0.75rem;font-weight:700;color:var(--primary-color);margin-bottom:0.25rem;">PRESCRIBING DOCTOR</div>
                        <div style="font-weight:600;"><%= SecurityUtil.escapeHtml(rx.getDoctorName()) %></div>
                        <div style="font-size:0.9rem;color:var(--text-light);"><%= SecurityUtil.escapeHtml(rx.getDoctorDegree()) %> - <%= SecurityUtil.escapeHtml(rx.getDoctorSpeciality()) %></div>
                        <div style="font-size:0.8rem;color:var(--text-muted);"><%= SecurityUtil.escapeHtml(rx.getDoctorEmail()) %></div>
                    </div>
                    <div>
                        <div style="font-size:0.75rem;font-weight:700;color:var(--primary-color);margin-bottom:0.25rem;">PATIENT</div>
                        <div style="font-weight:600;"><%= SecurityUtil.escapeHtml(rx.getPatientName()) %></div>
                        <div style="font-size:0.9rem;color:var(--text-light);"><%= SecurityUtil.escapeHtml(rx.getPatientEmail()) %></div>
                        <div style="font-size:0.8rem;color:var(--text-muted);">Appointment #<%= rx.getAppointmentId() %> (<%= SecurityUtil.escapeHtml(rx.getAppointmentDate()) %> <%= SecurityUtil.escapeHtml(rx.getAppointmentTime()) %>)</div>
                    </div>
                </div>

                <h4 style="color:var(--primary-color);font-size:0.85rem;letter-spacing:0.5px;margin-bottom:0.4rem;">DIAGNOSIS</h4>
                <p style="margin-bottom:1.5rem;white-space:pre-line;"><%= SecurityUtil.escapeHtml(rx.getDiagnosis()) %></p>

                <h4 style="color:var(--primary-color);font-size:0.85rem;letter-spacing:0.5px;margin-bottom:0.6rem;">PRESCRIBED MEDICINES (Rx)</h4>
                <table class="data-table" style="margin-bottom:1.5rem;box-shadow:none;border:1px solid var(--border-color);">
                    <thead>
                        <tr><th>Medicine</th><th>Dosage</th><th>Frequency</th><th>Duration</th><th>Notes</th></tr>
                    </thead>
                    <tbody>
                        <% if (rx.getMedicines() != null && !rx.getMedicines().isEmpty()) {
                            for (PrescriptionMedicine m : rx.getMedicines()) { %>
                            <tr>
                                <td><strong><%= SecurityUtil.escapeHtml(m.getMedicineName()) %></strong></td>
                                <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getDosage())) %></td>
                                <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getFrequency())) %></td>
                                <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getDuration())) %></td>
                                <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getNotes())) %></td>
                            </tr>
                        <% } } else { %>
                            <tr><td colspan="5">No medicines listed.</td></tr>
                        <% } %>
                    </tbody>
                </table>

                <% if (rx.getInstructions() != null && !rx.getInstructions().trim().isEmpty()) { %>
                    <h4 style="color:var(--primary-color);font-size:0.85rem;letter-spacing:0.5px;margin-bottom:0.4rem;">MEDICAL INSTRUCTIONS</h4>
                    <p style="margin-bottom:1.5rem;white-space:pre-line;"><%= SecurityUtil.escapeHtml(rx.getInstructions()) %></p>
                <% } %>

                <% if (rx.getFollowUpDate() != null && !rx.getFollowUpDate().trim().isEmpty()) { %>
                    <h4 style="color:var(--primary-color);font-size:0.85rem;letter-spacing:0.5px;margin-bottom:0.4rem;">FOLLOW-UP DATE</h4>
                    <p style="font-weight:600;margin-bottom:1.5rem;"><%= SecurityUtil.escapeHtml(rx.getFollowUpDate()) %></p>
                <% } %>

                <% if (rx.getAuditLogs() != null && !rx.getAuditLogs().isEmpty()) { %>
                    <hr style="border:none;border-top:1px solid var(--border-color);margin:1.5rem 0;">
                    <h4 style="color:var(--text-light);font-size:0.85rem;margin-bottom:0.75rem;">Amendment &amp; Issuance History</h4>
                    <div style="font-size:0.85rem;color:var(--text-light);">
                        <% for (PrescriptionAuditLog log : rx.getAuditLogs()) { %>
                            <div style="padding:0.5rem 0;border-bottom:1px dashed var(--border-color);">
                                <strong><%= SecurityUtil.escapeHtml(log.getAction()) %></strong> by <%= SecurityUtil.escapeHtml(log.getDoctorName()) %>
                                &bull; <%= SecurityUtil.escapeHtml(log.getCreatedAt()) %>
                                &mdash; <%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(log.getChangeSummary())) %>
                            </div>
                        <% } %>
                    </div>
                <% } %>
            </div>
        </div>
    </div>
</body>
</html>
