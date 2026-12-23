<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.Doctor" %>
<%@ page import="com.prescripto.model.DoctorAvailability" %>
<%@ page import="com.prescripto.model.DoctorBlockedDate" %>
<%@ page import="com.prescripto.model.Prescription" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.util.Date" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%@ page import="com.prescripto.util.SpecializationCatalog" %>
<%
    Doctor doctor = (Doctor) session.getAttribute("doctor");
    if (doctor == null) {
        response.sendRedirect("doctor-login.jsp");
        return;
    }
    String csrfToken = SecurityUtil.getCsrfToken(request);
    
    String view = request.getAttribute("view") != null ? (String) request.getAttribute("view") : "dashboard";
    int earnings = request.getAttribute("earnings") != null ? (Integer) request.getAttribute("earnings") : 0;
    int appointmentCount = request.getAttribute("appointmentCount") != null ? (Integer) request.getAttribute("appointmentCount") : 0;
    int patientCount = request.getAttribute("patientCount") != null ? (Integer) request.getAttribute("patientCount") : 0;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Doctor Dashboard - Prescripto</title>
    <link rel="icon" type="image/svg+xml" href="images/logo.svg">
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <style>
        :root {
            --primary-color: #5f6fff;
            --bg-color: #f8f9fd;
            --sidebar-bg: #ffffff;
            --text-dark: #1f2937;
            --text-gray: #4b5563;
            --text-light: #9ca3af;
            --border-color: #e5e7eb;
            --white: #ffffff;
        }

        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
            font-family: 'Outfit', sans-serif;
        }

        body {
            background-color: var(--bg-color);
            display: flex;
            flex-direction: column;
            height: 100vh;
            overflow: hidden;
        }

        /* Top Navbar */
        .top-navbar {
            background: var(--white);
            height: 70px;
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 0 2rem;
            border-bottom: 1px solid var(--border-color);
            flex-shrink: 0;
            z-index: 10;
        }

        .brand {
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .brand img {
            height: 35px;
        }
        
        .brand span {
            font-size: 0.75rem;
            color: var(--text-gray);
            margin-top: -5px;
        }

        .role-badge {
            background: white;
            color: var(--text-gray);
            padding: 0.25rem 1rem;
            border-radius: 999px;
            font-size: 0.8rem;
            font-weight: 500;
            border: 1px solid var(--border-color);
        }

        .btn-logout {
            background: var(--primary-color);
            color: white;
            border: none;
            padding: 0.5rem 2rem;
            border-radius: 999px;
            cursor: pointer;
            font-size: 0.9rem;
            font-weight: 500;
            text-decoration: none;
        }

        /* Main Layout */
        .main-layout {
            display: flex;
            flex: 1;
            overflow: hidden;
        }

        /* Sidebar */
        .sidebar {
            width: 250px;
            background: var(--sidebar-bg);
            border-right: 1px solid var(--border-color);
            display: flex;
            flex-direction: column;
            padding-top: 1rem;
        }

        .nav-item {
            display: flex;
            align-items: center;
            gap: 1rem;
            padding: 1rem 2rem;
            color: var(--text-dark);
            text-decoration: none;
            font-weight: 500;
            font-size: 0.95rem;
            border-left: 4px solid transparent;
            transition: all 0.2s;
        }

        .nav-item:hover {
            background: var(--bg-color);
        }

        .nav-item.active {
            background: #f0f4ff;
            border-left-color: var(--primary-color);
            color: var(--primary-color);
        }

        .nav-item svg {
            width: 20px;
            height: 20px;
            stroke: currentColor;
            fill: none;
            stroke-width: 2;
        }

        /* Content Area */
        .content-area {
            flex: 1;
            padding: 2rem;
            overflow-y: auto;
        }

        /* Dashboard View */
        .stats-grid {
            display: flex;
            gap: 1.5rem;
            margin-bottom: 2rem;
        }

        .stat-card {
            background: var(--white);
            padding: 1.5rem;
            border-radius: 0.5rem;
            display: flex;
            align-items: center;
            gap: 1.5rem;
            border: 1px solid var(--border-color);
            flex: 1;
            max-width: 250px;
        }

        .stat-icon {
            width: 50px;
            height: 50px;
        }

        .stat-info h3 {
            font-size: 1.5rem;
            color: var(--text-dark);
            margin-bottom: 0.25rem;
        }

        .stat-info p {
            color: var(--text-light);
            font-size: 0.85rem;
            font-weight: 500;
        }

        .panel {
            background: var(--white);
            border-radius: 0.5rem;
            border: 1px solid var(--border-color);
            overflow: hidden;
            max-width: 800px;
        }

        .panel-header {
            padding: 1.25rem 1.5rem;
            border-bottom: 1px solid var(--border-color);
            display: flex;
            align-items: center;
            gap: 0.75rem;
            color: var(--text-dark);
            font-weight: 600;
            font-size: 1rem;
        }
        
        .panel-header svg {
            stroke: var(--primary-color);
        }

        .booking-item {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 1rem 1.5rem;
            border-bottom: 1px solid var(--border-color);
        }

        .booking-item:last-child {
            border-bottom: none;
        }

        .user-info {
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .user-avatar {
            width: 40px;
            height: 40px;
            border-radius: 50%;
            object-fit: cover;
            background: #e2e5ff;
        }

        .user-details h4 {
            color: var(--text-dark);
            font-size: 0.95rem;
            font-weight: 500;
        }

        .user-details p {
            color: var(--text-gray);
            font-size: 0.8rem;
            margin-top: 0.25rem;
        }

        .status-action {
            display: flex;
            align-items: center;
            gap: 0.5rem;
        }

        .btn-action {
            width: 32px;
            height: 32px;
            border-radius: 50%;
            display: flex;
            align-items: center;
            justify-content: center;
            border: none;
            cursor: pointer;
            transition: opacity 0.2s;
        }

        .btn-action:hover {
            opacity: 0.8;
        }

        .btn-cancel {
            background: #fee2e2;
            color: #ef4444;
        }

        .btn-accept {
            background: #dcfce7;
            color: #22c55e;
        }
        
        .status-text {
            font-size: 0.85rem;
            font-weight: 500;
        }

        .status-completed { color: #22c55e; }
        .status-cancelled { color: #ef4444; }

    </style>
</head>
<body>
    <div class="top-navbar">
        <div class="brand">
            <div style="display: flex; flex-direction: column;">
                <a href="index.jsp"><img src="images/logo.svg" alt="Prescripto Logo" style="height: 35px; width: auto;"></a>
                <span style="font-size: 0.65rem; color: #4b5563; font-weight: 500; margin-top: 2px; text-transform: uppercase; letter-spacing: 0.5px;">Dashboard Panel</span>
            </div>
            <span class="role-badge">Doctor</span>
        </div>
        <div style="display:flex;align-items:center;gap:1rem;">
            <jsp:include page="includes/notification-bell.jsp">
                <jsp:param name="role" value="DOCTOR"/>
            </jsp:include>
            <a href="doctorAuth?action=logout" class="btn-logout">Logout</a>
        </div>
    </div>

    <div class="main-layout">
        <div class="sidebar">
            <a href="doctorDashboard?view=dashboard" class="nav-item <%= view.equals("dashboard") ? "active" : "" %>">
                <svg viewBox="0 0 24 24"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"></path><polyline points="9 22 9 12 15 12 15 22"></polyline></svg>
                Dashboard
            </a>
            <a href="doctorDashboard?view=appointments" class="nav-item <%= view.equals("appointments") ? "active" : "" %>">
                <svg viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>
                Appointments
            </a>
            <a href="doctorDashboard?view=availability" class="nav-item <%= view.equals("availability") ? "active" : "" %>">
                <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                Availability
            </a>
            <a href="doctorDashboard?view=prescriptions" class="nav-item <%= view.equals("prescriptions") ? "active" : "" %>">
                <svg viewBox="0 0 24 24"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline><line x1="16" y1="13" x2="8" y2="13"></line><line x1="16" y1="17" x2="8" y2="17"></line></svg>
                Prescriptions
            </a>
            <a href="doctorDashboard?view=profile" class="nav-item <%= view.equals("profile") ? "active" : "" %>">
                <svg viewBox="0 0 24 24"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path><circle cx="12" cy="7" r="4"></circle></svg>
                Profile
            </a>
        </div>

        <div class="content-area">
            <% if (view.equals("dashboard")) { %>
                <div class="stats-grid">
                    <div class="stat-card">
                        <img src="images/earning_icon.svg" onerror="this.src='images/info_icon.svg';" class="stat-icon" alt="Earnings">
                        <div class="stat-info">
                            <h3>$ <%= earnings %></h3>
                            <p>Earnings</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <img src="images/appointments_icon.svg" onerror="this.src='images/info_icon.svg';" class="stat-icon" alt="Appointments">
                        <div class="stat-info">
                            <h3><%= appointmentCount %></h3>
                            <p>Appointments</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <img src="images/patients_icon.svg" onerror="this.src='images/info_icon.svg';" class="stat-icon" alt="Patients">
                        <div class="stat-info">
                            <h3><%= patientCount %></h3>
                            <p>Patients</p>
                        </div>
                    </div>
                </div>

                <div class="panel">
                    <div class="panel-header">
                        <svg width="20" height="20" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>
                        Latest Bookings
                    </div>
                    <div class="panel-body">
                        <%
                            List<Appointment> appointments = (List<Appointment>) request.getAttribute("appointments");
                            if (appointments != null && !appointments.isEmpty()) {
                                int count = 0;
                                for (Appointment appt : appointments) {
                                    if(count >= 5) break; // show only 5 latest in dashboard
                                    
                                    String formattedDate = appt.getAppointmentDate();
                                    try {
                                        SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd");
                                        Date date = inFormat.parse(appt.getAppointmentDate());
                                        SimpleDateFormat outFormat = new SimpleDateFormat("d MMM yyyy");
                                        formattedDate = outFormat.format(date);
                                    } catch(Exception e) {}
                        %>
                        <div class="booking-item">
                            <div class="user-info">
                                <img src="images/profile_pic.png" class="user-avatar" alt="Patient">
                                <div class="user-details">
                                    <h4><%= SecurityUtil.escapeHtml(appt.getUserName()) %></h4>
                                    <p>Booking on <%= formattedDate %></p>
                                </div>
                            </div>
                            <div class="status-action">
                                <% if("Pending".equalsIgnoreCase(appt.getStatus())) { %>
                                    <form action="doctorDashboard" method="POST" style="margin: 0; display: inline;">
                                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                        <input type="hidden" name="action" value="updateStatus">
                                        <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                        <button type="submit" name="status" value="Cancelled" class="btn-action btn-cancel" title="Reject">
                                            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>
                                        </button>
                                    </form>
                                    <form action="doctorDashboard" method="POST" style="margin: 0; display: inline;">
                                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                        <input type="hidden" name="action" value="updateStatus">
                                        <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                        <button type="submit" name="status" value="Completed" class="btn-action btn-accept" title="Accept">
                                            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                                        </button>
                                    </form>
                                <% } else { %>
                                    <span class="status-text status-<%= appt.getStatus().toLowerCase() %>"><%= appt.getStatus() %></span>
                                <% } %>
                            </div>
                        </div>
                        <%
                                count++;
                                }
                            } else {
                        %>
                        <div style="padding: 2rem; text-align: center; color: var(--text-gray);">
                            No bookings found.
                        </div>
                        <% } %>
                    </div>
                </div>

            <% } else if (view.equals("appointments")) { %>
                
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">All Appointments</h2>
                <div style="background: var(--white); border-radius: 0.5rem; border: 1px solid var(--border-color); overflow: hidden;">
                    <table style="width: 100%; border-collapse: collapse; text-align: left;">
                        <thead>
                            <tr style="border-bottom: 1px solid var(--border-color);">
                                <th style="padding: 1.25rem 1.5rem; font-weight: 500; color: var(--text-gray); font-size: 0.9rem;">#</th>
                                <th style="padding: 1.25rem 1.5rem; font-weight: 500; color: var(--text-gray); font-size: 0.9rem;">Patient</th>
                                <th style="padding: 1.25rem 1.5rem; font-weight: 500; color: var(--text-gray); font-size: 0.9rem;">Date & Time</th>
                                <th style="padding: 1.25rem 1.5rem; font-weight: 500; color: var(--text-gray); font-size: 0.9rem;">Fees</th>
                                <th style="padding: 1.25rem 1.5rem; font-weight: 500; color: var(--text-gray); font-size: 0.9rem;">Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <%
                                List<Appointment> appointments = (List<Appointment>) request.getAttribute("appointments");
                                if (appointments != null && !appointments.isEmpty()) {
                                    int index = 1;
                                    for(Appointment appt : appointments) {
                                        String formattedDate = appt.getAppointmentDate();
                                        try {
                                            SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd");
                                            Date date = inFormat.parse(appt.getAppointmentDate());
                                            SimpleDateFormat outFormat = new SimpleDateFormat("d MMM yyyy");
                                            formattedDate = outFormat.format(date);
                                        } catch(Exception e) {}
                            %>
                            <tr style="border-bottom: 1px solid var(--border-color); transition: background-color 0.2s;" onmouseover="this.style.backgroundColor='#f9fafb'" onmouseout="this.style.backgroundColor='transparent'">
                                <td style="padding: 1.25rem 1.5rem; color: var(--text-dark); font-size: 0.95rem;"><%= index++ %></td>
                                <td style="padding: 1.25rem 1.5rem; color: var(--text-dark); font-size: 0.95rem; display: flex; align-items: center; gap: 0.75rem;">
                                    <img src="images/profile_pic.png" style="width: 32px; height: 32px; border-radius: 50%; object-fit: cover;">
                                    <%= SecurityUtil.escapeHtml(appt.getUserName()) %>
                                </td>
                                <td style="padding: 1.25rem 1.5rem; color: var(--text-gray); font-size: 0.9rem;"><%= formattedDate %>, <%= appt.getAppointmentTime() %></td>
                                <td style="padding: 1.25rem 1.5rem; color: var(--text-dark); font-size: 0.95rem;">$<%= appt.getDoctorFees() %></td>
                                <td style="padding: 1.25rem 1.5rem;">
                                    <div class="status-action">
                                        <% if("Pending".equalsIgnoreCase(appt.getStatus())) { %>
                                            <form action="doctorDashboard" method="POST" style="margin: 0; display: inline;">
                                                <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                                <input type="hidden" name="action" value="updateStatus">
                                                <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                                <button type="submit" name="status" value="Cancelled" class="btn-action btn-cancel" title="Reject">
                                                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>
                                                </button>
                                            </form>
                                            <form action="doctorDashboard" method="POST" style="margin: 0; display: inline;">
                                                <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                                <input type="hidden" name="action" value="updateStatus">
                                                <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                                <button type="submit" name="status" value="Completed" class="btn-action btn-accept" title="Accept">
                                                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                                                </button>
                                            </form>
                                        <% } else { %>
                                            <span class="status-text status-<%= appt.getStatus().toLowerCase() %>"><%= appt.getStatus() %></span>
                                        <% } %>
                                        <% if ("ONLINE".equalsIgnoreCase(appt.getConsultationType()) && !"Cancelled".equalsIgnoreCase(appt.getStatus()) && !"Rejected".equalsIgnoreCase(appt.getStatus())) { %>
                                            <a href="consultation?appointmentId=<%= appt.getId() %>" style="margin-left:0.5rem;font-size:0.78rem;padding:0.25rem 0.65rem;background:#10b981;color:#fff;border-radius:999px;text-decoration:none;">Video</a>
                                        <% } %>
                                        <a href="prescription?action=form&appointmentId=<%= appt.getId() %>" style="margin-left:0.5rem;font-size:0.78rem;padding:0.25rem 0.65rem;border:1px solid var(--primary-color);color:var(--primary-color);border-radius:999px;text-decoration:none;">Generate Prescription</a>
                                    </div>
                                </td>
                            </tr>
                            <%
                                    }
                                } else {
                            %>
                            <tr>
                                <td colspan="5" style="padding: 2rem; text-align: center; color: var(--text-gray);">No appointments found.</td>
                            </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("availability")) {
                List<DoctorAvailability> weekly = (List<DoctorAvailability>) request.getAttribute("weeklySchedule");
                List<DoctorBlockedDate> blocked = (List<DoctorBlockedDate>) request.getAttribute("blockedDates");
                int currentDur = (weekly != null && !weekly.isEmpty()) ? weekly.get(0).getSlotDurationMinutes() : 30;
            %>
                <h2 style="font-size: 1.35rem; font-weight: 600; margin-bottom: 1rem; color: var(--text-dark);">Working Schedule &amp; Availability</h2>
                <% if ("schedule".equals(request.getParameter("saved"))) { %>
                    <div style="background:#dcfce7;color:#166534;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;">Weekly schedule saved successfully.</div>
                <% } else if ("block".equals(request.getParameter("saved"))) { %>
                    <div style="background:#dcfce7;color:#166534;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;">Holiday / blocked slot added.</div>
                <% } else if ("deleted".equals(request.getParameter("saved"))) { %>
                    <div style="background:#fef3c7;color:#92400e;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;">Blocked date removed.</div>
                <% } %>

                <div style="background: var(--white); border: 1px solid var(--border-color); border-radius: 0.75rem; padding: 1.5rem; margin-bottom: 2rem; max-width: 960px;">
                    <form action="availability" method="POST">
                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                        <input type="hidden" name="action" value="saveSchedule">

                        <div style="display:flex;align-items:center;gap:1rem;margin-bottom:1.25rem;">
                            <label style="font-weight:500;color:var(--text-dark);">Appointment Duration (minutes):</label>
                            <select name="slotDuration" style="padding:0.5rem 0.75rem;border:1px solid var(--border-color);border-radius:0.5rem;background:white;">
                                <option value="15" <%= currentDur == 15 ? "selected" : "" %>>15 min</option>
                                <option value="20" <%= currentDur == 20 ? "selected" : "" %>>20 min</option>
                                <option value="30" <%= currentDur == 30 ? "selected" : "" %>>30 min</option>
                                <option value="45" <%= currentDur == 45 ? "selected" : "" %>>45 min</option>
                                <option value="60" <%= currentDur == 60 ? "selected" : "" %>>60 min</option>
                            </select>
                        </div>

                        <div style="overflow-x:auto;">
                            <table style="width:100%;border-collapse:collapse;text-align:left;">
                                <thead>
                                    <tr style="border-bottom:1px solid var(--border-color);color:var(--text-gray);font-size:0.85rem;">
                                        <th style="padding:0.75rem;">Day</th>
                                        <th style="padding:0.75rem;">Working</th>
                                        <th style="padding:0.75rem;">Open</th>
                                        <th style="padding:0.75rem;">Close</th>
                                        <th style="padding:0.75rem;">Break Start</th>
                                        <th style="padding:0.75rem;">Break End</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% if (weekly != null) { for (DoctorAvailability da : weekly) { int d = da.getDayOfWeek(); %>
                                    <tr style="border-bottom:1px solid var(--border-color);">
                                        <td style="padding:0.75rem;font-weight:500;"><%= da.getDayName() %></td>
                                        <td style="padding:0.75rem;"><input type="checkbox" name="working_<%= d %>" <%= da.isWorking() ? "checked" : "" %> style="accent-color:var(--primary-color);width:16px;height:16px;"></td>
                                        <td style="padding:0.75rem;"><input type="time" name="start_<%= d %>" value="<%= SecurityUtil.escapeHtml(da.getStartTime()) %>" style="padding:0.35rem;border:1px solid var(--border-color);border-radius:0.375rem;"></td>
                                        <td style="padding:0.75rem;"><input type="time" name="end_<%= d %>" value="<%= SecurityUtil.escapeHtml(da.getEndTime()) %>" style="padding:0.35rem;border:1px solid var(--border-color);border-radius:0.375rem;"></td>
                                        <td style="padding:0.75rem;"><input type="time" name="breakStart_<%= d %>" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(da.getBreakStart())) %>" style="padding:0.35rem;border:1px solid var(--border-color);border-radius:0.375rem;"></td>
                                        <td style="padding:0.75rem;"><input type="time" name="breakEnd_<%= d %>" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(da.getBreakEnd())) %>" style="padding:0.35rem;border:1px solid var(--border-color);border-radius:0.375rem;"></td>
                                    </tr>
                                    <% } } %>
                                </tbody>
                            </table>
                        </div>

                        <div style="margin-top:1.25rem;">
                            <button type="submit" style="background:var(--primary-color);color:white;border:none;padding:0.65rem 1.75rem;border-radius:999px;font-weight:500;cursor:pointer;">Save Weekly Schedule</button>
                        </div>
                    </form>
                </div>

                <div style="background: var(--white); border: 1px solid var(--border-color); border-radius: 0.75rem; padding: 1.5rem; max-width: 960px;">
                    <h3 style="font-size:1.1rem;margin-bottom:1rem;color:var(--text-dark);">Holidays &amp; Blocked Time Slots</h3>
                    <form action="availability" method="POST" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:0.75rem;margin-bottom:1.5rem;align-items:end;">
                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                        <input type="hidden" name="action" value="addBlock">
                        <div>
                            <label style="display:block;font-size:0.8rem;color:var(--text-gray);margin-bottom:0.25rem;">Date</label>
                            <input type="date" name="blockedDate" required style="width:100%;padding:0.5rem;border:1px solid var(--border-color);border-radius:0.375rem;">
                        </div>
                        <div>
                            <label style="display:block;font-size:0.8rem;color:var(--text-gray);margin-bottom:0.25rem;">From (optional)</label>
                            <input type="time" name="startTime" style="width:100%;padding:0.5rem;border:1px solid var(--border-color);border-radius:0.375rem;">
                        </div>
                        <div>
                            <label style="display:block;font-size:0.8rem;color:var(--text-gray);margin-bottom:0.25rem;">To (optional)</label>
                            <input type="time" name="endTime" style="width:100%;padding:0.5rem;border:1px solid var(--border-color);border-radius:0.375rem;">
                        </div>
                        <div>
                            <label style="display:block;font-size:0.8rem;color:var(--text-gray);margin-bottom:0.25rem;">Reason</label>
                            <input type="text" name="reason" placeholder="Holiday / Meeting" style="width:100%;padding:0.5rem;border:1px solid var(--border-color);border-radius:0.375rem;">
                        </div>
                        <div>
                            <button type="submit" style="width:100%;background:#ef4444;color:white;border:none;padding:0.55rem 1rem;border-radius:0.375rem;font-weight:500;cursor:pointer;">Block Date/Slot</button>
                        </div>
                    </form>

                    <% if (blocked != null && !blocked.isEmpty()) { %>
                    <table style="width:100%;border-collapse:collapse;text-align:left;font-size:0.9rem;">
                        <thead>
                            <tr style="border-bottom:1px solid var(--border-color);color:var(--text-gray);">
                                <th style="padding:0.6rem;">Date</th>
                                <th style="padding:0.6rem;">Type / Time</th>
                                <th style="padding:0.6rem;">Reason</th>
                                <th style="padding:0.6rem;">Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% for (DoctorBlockedDate b : blocked) { %>
                            <tr style="border-bottom:1px solid var(--border-color);">
                                <td style="padding:0.6rem;"><%= SecurityUtil.escapeHtml(b.getBlockedDate()) %></td>
                                <td style="padding:0.6rem;"><%= b.isFullDay() ? "Full Day Holiday" : SecurityUtil.escapeHtml(b.getStartTime() + " - " + b.getEndTime()) %></td>
                                <td style="padding:0.6rem;"><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(b.getReason())) %></td>
                                <td style="padding:0.6rem;">
                                    <form action="availability" method="POST" style="margin:0;">
                                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                        <input type="hidden" name="action" value="deleteBlock">
                                        <input type="hidden" name="blockId" value="<%= b.getId() %>">
                                        <button type="submit" style="background:none;border:none;color:#ef4444;cursor:pointer;font-weight:500;">Remove</button>
                                    </form>
                                </td>
                            </tr>
                            <% } %>
                        </tbody>
                    </table>
                    <% } else { %>
                        <p style="color:var(--text-gray);font-size:0.9rem;">No blocked dates or holidays configured.</p>
                    <% } %>
                </div>

            <% } else if (view.equals("prescriptions")) {
                List<Prescription> prescriptions = (List<Prescription>) request.getAttribute("prescriptions");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Prescription History</h2>
                <div style="background: var(--white); border-radius: 0.5rem; border: 1px solid var(--border-color); overflow: hidden;">
                    <table style="width: 100%; border-collapse: collapse; text-align: left;">
                        <thead>
                            <tr style="border-bottom: 1px solid var(--border-color);">
                                <th style="padding: 1rem 1.25rem; color: var(--text-gray); font-size: 0.9rem;">Code</th>
                                <th style="padding: 1rem 1.25rem; color: var(--text-gray); font-size: 0.9rem;">Patient</th>
                                <th style="padding: 1rem 1.25rem; color: var(--text-gray); font-size: 0.9rem;">Status</th>
                                <th style="padding: 1rem 1.25rem; color: var(--text-gray); font-size: 0.9rem;">Issued</th>
                                <th style="padding: 1rem 1.25rem; color: var(--text-gray); font-size: 0.9rem;">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (prescriptions != null && !prescriptions.isEmpty()) {
                                for (Prescription rx : prescriptions) { %>
                                <tr style="border-bottom: 1px solid var(--border-color);">
                                    <td style="padding: 1rem 1.25rem;"><strong><%= SecurityUtil.escapeHtml(rx.getPrescriptionCode()) %></strong></td>
                                    <td style="padding: 1rem 1.25rem;"><%= SecurityUtil.escapeHtml(rx.getPatientName()) %></td>
                                    <td style="padding: 1rem 1.25rem;"><%= SecurityUtil.escapeHtml(rx.getStatus()) %></td>
                                    <td style="padding: 1rem 1.25rem;"><%= SecurityUtil.escapeHtml(rx.getIssuedAt()) %></td>
                                    <td style="padding: 1rem 1.25rem; display:flex; gap:0.5rem;">
                                        <a href="prescription?action=view&id=<%= rx.getId() %>" style="padding:0.3rem 0.75rem;border:1px solid var(--border-color);border-radius:999px;text-decoration:none;font-size:0.8rem;color:var(--text-dark);">View</a>
                                        <a href="prescription?action=form&appointmentId=<%= rx.getAppointmentId() %>" style="padding:0.3rem 0.75rem;border:1px solid var(--primary-color);border-radius:999px;text-decoration:none;font-size:0.8rem;color:var(--primary-color);">Amend</a>
                                        <a href="prescription?action=pdf&id=<%= rx.getId() %>" style="padding:0.3rem 0.75rem;background:var(--primary-color);color:#fff;border-radius:999px;text-decoration:none;font-size:0.8rem;">PDF</a>
                                    </td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="5" style="padding:2rem;text-align:center;color:var(--text-gray);">No prescriptions issued yet.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("profile")) { %>
                
                <div id="profile-container" style="max-width: 600px; margin: 0 auto; margin-top: 1rem;">
                    <!-- Image Header -->
                    <% if (doctor.isMustChangePassword()) { %>
                        <div style="background:#fef3c7;color:#92400e;border:1px solid #fde68a;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;font-size:0.88rem;">
                            You are using a default demo password. Please update it below for better security.
                        </div>
                    <% } %>
                    <% if ("updated".equals(request.getParameter("pwd"))) { %>
                        <div style="background:#dcfce7;color:#166534;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;font-size:0.88rem;">Password updated successfully.</div>
                    <% } else if ("wrong".equals(request.getParameter("pwd"))) { %>
                        <div style="background:#fee2e2;color:#991b1b;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;font-size:0.88rem;">Current password is incorrect.</div>
                    <% } else if ("short".equals(request.getParameter("pwd"))) { %>
                        <div style="background:#fee2e2;color:#991b1b;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;font-size:0.88rem;">New password must be at least 6 characters.</div>
                    <% } %>
                    <div style="background: #5f6fff; border-radius: 0.5rem 0.5rem 0 0; padding: 2rem; text-align: center;">
                        <img src="<%= doctor.getImage() != null && doctor.getImage().startsWith("data:image") ? doctor.getImage() : "images/" + doctor.getImage() %>" style="max-height: 250px; width: auto; max-width: 100%; object-fit: contain;">
                    </div>
                    
                    <!-- VIEW MODE -->
                    <div id="view-mode" style="background: var(--white); padding: 2rem; border-radius: 0 0 0.5rem 0.5rem; border: 1px solid var(--border-color); border-top: none;">
                        <h3 style="font-size: 1.8rem; color: var(--text-dark); margin-bottom: 0.25rem;"><%= doctor.getName() %></h3>
                        <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 1.5rem;">
                            <span style="color: var(--text-gray); font-size: 0.9rem;">
                                <%= SecurityUtil.escapeHtml(doctor.getDegree()) %> - <%= SecurityUtil.escapeHtml(SpecializationCatalog.getMedicalName(doctor.getSpeciality())) %>
                                (<strong style="color: var(--primary-color);"><%= SecurityUtil.escapeHtml(SpecializationCatalog.getCommonName(doctor.getSpeciality())) %></strong>)
                            </span>
                            <span style="border: 1px solid var(--border-color); padding: 0.1rem 0.5rem; border-radius: 1rem; font-size: 0.75rem; color: var(--text-gray);"><%= SecurityUtil.escapeHtml(doctor.getExperience()) %></span>
                        </div>
                        
                        <div style="margin-bottom: 1.5rem;">
                            <h4 style="font-size: 1rem; color: var(--text-dark); margin-bottom: 0.5rem;">About :</h4>
                            <p style="color: var(--text-gray); font-size: 0.9rem; line-height: 1.5;"><%= doctor.getAbout() %></p>
                        </div>
                        
                        <p style="color: var(--text-gray); margin-bottom: 1rem; font-size: 0.9rem;">Appointment fee: <strong style="color: var(--text-dark);">$ <%= doctor.getFees() %></strong></p>
                        
                        <div style="margin-bottom: 1.5rem;">
                            <p style="color: var(--text-dark); font-weight: 500; margin-bottom: 0.25rem; font-size: 0.9rem;">Address:</p>
                            <p style="color: var(--text-gray); font-size: 0.9rem;"><%= doctor.getAddressLine1() %><br><%= doctor.getAddressLine2() %></p>
                        </div>
                        
                        <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 1.5rem;">
                            <input type="checkbox" checked disabled>
                            <label style="color: var(--text-dark); font-size: 0.9rem;">Available</label>
                        </div>
                        
                        <button onclick="document.getElementById('view-mode').style.display='none'; document.getElementById('edit-mode').style.display='block';" style="padding: 0.5rem 2rem; border: 1px solid var(--border-color); border-radius: 999px; background: white; color: var(--text-dark); cursor: pointer; font-weight: 500; transition: background 0.2s;">Edit</button>
                    </div>

                    <div style="background: var(--white); padding: 1.5rem 2rem; border-radius: 0.5rem; border: 1px solid var(--border-color); margin-top: 1.5rem;">
                        <h4 style="font-size: 1rem; color: var(--text-dark); margin-bottom: 1rem;">Change Password</h4>
                        <form action="doctorDashboard" method="POST">
                            <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                            <input type="hidden" name="action" value="changePassword">
                            <div style="margin-bottom:0.75rem;">
                                <label style="display:block;font-size:0.85rem;color:var(--text-gray);margin-bottom:0.3rem;">Current Password</label>
                                <input type="password" name="currentPassword" required style="width:100%;padding:0.65rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                            <div style="margin-bottom:1rem;">
                                <label style="display:block;font-size:0.85rem;color:var(--text-gray);margin-bottom:0.3rem;">New Password (min 6 chars)</label>
                                <input type="password" name="newPassword" required minlength="6" style="width:100%;padding:0.65rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                            <button type="submit" style="padding:0.5rem 1.75rem;border:none;border-radius:999px;background:var(--primary-color);color:#fff;cursor:pointer;font-weight:500;">Update Password</button>
                        </form>
                    </div>

                    <!-- EDIT MODE -->
                    <div id="edit-mode" style="display: none; background: var(--white); padding: 2rem; border-radius: 0 0 0.5rem 0.5rem; border: 1px solid var(--border-color); border-top: none;">
                        <form action="doctorDashboard" method="POST">
                            <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                            <input type="hidden" name="action" value="updateProfile">
                            
                            <div style="margin-bottom: 1rem;">
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Name</label>
                                <input type="text" name="name" value="<%= doctor.getName() %>" required style="width: 100%; padding: 0.75rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>

                            <div style="margin-bottom: 1rem;">
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Appointment fee ($)</label>
                                <input type="number" name="fees" value="<%= doctor.getFees() %>" required style="width: 100%; padding: 0.75rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>

                            <div style="margin-bottom: 1rem;">
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Address Line 1</label>
                                <input type="text" name="addressLine1" value="<%= doctor.getAddressLine1() %>" required style="width: 100%; padding: 0.75rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>

                            <div style="margin-bottom: 1rem;">
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Address Line 2</label>
                                <input type="text" name="addressLine2" value="<%= doctor.getAddressLine2() %>" style="width: 100%; padding: 0.75rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>

                            <div style="margin-bottom: 1.5rem;">
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">About</label>
                                <textarea name="about" required rows="4" style="width: 100%; padding: 0.75rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit; resize: vertical;"><%= doctor.getAbout() %></textarea>
                            </div>
                            
                            <div style="display: flex; gap: 1rem;">
                                <button type="submit" style="padding: 0.5rem 2rem; border: none; border-radius: 999px; background: var(--primary-color); color: white; cursor: pointer; font-weight: 500;">Save</button>
                                <button type="button" onclick="document.getElementById('edit-mode').style.display='none'; document.getElementById('view-mode').style.display='block';" style="padding: 0.5rem 2rem; border: 1px solid var(--border-color); border-radius: 999px; background: white; color: var(--text-dark); cursor: pointer; font-weight: 500;">Cancel</button>
                            </div>
                        </form>
                    </div>
                </div>

            <% } %>
        </div>
    </div>
</body>
</html>
