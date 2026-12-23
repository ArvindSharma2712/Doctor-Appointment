<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.prescripto.model.Doctor" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<%@ page import="com.prescripto.util.SpecializationCatalog" %>
<%
    List<Doctor> filteredDoctors = (List<Doctor>) request.getAttribute("doctors");
    List<SpecializationCatalog.Entry> specializations = (List<SpecializationCatalog.Entry>) request.getAttribute("specializations");
    Map<String, Integer> specCounts = (Map<String, Integer>) request.getAttribute("specCounts");
    if (filteredDoctors == null || specializations == null) {
        String sp = request.getParameter("speciality");
        String q = request.getParameter("q");
        String redirect = "doctors";
        if (sp != null && !sp.trim().isEmpty()) {
            redirect += "?speciality=" + java.net.URLEncoder.encode(sp.trim(), "UTF-8");
        } else if (q != null && !q.trim().isEmpty()) {
            redirect += "?q=" + java.net.URLEncoder.encode(q.trim(), "UTF-8");
        }
        response.sendRedirect(redirect);
        return;
    }
    String speciality = (String) request.getAttribute("selectedSpeciality");
    String searchQuery = (String) request.getAttribute("searchQuery");
    SpecializationCatalog.Entry selectedEntry = speciality != null ? SpecializationCatalog.findEntry(speciality) : null;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>All Doctors - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <link rel="stylesheet" href="css/home.css">
    <link rel="stylesheet" href="css/doctors.css?v=2">
    <link rel="stylesheet" href="css/user.css?v=3">
    <style>
        .doctors-sidebar { max-height: 75vh; overflow-y: auto; padding-right: 0.25rem; }
        .speciality-filter { display: flex; flex-direction: column; gap: 0.1rem; }
        .speciality-filter small { font-size: 0.72rem; opacity: 0.75; }
    </style>
</head>
<body>
    <nav class="navbar custom-container">
        <a href="index.jsp" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links-center">
            <a href="index.jsp">HOME</a>
            <a href="doctors" class="active">ALL DOCTORS</a>
            <a href="about.jsp">ABOUT</a>
            <a href="contact.jsp">CONTACT</a>
        </div>
        <div class="navbar-actions">
            <% if (session.getAttribute("user") != null) { %>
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
            <% } else { %>
                <a href="login.jsp" class="btn-primary" style="text-decoration: none;">Create account</a>
            <% } %>
        </div>
    </nav>

    <div class="custom-container">
        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem; margin-bottom: 1rem;">
            <div>
                <p class="browse-text" style="margin-bottom: 0;">
                    <% if (selectedEntry != null) { %>
                        <strong><%= SecurityUtil.escapeHtml(selectedEntry.getIcon() + " " + selectedEntry.getCommonName()) %></strong>
                        <span style="color: var(--text-muted); font-size: 0.9rem;">(<%= SecurityUtil.escapeHtml(selectedEntry.getMedicalName()) %>)</span>
                    <% } else { %>
                        Browse doctors by specialization or common name.
                    <% } %>
                </p>
            </div>
            <form action="doctors" method="GET" style="display: flex; gap: 0.5rem;">
                <input type="text" name="q" value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(searchQuery)) %>" placeholder="Search doctor, Skin Specialist, Cardiology..." style="padding: 0.6rem 1rem; border: 1px solid var(--border-color); border-radius: 999px; min-width: 260px; outline: none;">
                <button type="submit" class="btn-primary">Search</button>
                <% if (searchQuery != null || speciality != null) { %>
                    <a href="doctors" class="btn-outline" style="text-decoration: none; display: inline-flex; align-items: center;">Reset</a>
                <% } %>
            </form>
        </div>

        <div class="doctors-page-container">
            <div class="doctors-sidebar">
                <a href="doctors" class="speciality-filter <%= speciality == null ? "active" : "" %>">
                    <span>All Specializations</span>
                </a>
                <% for (SpecializationCatalog.Entry entry : specializations) {
                    boolean isActive = speciality != null && speciality.equalsIgnoreCase(entry.getMedicalName());
                    int cnt = (specCounts != null && specCounts.get(entry.getMedicalName()) != null)
                            ? specCounts.get(entry.getMedicalName()) : 0;
                    String encodedMed = java.net.URLEncoder.encode(entry.getMedicalName(), "UTF-8");
                %>
                <a href="doctors?speciality=<%= encodedMed %>" class="speciality-filter <%= isActive ? "active" : "" %>">
                    <span><%= entry.getIcon() %> <%= SecurityUtil.escapeHtml(entry.getCommonName()) %> (<%= cnt %>)</span>
                    <small><%= SecurityUtil.escapeHtml(entry.getMedicalName()) %></small>
                </a>
                <% } %>
            </div>

            <div class="doctors-main">
                <% if (filteredDoctors.isEmpty()) { %>
                    <div style="background: #f8fafc; border: 1px solid var(--border-color); border-radius: 0.75rem; padding: 2.5rem; text-align: center;">
                        <h3 style="color: var(--text-dark); margin-bottom: 0.5rem;">No doctors available in this category yet</h3>
                        <p style="color: var(--text-light); margin-bottom: 1.25rem;">Try another specialization or view all available doctors.</p>
                        <a href="doctors" class="btn-primary" style="text-decoration: none;">All Specializations</a>
                    </div>
                <% } else { %>
                <div class="doctors-grid">
                    <% for (Doctor d : filteredDoctors) {
                        String medSpec = SpecializationCatalog.getMedicalName(d.getSpeciality());
                        String comSpec = SpecializationCatalog.getCommonName(d.getSpeciality());
                    %>
                    <a href="bookAppointment?doctorId=<%= SecurityUtil.escapeHtml(d.getId()) %>" class="doctor-card">
                        <div class="img-wrapper">
                            <img src="<%= SecurityUtil.safeImageSrc(d.getImage()) %>" alt="<%= SecurityUtil.escapeHtml(d.getName()) %>">
                        </div>
                        <div class="doctor-info">
                            <div class="availability">Available</div>
                            <h3><%= SecurityUtil.escapeHtml(d.getName()) %></h3>
                            <p style="font-weight: 500; color: var(--text-dark);"><%= SecurityUtil.escapeHtml(comSpec) %></p>
                            <p style="font-size: 0.78rem; color: var(--text-muted);"><%= SecurityUtil.escapeHtml(medSpec) %> &bull; <%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(d.getExperience())) %></p>
                            <p style="font-size: 0.82rem; color: var(--primary-color); font-weight: 500; margin-top: 0.35rem;">Fee: $<%= d.getFees() %></p>
                        </div>
                    </a>
                    <% } %>
                </div>
                <% } %>
            </div>
        </div>
    </div>
    <script src="js/profile-dropdown.js?v=2"></script>
</body>
</html>
