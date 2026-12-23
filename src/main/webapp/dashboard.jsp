<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.prescripto.model.Appointment" %>
<%@ page import="com.prescripto.model.User" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%@ page import="com.prescripto.util.SpecializationCatalog" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null) {
        response.sendRedirect("login.jsp");
        return;
    }
    List<Appointment> appointments = (List<Appointment>) request.getAttribute("appointments");
    List<SpecializationCatalog.Entry> specializations = (List<SpecializationCatalog.Entry>) request.getAttribute("specializations");
    Map<String, Integer> specCounts = (Map<String, Integer>) request.getAttribute("specCounts");
    if (appointments == null || specializations == null) {
        response.sendRedirect("dashboard");
        return;
    }
    String csrfToken = SecurityUtil.getCsrfToken(request);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Patient Dashboard - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <link rel="stylesheet" href="css/home.css">
    <link rel="stylesheet" href="css/user.css?v=3">
    <style>
        .spec-grid {
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(185px, 1fr));
            gap: 1rem;
            margin-top: 1.25rem;
        }
        .spec-card {
            background: var(--white);
            border: 1px solid var(--border-color);
            border-radius: 0.9rem;
            padding: 1.15rem 1rem;
            text-decoration: none;
            color: inherit;
            display: flex;
            flex-direction: column;
            align-items: center;
            text-align: center;
            transition: transform 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
        }
        .spec-card:hover {
            transform: translateY(-3px);
            border-color: var(--primary-color);
            box-shadow: 0 8px 20px rgba(95, 111, 255, 0.12);
        }
        .spec-card.extra-spec { display: none; }
        .spec-grid.show-all .spec-card.extra-spec { display: flex; }
        .spec-icon {
            width: 48px;
            height: 48px;
            border-radius: 50%;
            background: #f0f4ff;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 1.45rem;
            margin-bottom: 0.65rem;
        }
        .spec-common { font-size: 0.95rem; font-weight: 600; color: var(--text-dark); line-height: 1.3; }
        .spec-medical { font-size: 0.78rem; color: var(--text-muted); margin-top: 0.2rem; }
        .spec-count {
            margin-top: 0.55rem;
            font-size: 0.72rem;
            font-weight: 600;
            padding: 0.15rem 0.6rem;
            border-radius: 999px;
            background: #f3f4ff;
            color: var(--primary-color);
        }
    </style>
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

    <div class="custom-container" style="max-width: 1140px; margin-bottom: 4rem;">
        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem; margin-bottom: 2rem;">
            <div>
                <h1 style="font-size: 1.5rem; font-weight: 600; color: var(--text-dark); margin: 0;">
                    Welcome, <%= SecurityUtil.escapeHtml(user.getName()) %>
                </h1>
                <p style="color: var(--text-light); font-size: 0.9rem; margin-top: 0.25rem;">
                    Choose a category or search by common or medical specialization.
                </p>
            </div>
            <form action="doctors" method="GET" style="display: flex; gap: 0.5rem; flex-wrap: wrap;">
                <input type="text" name="q" placeholder="Search e.g. Heart Specialist, Dermatology..." style="padding: 0.6rem 1rem; border: 1px solid var(--border-color); border-radius: 999px; min-width: 260px; outline: none;">
                <button type="submit" class="btn-primary">Search</button>
            </form>
        </div>

        <!-- Find Doctors by Specialization -->
        <section style="margin-bottom: 3rem;">
            <div style="display: flex; justify-content: space-between; align-items: flex-end; flex-wrap: wrap; gap: 0.75rem;">
                <div>
                    <h2 style="font-size: 1.35rem; font-weight: 600; color: var(--text-dark); margin: 0;">Find Doctors by Specialization</h2>
                    <p style="color: var(--text-light); font-size: 0.88rem; margin-top: 0.25rem;">Choose a category to find the right doctor.</p>
                </div>
                <div style="display: flex; gap: 0.5rem;">
                    <button type="button" id="toggleSpecsBtn" class="btn-outline" style="padding: 0.45rem 1.1rem; font-size: 0.85rem;">
                        View All <%= specializations.size() %> Specializations
                    </button>
                    <a href="doctors" class="btn-primary" style="text-decoration: none; padding: 0.45rem 1.1rem; font-size: 0.85rem;">All Doctors</a>
                </div>
            </div>

            <div class="spec-grid" id="specGrid">
                <%
                    int idx = 0;
                    for (SpecializationCatalog.Entry entry : specializations) {
                        int count = (specCounts != null && specCounts.get(entry.getMedicalName()) != null)
                                ? specCounts.get(entry.getMedicalName()) : 0;
                        String extraClass = idx >= 9 ? " extra-spec" : "";
                        String encodedMed = java.net.URLEncoder.encode(entry.getMedicalName(), "UTF-8");
                %>
                <a href="doctors?speciality=<%= encodedMed %>" class="spec-card<%= extraClass %>">
                    <div class="spec-icon"><%= entry.getIcon() %></div>
                    <div class="spec-common"><%= SecurityUtil.escapeHtml(entry.getCommonName()) %></div>
                    <div class="spec-medical"><%= SecurityUtil.escapeHtml(entry.getMedicalName()) %></div>
                    <span class="spec-count"><%= count %> <%= count == 1 ? "Doctor" : "Doctors" %></span>
                </a>
                <%
                        idx++;
                    }
                %>
            </div>
        </section>

        <% if ("success".equals(request.getParameter("booking"))) { %>
            <div class="alert alert-success">Appointment booked successfully!</div>
        <% } %>

        <h2 class="page-title-left">Recent Appointments</h2>

        <% if (!appointments.isEmpty()) { %>
            <% for (Appointment appt : appointments) {
                String status = appt.getStatus() != null ? appt.getStatus() : "Pending";
                boolean isCancelled = "Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status);
                boolean isCompleted = "Completed".equalsIgnoreCase(status);
                String medSpec = SpecializationCatalog.getMedicalName(appt.getDoctorSpeciality());
                String comSpec = SpecializationCatalog.getCommonName(appt.getDoctorSpeciality());
            %>
            <div class="appt-item">
                <div class="appt-doc-img">
                    <img src="<%= SecurityUtil.safeImageSrc(appt.getDoctorImage()) %>" alt="<%= SecurityUtil.escapeHtml(appt.getDoctorName()) %>">
                </div>
                <div class="appt-info">
                    <h4><%= SecurityUtil.escapeHtml(appt.getDoctorName()) %></h4>
                    <p><strong><%= SecurityUtil.escapeHtml(comSpec) %></strong> &bull; <span style="color: var(--text-muted);"><%= SecurityUtil.escapeHtml(medSpec) %></span></p>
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
                    <p style="margin-top: 0.35rem; font-size: 0.85rem;">Status: <strong><%= SecurityUtil.escapeHtml(status) %></strong></p>
                </div>
                <div class="appt-actions">
                    <% if (isCompleted) { %>
                        <button class="btn-appt" style="background: #dcfce7; color: #166534; border: 1px solid #bbf7d0; cursor: default;" disabled>Completed</button>
                    <% } else if (isCancelled) { %>
                        <button class="btn-appt" style="background: #fee2e2; color: #991b1b; border: 1px solid #fecaca; cursor: default;" disabled><%= SecurityUtil.escapeHtml(status) %></button>
                    <% } else { %>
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
            <p>You have no appointments yet. <a href="doctors" style="color: var(--primary-color);">Browse doctors</a> to get started.</p>
        <% } %>
    </div>

    <script src="js/profile-dropdown.js?v=2"></script>
    <script>
        (function () {
            const btn = document.getElementById('toggleSpecsBtn');
            const grid = document.getElementById('specGrid');
            if (!btn || !grid) return;
            const total = <%= specializations.size() %>;
            btn.addEventListener('click', function () {
                const expanded = grid.classList.toggle('show-all');
                btn.textContent = expanded ? 'Show Featured Specializations' : ('View All ' + total + ' Specializations');
            });
        })();
    </script>
</body>
</html>
