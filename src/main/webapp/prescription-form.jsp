<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.Prescription" %>
<%@ page import="com.prescripto.model.PrescriptionMedicine" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%
    Appointment appt = (Appointment) request.getAttribute("appointment");
    Prescription existing = (Prescription) request.getAttribute("prescription");
    if (appt == null) {
        response.sendRedirect("doctorDashboard?view=appointments");
        return;
    }
    boolean isAmend = existing != null;
    String csrfToken = SecurityUtil.getCsrfToken(request);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= isAmend ? "Amend" : "Issue" %> Prescription - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <nav class="navbar">
        <a href="doctorDashboard" class="logo"><img src="images/logo.svg" alt="Prescripto Logo" width="150"></a>
        <a href="doctorDashboard?view=appointments" class="btn-outline" style="text-decoration:none;">Back to Appointments</a>
    </nav>

    <div class="container" style="max-width: 920px;">
        <div class="booking-form-card">
            <h2 style="margin-bottom:0.25rem;"><%= isAmend ? "Amend Digital Prescription (" + SecurityUtil.escapeHtml(existing.getPrescriptionCode()) + ")" : "Create Digital Prescription" %></h2>
            <p style="color:var(--text-light);margin-bottom:1.5rem;">
                Patient: <strong><%= SecurityUtil.escapeHtml(appt.getUserName()) %></strong>
                &bull; Appointment #<%= appt.getId() %>
                (<%= SecurityUtil.escapeHtml(appt.getAppointmentDate()) %> | <%= SecurityUtil.escapeHtml(appt.getAppointmentTime()) %>)
            </p>

            <form action="prescription" method="POST">
                <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                <input type="hidden" name="action" value="<%= isAmend ? "amend" : "issue" %>">
                <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                <% if (isAmend) { %>
                    <input type="hidden" name="prescriptionId" value="<%= existing.getId() %>">
                <% } %>

                <div class="form-group">
                    <label>Diagnosis *</label>
                    <textarea name="diagnosis" required rows="3" style="width:100%;padding:0.75rem;border:1px solid var(--border-color);border-radius:0.5rem;" placeholder="Enter clinical diagnosis..."><%= isAmend ? SecurityUtil.escapeHtml(existing.getDiagnosis()) : "" %></textarea>
                </div>

                <div class="form-group">
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.5rem;">
                        <label style="margin:0;">Medicines (Rx)</label>
                        <button type="button" id="addMedBtn" class="btn-outline" style="padding:0.3rem 0.9rem;font-size:0.85rem;">+ Add Medicine</button>
                    </div>
                    <div id="medRows">
                        <% if (isAmend && existing.getMedicines() != null && !existing.getMedicines().isEmpty()) {
                            for (PrescriptionMedicine m : existing.getMedicines()) { %>
                            <div class="med-row" style="display:grid;grid-template-columns:2fr 1fr 1fr 1fr 1.5fr auto;gap:0.5rem;margin-bottom:0.5rem;align-items:center;">
                                <input type="text" name="medName" required placeholder="Medicine name" value="<%= SecurityUtil.escapeHtml(m.getMedicineName()) %>">
                                <input type="text" name="medDosage" placeholder="Dosage (500mg)" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getDosage())) %>">
                                <input type="text" name="medFrequency" placeholder="Freq (1-0-1)" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getFrequency())) %>">
                                <input type="text" name="medDuration" placeholder="5 days" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getDuration())) %>">
                                <input type="text" name="medNotes" placeholder="After meals" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(m.getNotes())) %>">
                                <button type="button" class="remove-med" style="background:#fee2e2;color:#ef4444;border:none;border-radius:0.375rem;padding:0.5rem 0.65rem;cursor:pointer;">&times;</button>
                            </div>
                        <% } } else { %>
                            <div class="med-row" style="display:grid;grid-template-columns:2fr 1fr 1fr 1fr 1.5fr auto;gap:0.5rem;margin-bottom:0.5rem;align-items:center;">
                                <input type="text" name="medName" required placeholder="Medicine name">
                                <input type="text" name="medDosage" placeholder="Dosage (500mg)">
                                <input type="text" name="medFrequency" placeholder="Freq (1-0-1)">
                                <input type="text" name="medDuration" placeholder="5 days">
                                <input type="text" name="medNotes" placeholder="After meals">
                                <button type="button" class="remove-med" style="background:#fee2e2;color:#ef4444;border:none;border-radius:0.375rem;padding:0.5rem 0.65rem;cursor:pointer;">&times;</button>
                            </div>
                        <% } %>
                    </div>
                </div>

                <div class="form-group">
                    <label>Medical Instructions / Advice</label>
                    <textarea name="instructions" rows="3" style="width:100%;padding:0.75rem;border:1px solid var(--border-color);border-radius:0.5rem;" placeholder="Rest, hydration, dietary advice..."><%= isAmend ? SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(existing.getInstructions())) : "" %></textarea>
                </div>

                <div class="form-group" style="max-width:260px;">
                    <label>Follow-up Date (optional)</label>
                    <input type="date" name="followUpDate" value="<%= isAmend ? SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(existing.getFollowUpDate())) : "" %>">
                </div>

                <% if (isAmend) { %>
                <div class="form-group">
                    <label>Amendment Summary (Audit Log) *</label>
                    <input type="text" name="changeSummary" required placeholder="Reason for amending prescription...">
                </div>
                <% } %>

                <div style="display:flex;gap:1rem;margin-top:1.5rem;">
                    <button type="submit" class="btn-primary" style="padding:0.75rem 2rem;"><%= isAmend ? "Save Amendment" : "Issue Prescription" %></button>
                    <a href="doctorDashboard?view=appointments" class="btn-outline" style="text-decoration:none;display:inline-flex;align-items:center;">Cancel</a>
                </div>
            </form>
        </div>
    </div>

    <script>
        const medRows = document.getElementById('medRows');
        document.getElementById('addMedBtn').addEventListener('click', () => {
            const div = document.createElement('div');
            div.className = 'med-row';
            div.style.cssText = 'display:grid;grid-template-columns:2fr 1fr 1fr 1fr 1.5fr auto;gap:0.5rem;margin-bottom:0.5rem;align-items:center;';
            div.innerHTML = '<input type="text" name="medName" required placeholder="Medicine name">' +
                '<input type="text" name="medDosage" placeholder="Dosage (500mg)">' +
                '<input type="text" name="medFrequency" placeholder="Freq (1-0-1)">' +
                '<input type="text" name="medDuration" placeholder="5 days">' +
                '<input type="text" name="medNotes" placeholder="After meals">' +
                '<button type="button" class="remove-med" style="background:#fee2e2;color:#ef4444;border:none;border-radius:0.375rem;padding:0.5rem 0.65rem;cursor:pointer;">&times;</button>';
            medRows.appendChild(div);
        });
        medRows.addEventListener('click', (e) => {
            if (e.target.classList.contains('remove-med') && medRows.querySelectorAll('.med-row').length > 1) {
                e.target.closest('.med-row').remove();
            }
        });
    </script>
</body>
</html>
