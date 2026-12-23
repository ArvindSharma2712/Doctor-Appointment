<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.Doctor" %>
<%@ page import="com.prescripto.model.DoctorBlockedDate" %>
<%@ page import="com.prescripto.model.AppointmentReminder" %>
<%@ page import="com.prescripto.model.Prescription" %>
<%@ page import="com.prescripto.model.Consultation" %>
<%@ page import="com.prescripto.model.User" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.prescripto.model.Admin" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.util.Date" %>
<%@ page import="java.time.LocalDate" %>
<%@ page import="java.time.Period" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%@ page import="com.prescripto.util.SpecializationCatalog" %>
<%
    Admin admin = (Admin) session.getAttribute("admin");
    if (admin == null) {
        response.sendRedirect("admin-login.jsp");
        return;
    }
    String csrfToken = SecurityUtil.getCsrfToken(request);
    
    String view = request.getAttribute("view") != null ? (String) request.getAttribute("view") : "dashboard";
    int doctorCount = request.getAttribute("doctorCount") != null ? (Integer) request.getAttribute("doctorCount") : 0;
    int appointmentCount = request.getAttribute("appointmentCount") != null ? (Integer) request.getAttribute("appointmentCount") : 0;
    int patientCount = request.getAttribute("patientCount") != null ? (Integer) request.getAttribute("patientCount") : 0;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin Dashboard - Prescripto</title>
    <link rel="icon" type="image/svg+xml" href="images/logo.svg">
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <style>
        :root {
            --primary-color: #5f6FFF;
            --bg-color: #F8F9FD;
            --text-dark: #1f2937;
            --text-gray: #4b5563;
            --text-light: #9ca3af;
            --white: #ffffff;
            --border-color: #e5e7eb;
        }

        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
            font-family: 'Outfit', sans-serif;
        }

        body {
            background-color: var(--bg-color);
            color: var(--text-dark);
            display: flex;
            flex-direction: column;
            min-height: 100vh;
        }

        /* Navbar */
        .navbar {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 1rem 2rem;
            background-color: var(--white);
            border-bottom: 1px solid var(--border-color);
            position: sticky;
            top: 0;
            z-index: 10;
        }

        .nav-left {
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .logo-container {
            display: flex;
            flex-direction: column;
            justify-content: center;
        }

        .logo-container img {
            height: 32px;
        }
        
        .logo-text-small {
            font-size: 0.65rem;
            color: var(--text-gray);
            margin-top: -2px;
            letter-spacing: 0.5px;
        }

        .admin-badge {
            background-color: #ffffff;
            color: var(--text-gray);
            border: 1px solid var(--text-light);
            padding: 0.15rem 0.75rem;
            border-radius: 999px;
            font-size: 0.75rem;
            font-weight: 500;
        }

        .logout-btn {
            background-color: var(--primary-color);
            color: var(--white);
            padding: 0.6rem 2rem;
            border-radius: 999px;
            text-decoration: none;
            font-weight: 500;
            font-size: 0.9rem;
            transition: opacity 0.3s;
        }

        .logout-btn:hover {
            opacity: 0.9;
        }

        /* Layout */
        .layout {
            display: flex;
            flex: 1;
        }

        /* Sidebar */
        .sidebar {
            width: 250px;
            background-color: var(--white);
            border-right: 1px solid var(--border-color);
            padding-top: 1.5rem;
            min-height: calc(100vh - 70px);
        }

        .nav-item {
            display: flex;
            align-items: center;
            gap: 1rem;
            padding: 1rem 2rem;
            color: var(--text-gray);
            text-decoration: none;
            font-weight: 500;
            border-right: 4px solid transparent;
            transition: all 0.3s ease;
        }

        .nav-item img {
            width: 20px;
            height: 20px;
            opacity: 0.6;
        }

        .nav-item:hover {
            background-color: var(--bg-color);
        }

        .nav-item.active {
            background-color: #f3f4ff;
            color: var(--primary-color);
            border-right-color: var(--primary-color);
        }

        .nav-item.active svg {
            color: var(--primary-color);
        }

        /* Main Content */
        .main-content {
            flex: 1;
            padding: 2rem;
        }

        /* Stats Cards */
        .stats-grid {
            display: flex;
            gap: 1.5rem;
            margin-bottom: 2rem;
        }

        .stat-card {
            background-color: var(--white);
            padding: 1.5rem;
            border-radius: 0.75rem;
            border: 1px solid var(--border-color);
            display: flex;
            align-items: center;
            gap: 1rem;
            flex: 1;
            min-width: 200px;
        }

        .stat-icon {
            width: 50px;
            height: 50px;
            border-radius: 50%;
            background-color: #f0f4ff;
            display: flex;
            align-items: center;
            justify-content: center;
        }

        .stat-info h3 {
            font-size: 1.5rem;
            font-weight: 600;
            color: var(--text-dark);
            margin-bottom: 0.25rem;
        }

        .stat-info p {
            font-size: 0.9rem;
            color: var(--text-light);
            font-weight: 500;
        }

        /* Latest Bookings */
        .bookings-container {
            background-color: var(--white);
            border-radius: 0.75rem;
            border: 1px solid var(--border-color);
            overflow: hidden;
            max-width: 1000px;
        }

        .bookings-header {
            padding: 1.25rem 1.5rem;
            border-bottom: 1px solid var(--border-color);
            display: flex;
            align-items: center;
            gap: 0.75rem;
            font-weight: 600;
            color: var(--text-dark);
        }

        .booking-item {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 1rem 1.5rem;
            border-bottom: 1px solid var(--border-color);
            transition: background-color 0.2s;
        }

        .booking-item:last-child {
            border-bottom: none;
        }

        .booking-item:hover {
            background-color: var(--bg-color);
        }

        .booking-info-left {
            display: flex;
            align-items: center;
            gap: 1rem;
        }

        .doctor-img {
            width: 48px;
            height: 48px;
            border-radius: 50%;
            background-color: var(--bg-color);
            object-fit: cover;
        }
        
        .patient-img {
            width: 36px;
            height: 36px;
            border-radius: 50%;
            background-color: #e5e7eb;
            object-fit: cover;
        }

        .booking-details h4 {
            font-size: 1rem;
            font-weight: 500;
            color: var(--text-dark);
            margin-bottom: 0.25rem;
        }

        .booking-details p {
            font-size: 0.85rem;
            color: var(--text-gray);
        }

        .status-action {
            display: flex;
            align-items: center;
        }

        .btn-cancel {
            background-color: #fee2e2;
            color: #ef4444;
            border: none;
            width: 32px;
            height: 32px;
            border-radius: 50%;
            display: flex;
            align-items: center;
            justify-content: center;
            cursor: pointer;
            transition: background-color 0.2s;
        }

        .btn-cancel:hover {
            background-color: #fecaca;
        }

        .status-text {
            font-size: 0.85rem;
            font-weight: 500;
        }
        
        .status-cancelled { color: #ef4444; }
        .status-completed { color: #10b981; }
        .status-pending { color: #f59e0b; }

        /* Appointments Table View */
        .appts-table-container {
            background: var(--white);
            border-radius: 0.5rem;
            border: 1px solid var(--border-color);
            overflow-x: auto;
        }
        
        .appts-table {
            width: 100%;
            border-collapse: collapse;
            text-align: left;
        }
        
        .appts-table th {
            padding: 1rem 1.5rem;
            font-weight: 500;
            color: var(--text-gray);
            font-size: 0.9rem;
            border-bottom: 1px solid var(--border-color);
        }
        
        .appts-table td {
            padding: 1rem 1.5rem;
            font-size: 0.9rem;
            color: var(--text-gray);
            border-bottom: 1px solid var(--border-color);
        }
        
        .appts-table tr:hover {
            background: #f9fafb;
        }

        /* Doctors Grid View */
        .doctors-grid {
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
            gap: 1.5rem;
        }
        
        .doc-card {
            background: var(--white);
            border-radius: 0.75rem;
            border: 1px solid #c9d8ff;
            overflow: hidden;
            transition: transform 0.2s ease, box-shadow 0.2s ease;
        }
        
        .doc-card:hover {
            transform: translateY(-5px);
            box-shadow: 0 10px 15px -3px rgba(0,0,0,0.1);
        }
        
        .doc-img-wrapper {
            background: #eaefff;
            height: 200px;
            display: flex;
            align-items: flex-end;
            justify-content: center;
            overflow: hidden;
        }

    </style>
</head>
<body>
    <nav class="navbar">
        <div class="nav-left">
            <div class="logo-container">
                <img src="images/logo.svg" alt="Prescripto">
                <span class="logo-text-small">Dashboard Panel</span>
            </div>
            <span class="admin-badge">Admin</span>
        </div>
        <div style="display:flex;align-items:center;gap:1rem;">
            <jsp:include page="includes/notification-bell.jsp">
                <jsp:param name="role" value="ADMIN"/>
            </jsp:include>
            <a href="logout" class="logout-btn">Logout</a>
        </div>
    </nav>

    <div class="layout">
        <aside class="sidebar">
            <a href="adminDashboard?view=dashboard" class="nav-item <%= view.equals("dashboard") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7"></rect><rect x="14" y="3" width="7" height="7"></rect><rect x="14" y="14" width="7" height="7"></rect><rect x="3" y="14" width="7" height="7"></rect></svg>
                Dashboard
            </a>
            <a href="adminDashboard?view=appointments" class="nav-item <%= view.equals("appointments") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>
                Appointments
            </a>
            <a href="adminDashboard?view=add-doctor" class="nav-item <%= view.equals("add-doctor") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                Add Doctor
            </a>
            <a href="adminDashboard?view=doctors" class="nav-item <%= view.equals("doctors") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle><path d="M23 21v-2a4 4 0 0 0-3-3.87"></path><path d="M16 3.13a4 4 0 0 1 0 7.75"></path></svg>
                Doctors List
            </a>
            <a href="adminDashboard?view=availability" class="nav-item <%= view.equals("availability") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                Availability
            </a>
            <a href="adminDashboard?view=reminders" class="nav-item <%= view.equals("reminders") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path><polyline points="22,6 12,13 2,6"></polyline></svg>
                Emails &amp; Reminders
            </a>
            <a href="adminDashboard?view=prescriptions" class="nav-item <%= view.equals("prescriptions") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline></svg>
                Prescriptions
            </a>
            <a href="adminDashboard?view=consultations" class="nav-item <%= view.equals("consultations") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="23 7 16 12 23 17 23 7"></polygon><rect x="1" y="5" width="15" height="14" rx="2" ry="2"></rect></svg>
                Consultations
            </a>
            <a href="adminDashboard?view=patients" class="nav-item <%= view.equals("patients") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path><circle cx="12" cy="7" r="4"></circle></svg>
                Patients
            </a>
            <a href="adminDashboard?view=reports" class="nav-item <%= view.equals("reports") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="20" x2="18" y2="10"></line><line x1="12" y1="20" x2="12" y2="4"></line><line x1="6" y1="20" x2="6" y2="14"></line></svg>
                Reports
            </a>
            <a href="adminDashboard?view=settings" class="nav-item <%= view.equals("settings") ? "active" : "" %>">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"></circle><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"></path></svg>
                Settings
            </a>
        </aside>

        <main class="main-content">
            <% if (view.equals("dashboard")) { %>
                <div class="stats-grid">
                    <div class="stat-card">
                        <div class="stat-icon">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="var(--primary-color)" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle><path d="M23 21v-2a4 4 0 0 0-3-3.87"></path><path d="M16 3.13a4 4 0 0 1 0 7.75"></path></svg>
                        </div>
                        <div class="stat-info">
                            <h3><%= doctorCount %></h3>
                            <p>Doctors</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-icon">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="var(--primary-color)" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>
                        </div>
                        <div class="stat-info">
                            <h3><%= appointmentCount %></h3>
                            <p>Appointments</p>
                        </div>
                    </div>
                    <div class="stat-card">
                        <div class="stat-icon">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="var(--primary-color)" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path><circle cx="12" cy="7" r="4"></circle></svg>
                        </div>
                        <div class="stat-info">
                            <h3><%= patientCount %></h3>
                            <p>Patients</p>
                        </div>
                    </div>
                </div>

                <div class="bookings-container">
                    <div class="bookings-header">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"></line><line x1="8" y1="12" x2="21" y2="12"></line><line x1="8" y1="18" x2="21" y2="18"></line><line x1="3" y1="6" x2="3.01" y2="6"></line><line x1="3" y1="12" x2="3.01" y2="12"></line><line x1="3" y1="18" x2="3.01" y2="18"></line></svg>
                        Latest Bookings
                    </div>
                    
                    <% 
                        List<Appointment> appointments = (List<Appointment>) request.getAttribute("appointments");
                        if (appointments != null && !appointments.isEmpty()) {
                            // Only show up to 5 on dashboard
                            int limit = Math.min(appointments.size(), 5);
                            for(int i=0; i<limit; i++) {
                                Appointment appt = appointments.get(i);
                                String formattedDate = appt.getAppointmentDate();
                                try {
                                    SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd");
                                    Date date = inFormat.parse(appt.getAppointmentDate());
                                    SimpleDateFormat outFormat = new SimpleDateFormat("d MMM yyyy");
                                    formattedDate = outFormat.format(date);
                                } catch(Exception e) {}
                    %>
                    <div class="booking-item">
                        <div class="booking-info-left">
                            <img src="<%= SecurityUtil.safeImageSrc(appt.getDoctorImage()) %>" alt="<%= SecurityUtil.escapeHtml(appt.getDoctorName()) %>" class="doctor-img">
                            <div class="booking-details">
                                <h4><%= SecurityUtil.escapeHtml(appt.getDoctorName()) %></h4>
                                <p>Booking on <%= formattedDate %></p>
                            </div>
                        </div>
                        <div class="status-action">
                            <% if("Pending".equalsIgnoreCase(appt.getStatus())) { %>
                                <form action="adminDashboard" method="POST" style="margin: 0;">
                                    <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                    <input type="hidden" name="action" value="updateStatus">
                                    <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                    <button type="submit" name="status" value="Cancelled" class="btn-cancel" title="Cancel Appointment">
                                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>
                                    </button>
                                </form>
                            <% } else if("Cancelled".equalsIgnoreCase(appt.getStatus())) { %>
                                <form action="adminDashboard" method="POST" style="margin: 0; display: flex; align-items: center; gap: 0.5rem;" onsubmit="return confirm('Are you sure you want to delete this cancelled appointment?');">
                                    <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                    <input type="hidden" name="action" value="deleteAppointment">
                                    <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                    <span class="status-text status-cancelled">Cancelled</span>
                                    <button type="submit" style="background: none; border: none; cursor: pointer; padding: 0; display: flex;" title="Delete Appointment">
                                        <img src="images/delete_icon.png" onerror="this.src='images/cross_icon.png';" alt="Delete" style="width: 24px; height: 24px;">
                                    </button>
                                </form>
                            <% } else { %>
                                <span class="status-text status-<%= appt.getStatus().toLowerCase() %>"><%= appt.getStatus() %></span>
                            <% } %>
                        </div>
                    </div>
                    <%      }
                        } else { %>
                    <div style="padding: 2rem; text-align: center; color: var(--text-gray);">
                        No bookings found.
                    </div>
                    <% } %>
                </div>

            <% } else if (view.equals("appointments")) { %>
                
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">All Appointments</h2>
                <div class="appts-table-container">
                    <table class="appts-table">
                        <thead>
                            <tr>
                                <th>#</th>
                                <th>Patient</th>
                                <th>Age</th>
                                <th>Date & Time</th>
                                <th>Doctor</th>
                                <th>Fees</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% 
                                List<Appointment> appointments = (List<Appointment>) request.getAttribute("appointments");
                                if (appointments != null && !appointments.isEmpty()) {
                                    int count = 1;
                                    for(Appointment appt : appointments) {
                                        String formattedDate = appt.getAppointmentDate();
                                        try {
                                            SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd");
                                            Date date = inFormat.parse(appt.getAppointmentDate());
                                            SimpleDateFormat outFormat = new SimpleDateFormat("d MMM yyyy");
                                            formattedDate = outFormat.format(date);
                                        } catch(Exception e) {}
                            %>
                            <tr>
                                <td><%= count++ %></td>
                                <td>
                                    <div style="display: flex; align-items: center; gap: 0.75rem;">
                                        <img src="images/patient_icon.svg" onerror="this.src='images/default_avatar.svg'; this.onerror='';" class="patient-img" style="display: none;">
                                        <span style="font-weight: 500;"><%= SecurityUtil.escapeHtml(appt.getUserName()) %></span>
                                    </div>
                                </td>
                                <td><%
                                    String ageStr = "-";
                                    if (appt.getUserDob() != null && !appt.getUserDob().trim().isEmpty()) {
                                        try {
                                            ageStr = String.valueOf(Period.between(LocalDate.parse(appt.getUserDob()), LocalDate.now()).getYears());
                                        } catch (Exception ignored) {}
                                    }
                                    out.print(ageStr);
                                %></td>
                                <td><%= SecurityUtil.escapeHtml(formattedDate) %>, <%= SecurityUtil.escapeHtml(appt.getAppointmentTime()) %></td>
                                <td>
                                    <div style="display: flex; align-items: center; gap: 0.75rem;">
                                        <img src="<%= SecurityUtil.safeImageSrc(appt.getDoctorImage()) %>" class="doctor-img" style="width: 36px; height: 36px;">
                                        <%= SecurityUtil.escapeHtml(appt.getDoctorName()) %>
                                    </div>
                                </td>
                                <td>$<%= appt.getDoctorFees() %></td>
                                <td>
                                    <% if("Pending".equalsIgnoreCase(appt.getStatus())) { %>
                                        <form action="adminDashboard" method="POST" style="margin: 0;">
                                            <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                            <input type="hidden" name="action" value="updateStatus">
                                            <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                            <button type="submit" name="status" value="Cancelled" class="btn-cancel" title="Cancel Appointment">
                                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>
                                            </button>
                                        </form>
                                    <% } else if("Cancelled".equalsIgnoreCase(appt.getStatus())) { %>
                                        <form action="adminDashboard" method="POST" style="margin: 0; display: flex; align-items: center; gap: 0.5rem;" onsubmit="return confirm('Are you sure you want to delete this cancelled appointment?');">
                                            <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                            <input type="hidden" name="action" value="deleteAppointment">
                                            <input type="hidden" name="appointmentId" value="<%= appt.getId() %>">
                                            <span class="status-text status-cancelled">Cancelled</span>
                                            <button type="submit" style="background: none; border: none; cursor: pointer; padding: 0; display: flex;" title="Delete Appointment">
                                                <img src="images/delete_icon.png" onerror="this.src='images/cross_icon.png';" alt="Delete" style="width: 24px; height: 24px;">
                                            </button>
                                        </form>
                                    <% } else { %>
                                        <span class="status-text status-<%= appt.getStatus().toLowerCase() %>"><%= appt.getStatus() %></span>
                                    <% } %>
                                </td>
                            </tr>
                            <%      }
                                } else { %>
                            <tr>
                                <td colspan="7" style="text-align: center; padding: 2rem;">No appointments found.</td>
                            </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("add-doctor")) { %>

                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Add Doctor</h2>
                <div style="background: var(--white); padding: 2rem; border-radius: 0.75rem; border: 1px solid var(--border-color); max-width: 900px;">
                    <form action="adminDashboard" method="POST" enctype="multipart/form-data">
                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                        <input type="hidden" name="action" value="addDoctor">
                        
                        <div style="display: flex; align-items: center; gap: 1rem; margin-bottom: 2rem;">
                            <label for="doc-img" style="display: flex; align-items: center; justify-content: center; width: 80px; height: 80px; border-radius: 50%; background: #f3f4f6; cursor: pointer; border: 1px dashed var(--border-color); overflow: hidden;">
                                <img id="doc-img-preview" style="width: 100%; height: 100%; object-fit: cover; display: none;">
                                <svg id="doc-img-icon" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="var(--text-light)" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path><polyline points="17 8 12 3 7 8"></polyline><line x1="12" y1="3" x2="12" y2="15"></line></svg>
                            </label>
                            <input type="file" id="doc-img" name="image" style="display: none;" accept="image/*" onchange="previewImage(event)">
                            <span style="color: var(--text-gray); font-size: 0.9rem;">Upload doctor<br>picture</span>
                        </div>
                        <script>
                            function previewImage(event) {
                                var reader = new FileReader();
                                reader.onload = function(){
                                    var output = document.getElementById('doc-img-preview');
                                    var icon = document.getElementById('doc-img-icon');
                                    output.src = reader.result;
                                    output.style.display = 'block';
                                    icon.style.display = 'none';
                                };
                                if(event.target.files[0]) {
                                    reader.readAsDataURL(event.target.files[0]);
                                }
                            }
                        </script>
                        
                        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; margin-bottom: 1.5rem;">
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Doctor name</label>
                                <input type="text" name="name" placeholder="Name" required style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Speciality</label>
                                <select name="speciality" style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit; background: white;">
                                    <% for (SpecializationCatalog.Entry se : SpecializationCatalog.getAll()) { %>
                                        <option value="<%= SecurityUtil.escapeHtml(se.getMedicalName()) %>"><%= SecurityUtil.escapeHtml(se.getMedicalName()) %> (<%= SecurityUtil.escapeHtml(se.getCommonName()) %>)</option>
                                    <% } %>
                                </select>
                            </div>
                        </div>
                        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; margin-bottom: 1.5rem;">
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Doctor Email (optional - auto-generated)</label>
                                <input type="email" name="email" placeholder="Leave blank for firstname@gmail.com" style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Doctor Password (optional - demo default)</label>
                                <input type="password" name="password" placeholder="Leave blank for firstname123" style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>
                        </div>
                        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; margin-bottom: 1.5rem;">
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Degree</label>
                                <input type="text" name="degree" placeholder="Degree" required style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Experience</label>
                                <select name="experience" style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit; background: white;">
                                    <option value="1 Year">1 Year</option>
                                    <option value="2 Years">2 Years</option>
                                    <option value="3 Years">3 Years</option>
                                    <option value="4 Years">4 Years</option>
                                    <option value="5 Years">5 Years</option>
                                    <option value="6 Years">6 Years</option>
                                    <option value="7 Years">7 Years</option>
                                    <option value="8 Years">8 Years</option>
                                    <option value="9 Years">9 Years</option>
                                    <option value="10 Years">10 Years</option>
                                </select>
                            </div>
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Fees</label>
                                <input type="number" name="fees" placeholder="Doctor fees" required style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>
                            <div>
                                <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">Address</label>
                                <input type="text" name="address1" placeholder="Address 1" required style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit; margin-bottom: 0.75rem;">
                                <input type="text" name="address2" placeholder="Address 2" style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit;">
                            </div>
                        </div>
                        
                        <div style="margin-bottom: 2rem;">
                            <label style="display: block; font-size: 0.9rem; color: var(--text-gray); margin-bottom: 0.5rem;">About Doctor</label>
                            <textarea name="about" placeholder="write about doctor" required style="width: 100%; padding: 0.75rem 1rem; border: 1px solid var(--border-color); border-radius: 0.5rem; outline: none; font-family: inherit; height: 120px; resize: none;"></textarea>
                        </div>
                        
                        <button type="submit" style="background: var(--primary-color); color: white; border: none; padding: 0.75rem 2.5rem; border-radius: 999px; font-weight: 500; font-size: 1rem; cursor: pointer; transition: opacity 0.2s;" onmouseover="this.style.opacity='0.9'" onmouseout="this.style.opacity='1'">
                            Add doctor
                        </button>
                    </form>
                </div>

            <% } else if (view.equals("availability")) {
                List<DoctorBlockedDate> upcomingBlocks = (List<DoctorBlockedDate>) request.getAttribute("upcomingBlocks");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Doctor Availability &amp; Upcoming Holidays</h2>
                <div class="appts-table-container">
                    <table class="appts-table">
                        <thead>
                            <tr>
                                <th>Doctor</th>
                                <th>Date</th>
                                <th>Type / Window</th>
                                <th>Reason</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (upcomingBlocks != null && !upcomingBlocks.isEmpty()) {
                                for (DoctorBlockedDate b : upcomingBlocks) { %>
                                <tr>
                                    <td><strong><%= SecurityUtil.escapeHtml(b.getDoctorName()) %></strong></td>
                                    <td><%= SecurityUtil.escapeHtml(b.getBlockedDate()) %></td>
                                    <td><%= b.isFullDay() ? "Full Day Holiday" : SecurityUtil.escapeHtml(b.getStartTime() + " - " + b.getEndTime()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(b.getReason())) %></td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="4" style="text-align:center;padding:2rem;">No upcoming holidays or blocked slots.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("reminders")) {
                List<AppointmentReminder> reminders = (List<AppointmentReminder>) request.getAttribute("reminders");
                Map<String, Integer> stats = (Map<String, Integer>) request.getAttribute("reminderStats");
                int sPending = stats != null && stats.get("PENDING") != null ? stats.get("PENDING") : 0;
                int sSent = stats != null && stats.get("SENT") != null ? stats.get("SENT") : 0;
                int sFailed = stats != null && stats.get("FAILED") != null ? stats.get("FAILED") : 0;
                int sCancelled = stats != null && stats.get("CANCELLED") != null ? stats.get("CANCELLED") : 0;
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Email &amp; Reminder Delivery Monitoring</h2>
                <div class="stats-grid">
                    <div class="stat-card"><div class="stat-info"><h3><%= sPending %></h3><p>Pending</p></div></div>
                    <div class="stat-card"><div class="stat-info"><h3 style="color:#10b981;"><%= sSent %></h3><p>Sent</p></div></div>
                    <div class="stat-card"><div class="stat-info"><h3 style="color:#ef4444;"><%= sFailed %></h3><p>Failed</p></div></div>
                    <div class="stat-card"><div class="stat-info"><h3 style="color:#6b7280;"><%= sCancelled %></h3><p>Cancelled</p></div></div>
                </div>
                <div class="appts-table-container">
                    <table class="appts-table">
                        <thead>
                            <tr>
                                <th>Appt #</th>
                                <th>Role</th>
                                <th>Recipient</th>
                                <th>Type</th>
                                <th>Scheduled</th>
                                <th>Status</th>
                                <th>Retries</th>
                                <th>Last Error</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (reminders != null && !reminders.isEmpty()) {
                                for (AppointmentReminder r : reminders) { %>
                                <tr>
                                    <td>#<%= r.getAppointmentId() %></td>
                                    <td><%= SecurityUtil.escapeHtml(r.getRecipientRole()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(r.getRecipientEmail()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(r.getReminderType()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(r.getScheduledFor()) %></td>
                                    <td><strong><%= SecurityUtil.escapeHtml(r.getStatus()) %></strong></td>
                                    <td><%= r.getRetryCount() %></td>
                                    <td style="max-width:220px;font-size:0.8rem;color:#ef4444;"><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(r.getLastError())) %></td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="8" style="text-align:center;padding:2rem;">No email reminders recorded yet.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("prescriptions")) {
                List<Prescription> prescriptions = (List<Prescription>) request.getAttribute("prescriptions");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Issued Prescription Records (Read-Only)</h2>
                <div class="appts-table-container">
                    <table class="appts-table">
                        <thead>
                            <tr>
                                <th>Prescription ID</th>
                                <th>Appt #</th>
                                <th>Issuing Doctor</th>
                                <th>Patient</th>
                                <th>Status</th>
                                <th>Issued</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (prescriptions != null && !prescriptions.isEmpty()) {
                                for (Prescription rx : prescriptions) { %>
                                <tr>
                                    <td><strong><%= SecurityUtil.escapeHtml(rx.getPrescriptionCode()) %></strong></td>
                                    <td>#<%= rx.getAppointmentId() %></td>
                                    <td><%= SecurityUtil.escapeHtml(rx.getDoctorName()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(rx.getPatientName()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(rx.getStatus()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(rx.getIssuedAt()) %></td>
                                    <td><a href="prescription?action=view&id=<%= rx.getId() %>" style="color:var(--primary-color);font-weight:500;text-decoration:none;">View</a></td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="7" style="text-align:center;padding:2rem;">No prescriptions issued yet.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("consultations")) {
                List<Consultation> consultations = (List<Consultation>) request.getAttribute("consultations");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Online Consultation Status Monitoring</h2>
                <p style="font-size:0.85rem;color:var(--text-gray);margin-bottom:1rem;">Private Jitsi meeting URLs are hidden from admin views and accessible only to authorized participants.</p>
                <div class="appts-table-container">
                    <table class="appts-table">
                        <thead>
                            <tr>
                                <th>Appt #</th>
                                <th>Doctor</th>
                                <th>Patient</th>
                                <th>Scheduled</th>
                                <th>Status</th>
                                <th>Started</th>
                                <th>Ended</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (consultations != null && !consultations.isEmpty()) {
                                for (Consultation c : consultations) { %>
                                <tr>
                                    <td>#<%= c.getAppointmentId() %></td>
                                    <td><%= SecurityUtil.escapeHtml(c.getDoctorName()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(c.getPatientName()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(c.getAppointmentDate()) %>, <%= SecurityUtil.escapeHtml(c.getAppointmentTime()) %></td>
                                    <td><strong><%= SecurityUtil.escapeHtml(c.getStatus()) %></strong></td>
                                    <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(c.getStartedAt())) %></td>
                                    <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(c.getEndedAt())) %></td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="7" style="text-align:center;padding:2rem;">No online consultations recorded yet.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("patients")) {
                List<User> patients = (List<User>) request.getAttribute("patients");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Registered Patients</h2>
                <div class="appts-table-container">
                    <table class="appts-table">
                        <thead>
                            <tr><th>#</th><th>Name</th><th>Email</th><th>Phone</th><th>Gender</th><th>DOB</th></tr>
                        </thead>
                        <tbody>
                            <% if (patients != null && !patients.isEmpty()) {
                                int idx = 1;
                                for (User p : patients) { %>
                                <tr>
                                    <td><%= idx++ %></td>
                                    <td><strong><%= SecurityUtil.escapeHtml(p.getName()) %></strong></td>
                                    <td><%= SecurityUtil.escapeHtml(p.getEmail()) %></td>
                                    <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(p.getPhone())) %></td>
                                    <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(p.getGender())) %></td>
                                    <td><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(p.getDob())) %></td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="6" style="text-align:center;padding:2rem;">No registered patients yet.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("reports")) {
                Map<String, Map<String, Integer>> periodReports = (Map<String, Map<String, Integer>>) request.getAttribute("periodReports");
                Map<String, Integer> specCounts = (Map<String, Integer>) request.getAttribute("specialityCounts");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Analytics &amp; Reports (Daily / Weekly / Monthly)</h2>
                <div class="appts-table-container" style="margin-bottom:2rem;">
                    <table class="appts-table">
                        <thead>
                            <tr><th>Period</th><th>Total</th><th>Completed</th><th>Pending</th><th>Cancelled</th><th>Online</th><th>Offline</th><th>Revenue</th></tr>
                        </thead>
                        <tbody>
                            <% if (periodReports != null) {
                                for (Map.Entry<String, Map<String, Integer>> entry : periodReports.entrySet()) {
                                    Map<String, Integer> s = entry.getValue(); %>
                                <tr>
                                    <td><strong><%= SecurityUtil.escapeHtml(entry.getKey()) %></strong></td>
                                    <td><%= s.get("total") %></td>
                                    <td style="color:#10b981;font-weight:600;"><%= s.get("completed") %></td>
                                    <td style="color:#f59e0b;"><%= s.get("pending") %></td>
                                    <td style="color:#ef4444;"><%= s.get("cancelled") %></td>
                                    <td><%= s.get("online") %></td>
                                    <td><%= s.get("offline") %></td>
                                    <td><strong>$<%= s.get("revenue") %></strong></td>
                                </tr>
                            <% } } %>
                        </tbody>
                    </table>
                </div>

                <h3 style="font-size:1.1rem;font-weight:500;margin-bottom:1rem;color:var(--text-dark);">Appointments by Speciality</h3>
                <div class="appts-table-container" style="max-width:600px;">
                    <table class="appts-table">
                        <thead><tr><th>Speciality</th><th>Bookings</th></tr></thead>
                        <tbody>
                            <% if (specCounts != null && !specCounts.isEmpty()) {
                                for (Map.Entry<String, Integer> e : specCounts.entrySet()) { %>
                                <tr>
                                    <td><%= SecurityUtil.escapeHtml(e.getKey()) %></td>
                                    <td><strong><%= e.getValue() %></strong></td>
                                </tr>
                            <% } } else { %>
                                <tr><td colspan="2" style="text-align:center;padding:1.5rem;">No bookings yet.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

            <% } else if (view.equals("settings")) {
                Map<String, String> cs = (Map<String, String>) request.getAttribute("clinicSettings");
            %>
                <h2 style="font-size: 1.25rem; font-weight: 500; margin-bottom: 1.5rem; color: var(--text-dark);">Clinic Settings</h2>
                <% if ("true".equals(request.getParameter("saved"))) { %>
                    <div style="background:#dcfce7;color:#166534;padding:0.75rem 1rem;border-radius:0.5rem;margin-bottom:1rem;">Clinic settings saved successfully.</div>
                <% } %>
                <div style="background:var(--white);padding:2rem;border-radius:0.75rem;border:1px solid var(--border-color);max-width:680px;">
                    <form action="adminDashboard" method="POST">
                        <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                        <input type="hidden" name="action" value="saveSettings">
                        <% String[][] fields = {
                            {"clinic_name", "Clinic Name"},
                            {"clinic_address", "Clinic Address"},
                            {"clinic_phone", "Clinic Phone"},
                            {"clinic_email", "Clinic Email"},
                            {"timezone", "Timezone"},
                            {"jitsi_domain", "Jitsi Meet Domain"}
                        };
                        for (String[] f : fields) {
                            String val = (cs != null && cs.get(f[0]) != null) ? cs.get(f[0]) : ""; %>
                            <div style="margin-bottom:1rem;">
                                <label style="display:block;font-size:0.9rem;color:var(--text-gray);margin-bottom:0.4rem;"><%= f[1] %></label>
                                <input type="text" name="<%= f[0] %>" value="<%= SecurityUtil.escapeHtml(val) %>" style="width:100%;padding:0.7rem 1rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                        <% } %>

                        <hr style="border:none;border-top:1px solid var(--border-color);margin:1.5rem 0;">
                        <h3 style="font-size:1rem;color:var(--text-dark);margin-bottom:0.35rem;">Email Sender Account (SMTP)</h3>
                        <p style="font-size:0.82rem;color:var(--text-gray);margin-bottom:1rem;">
                            Patient &amp; doctor <strong>recipient</strong> emails are always fetched dynamically from <code>users.email</code> and <code>doctors.email</code>. Configure this single sender account once so Prescripto can deliver emails without PowerShell env vars.
                        </p>
                        <div style="display:grid;grid-template-columns:1fr 1fr;gap:1rem;">
                            <div>
                                <label style="display:block;font-size:0.85rem;color:var(--text-gray);margin-bottom:0.35rem;">SMTP Host</label>
                                <input type="text" name="smtp_host" placeholder="smtp.gmail.com" value="<%= SecurityUtil.escapeHtml(cs != null && cs.get("smtp_host") != null ? cs.get("smtp_host") : "") %>" style="width:100%;padding:0.65rem 0.9rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                            <div>
                                <label style="display:block;font-size:0.85rem;color:var(--text-gray);margin-bottom:0.35rem;">SMTP Port</label>
                                <input type="text" name="smtp_port" placeholder="587" value="<%= SecurityUtil.escapeHtml(cs != null && cs.get("smtp_port") != null ? cs.get("smtp_port") : "587") %>" style="width:100%;padding:0.65rem 0.9rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                            <div>
                                <label style="display:block;font-size:0.85rem;color:var(--text-gray);margin-bottom:0.35rem;">Sender Email (SMTP User)</label>
                                <input type="email" name="smtp_user" placeholder="clinic@gmail.com" value="<%= SecurityUtil.escapeHtml(cs != null && cs.get("smtp_user") != null ? cs.get("smtp_user") : "") %>" style="width:100%;padding:0.65rem 0.9rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                            <div>
                                <label style="display:block;font-size:0.85rem;color:var(--text-gray);margin-bottom:0.35rem;">App Password (leave blank to keep saved)</label>
                                <input type="password" name="smtp_pass" placeholder="<%= (cs != null && cs.get("smtp_pass") != null && !cs.get("smtp_pass").isEmpty()) ? "•••••••• (saved)" : "Enter Gmail App Password" %>" autocomplete="new-password" style="width:100%;padding:0.65rem 0.9rem;border:1px solid var(--border-color);border-radius:0.5rem;">
                            </div>
                        </div>
                        <div style="margin-top:1.5rem;">
                        <button type="submit" style="background:var(--primary-color);color:#fff;border:none;padding:0.75rem 2rem;border-radius:999px;font-weight:500;cursor:pointer;">Save Settings</button>
                        </div>
                    </form>
                </div>

            <% } else if (view.equals("doctors")) {
                String filterSpec = (String) request.getAttribute("filterSpeciality");
            %>
                <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:1rem;margin-bottom:1.5rem;">
                    <h2 style="font-size: 1.25rem; font-weight: 500; color: var(--text-dark); margin: 0;">All Doctors</h2>
                    <form action="adminDashboard" method="GET" style="display:flex;gap:0.5rem;align-items:center;">
                        <input type="hidden" name="view" value="doctors">
                        <select name="speciality" onchange="this.form.submit()" style="padding:0.5rem 0.9rem;border:1px solid var(--border-color);border-radius:0.5rem;background:#fff;">
                            <option value="">All Specializations (44)</option>
                            <% for (SpecializationCatalog.Entry se : SpecializationCatalog.getAll()) {
                                boolean sel = filterSpec != null && filterSpec.equalsIgnoreCase(se.getMedicalName()); %>
                                <option value="<%= SecurityUtil.escapeHtml(se.getMedicalName()) %>" <%= sel ? "selected" : "" %>>
                                    <%= SecurityUtil.escapeHtml(se.getMedicalName()) %> — <%= SecurityUtil.escapeHtml(se.getCommonName()) %>
                                </option>
                            <% } %>
                        </select>
                    </form>
                </div>
                <% if (request.getParameter("createdEmail") != null) { %>
                    <div style="background:#dcfce7;color:#166534;padding:0.9rem 1.25rem;border-radius:0.5rem;margin-bottom:1.25rem;border:1px solid #bbf7d0;">
                        <strong>Doctor registered!</strong> Login Email: <strong><%= SecurityUtil.escapeHtml(request.getParameter("createdEmail")) %></strong>
                        <% if (request.getParameter("autoPwd") != null) { %>
                            &nbsp;|&nbsp; Demo Password: <strong><%= SecurityUtil.escapeHtml(request.getParameter("autoPwd")) %></strong>
                            <span style="font-size:0.8rem;">(stored as BCrypt hash; doctor should change on first login in production)</span>
                        <% } %>
                    </div>
                <% } %>
                <% if (request.getParameter("resetEmail") != null) { %>
                    <div style="background:#e0e7ff;color:#3730a3;padding:0.9rem 1.25rem;border-radius:0.5rem;margin-bottom:1.25rem;border:1px solid #c7d2fe;">
                        <strong>Password reset!</strong> Email: <strong><%= SecurityUtil.escapeHtml(request.getParameter("resetEmail")) %></strong>
                        &nbsp;|&nbsp; New Demo Password: <strong><%= SecurityUtil.escapeHtml(request.getParameter("resetPwd")) %></strong>
                    </div>
                <% } %>
                <div class="doctors-grid">
                    <%
                        List<Doctor> doctors = (List<Doctor>) request.getAttribute("doctors");
                        if (doctors != null && !doctors.isEmpty()) {
                            for(Doctor doc : doctors) {
                    %>
                    <div class="doc-card">
                        <div class="doc-img-wrapper">
                            <img src="<%= doc.getImage() != null && doc.getImage().startsWith("data:image") ? doc.getImage() : "images/" + doc.getImage() %>" style="width: 100%; height: 100%; object-fit: cover; object-position: top;">
                        </div>
                        <div style="padding: 1.25rem;">
                            <h4 style="font-size: 1.1rem; color: var(--text-dark); margin-bottom: 0.25rem;"><%= SecurityUtil.escapeHtml(doc.getName()) %></h4>
                            <p style="color: var(--text-dark); font-size: 0.88rem; font-weight: 500; margin-bottom: 0.1rem;"><%= SecurityUtil.escapeHtml(SpecializationCatalog.getMedicalName(doc.getSpeciality())) %></p>
                            <p style="color: var(--text-gray); font-size: 0.8rem; margin-bottom: 0.25rem;"><%= SecurityUtil.escapeHtml(SpecializationCatalog.getCommonName(doc.getSpeciality())) %></p>
                            <p style="color: var(--primary-color); font-size: 0.78rem; margin-bottom: 0.85rem; word-break: break-all;"><%= SecurityUtil.escapeHtml(doc.getEmail()) %></p>
                            <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.5rem;">
                                <form action="adminDashboard" method="POST" style="margin: 0; display: flex; align-items: center; gap: 0.5rem; font-size: 0.85rem; color: var(--text-dark); font-weight: 500;">
                                    <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                    <input type="hidden" name="action" value="toggleDoctorActive">
                                    <input type="hidden" name="doctorId" value="<%= SecurityUtil.escapeHtml(doc.getId()) %>">
                                    <input type="hidden" name="active" value="<%= !doc.isActive() %>">
                                    <input type="checkbox" <%= doc.isActive() ? "checked" : "" %> onchange="this.form.submit()" style="accent-color: var(--primary-color); width: 16px; height: 16px; cursor: pointer;"> <%= doc.isActive() ? "Active" : "Inactive" %>
                                </form>
                                <form action="adminDashboard" method="POST" style="margin: 0;" onsubmit="return confirm('Are you sure you want to remove/deactivate this doctor?');">
                                    <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                    <input type="hidden" name="action" value="deleteDoctor">
                                    <input type="hidden" name="doctorId" value="<%= SecurityUtil.escapeHtml(doc.getId()) %>">
                                    <button type="submit" style="background: none; border: none; color: #ef4444; font-size: 0.85rem; font-weight: 500; cursor: pointer;">Remove</button>
                                </form>
                            </div>
                            <form action="adminDashboard" method="POST" style="margin: 0;" onsubmit="return confirm('Reset this doctor password to their demo default?');">
                                <input type="hidden" name="csrfToken" value="<%= SecurityUtil.escapeHtml(csrfToken) %>">
                                <input type="hidden" name="action" value="resetDoctorPassword">
                                <input type="hidden" name="doctorId" value="<%= SecurityUtil.escapeHtml(doc.getId()) %>">
                                <button type="submit" style="width: 100%; background: #f3f4ff; border: 1px solid #e2e5ff; color: var(--primary-color); padding: 0.35rem 0.75rem; border-radius: 0.5rem; font-size: 0.78rem; font-weight: 500; cursor: pointer;">Reset Password</button>
                            </form>
                        </div>
                    </div>
                    <%
                            }
                        } else {
                    %>
                        <p>No doctors found.</p>
                    <% } %>
                </div>

            <% } %>
        </main>
    </div>
</body>
</html>
