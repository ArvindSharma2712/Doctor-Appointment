<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.Consultation" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%
    Appointment appt = (Appointment) request.getAttribute("appointment");
    Consultation c = (Consultation) request.getAttribute("consultation");
    if (appt == null || c == null) {
        response.sendRedirect("index.jsp");
        return;
    }
    String jitsiDomain = (String) request.getAttribute("jitsiDomain");
    String displayName = (String) request.getAttribute("displayName");
    Boolean isDoctorObj = (Boolean) request.getAttribute("isDoctor");
    boolean isDoctor = isDoctorObj != null && isDoctorObj;
    String csrfToken = SecurityUtil.getCsrfToken(request);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Online Consultation - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
</head>
<body style="display:flex;flex-direction:column;height:100vh;overflow:hidden;">
    <nav class="navbar" style="padding:0.75rem 1.5rem;">
        <div style="display:flex;align-items:center;gap:1rem;">
            <img src="images/logo.svg" alt="Prescripto" width="130">
            <span style="font-size:0.9rem;color:var(--text-light);">
                <strong><%= SecurityUtil.escapeHtml(appt.getDoctorName()) %></strong> &amp;
                <strong><%= SecurityUtil.escapeHtml(appt.getUserName()) %></strong>
                &bull; Status: <strong style="color:var(--primary-color);"><%= SecurityUtil.escapeHtml(c.getStatus()) %></strong>
            </span>
        </div>
        <div style="display:flex;align-items:center;gap:0.75rem;">
            <% if (isDoctor) { %>
                <% if (!"STARTED".equalsIgnoreCase(c.getStatus()) && !"ENDED".equalsIgnoreCase(c.getStatus())) { %>
                <form action="consultation" method="POST" style="margin:0;">
                    <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                    <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                    <input type="hidden" name="action" value="start">
                    <button type="submit" class="btn-primary" style="background:#10b981;">Start Consultation</button>
                </form>
                <% } %>
                <form action="consultation" method="POST" style="margin:0;" onsubmit="return confirm('End consultation and mark appointment Completed?');">
                    <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                    <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                    <input type="hidden" name="action" value="end">
                    <button type="submit" class="btn-primary" style="background:#ef4444;">End &amp; Issue Rx</button>
                </form>
                <a href="doctorDashboard?view=appointments" class="btn-outline" style="text-decoration:none;">Leave</a>
            <% } else { %>
                <a href="prescription" class="btn-outline" style="text-decoration:none;">My Prescriptions</a>
                <a href="my-appointments.jsp" class="btn-primary" style="text-decoration:none;">Leave Room</a>
            <% } %>
        </div>
    </nav>

    <div style="flex:1;background:#0f172a;position:relative;">
        <div id="jitsi-container" style="width:100%;height:100%;"></div>
    </div>

    <script src="https://<%= SecurityUtil.escapeHtml(jitsiDomain) %>/external_api.js"></script>
    <script>
        (function () {
            const domain = '<%= SecurityUtil.escapeHtml(jitsiDomain) %>';
            const container = document.getElementById('jitsi-container');
            if (typeof JitsiMeetExternalAPI === 'undefined') {
                container.innerHTML = '<div style="color:#fff;text-align:center;padding:3rem;"><h3>Unable to load Jitsi Meet</h3><p style="margin-top:0.5rem;opacity:0.8;">Ensure internet access to ' + domain + ' is available.</p></div>';
                return;
            }
            new JitsiMeetExternalAPI(domain, {
                roomName: '<%= SecurityUtil.escapeHtml(c.getRoomName()) %>',
                parentNode: container,
                width: '100%',
                height: '100%',
                userInfo: {
                    displayName: '<%= SecurityUtil.escapeHtml(displayName) %>'
                },
                configOverwrite: {
                    prejoinPageEnabled: true,
                    disableDeepLinking: true
                },
                interfaceConfigOverwrite: {
                    SHOW_JITSI_WATERMARK: false
                }
            });
        })();
    </script>
</body>
</html>
