<%-- Force Recompile --%>
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List" %>
<%@ page import="com.prescripto.model.Doctor" %>
<%@ page import="com.prescripto.dao.DoctorDAO" %>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Prescripto - Doctor Appointment Booking</title>
    <link rel="icon" type="image/svg+xml" href="images/logo.svg">
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <link rel="stylesheet" href="css/home.css?v=2">
    <link rel="stylesheet" href="css/user.css?v=3">
</head>
<body>
    <nav class="navbar custom-container">
        <a href="index.jsp" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links-center">
            <a href="index.jsp" class="active">HOME</a>
            <a href="doctors.jsp">ALL DOCTORS</a>
            <a href="about.jsp">ABOUT</a>
            <a href="contact.jsp">CONTACT</a>
            <a href="#" onclick="alert('help me'); return false;">HELP</a>
            
        </div>
        <div class="navbar-actions">
            <% if(session.getAttribute("user") != null) { %>
                <div class="profile-dropdown-container" style="cursor: pointer; display: flex; align-items: center; gap: 0.5rem;">
                    <img src="images/profile_pic.png" alt="Profile" style="width: 40px; height: 40px; border-radius: 50%;">
                    <img src="images/dropdown_icon.svg" alt="Dropdown">
                    <div class="profile-dropdown-menu">
                        <a href="my-profile.jsp" class="profile-dropdown-item">My Profile</a>
                        <a href="my-appointments.jsp" class="profile-dropdown-item">My Appointments</a>
                        <a href="logout" class="profile-dropdown-item">Logout</a>
                    </div>
                </div>
            <% } else { %>
                <a href="login.jsp" class="btn-primary" style="text-decoration: none;">Create account</a>
            <% } %>
        </div>
    </nav>

    <div class="custom-container">
        <!-- Hero Section -->
        <div class="hero-section">
            <div class="hero-content">
                <h1>Book Appointment<br>With Trusted Doctors</h1>
                <div class="hero-profiles">
                    <img src="images/group_profiles.png" alt="Profiles">
                    <p>Simply browse through our extensive list of trusted doctors,<br>schedule your appointment hassle-free.</p>
                </div>
                <a href="#speciality" class="btn-white">
                    Book appointment <img src="images/arrow_icon.svg" alt="arrow">
                </a>
            </div>
            <div class="hero-image">
                <img src="images/header_img.png" alt="Header Image">
            </div>
        </div>

        <!-- Speciality Section -->
        <div id="speciality" class="speciality-section">
            <h2>Find by Speciality</h2>
            <p>Simply browse through our extensive list of trusted doctors, schedule your appointment hassle-free.</p>
            <div class="speciality-list">
                <a href="doctors.jsp?speciality=General physician" class="speciality-item">
                    <img src="images/General_physician.svg" alt="General physician">
                    <p>General physician</p>
                </a>
                <a href="doctors.jsp?speciality=Gynecologist" class="speciality-item">
                    <img src="images/Gynecologist.svg" alt="Gynecologist">
                    <p>Gynecologist</p>
                </a>
                <a href="doctors.jsp?speciality=Dermatologist" class="speciality-item">
                    <img src="images/Dermatologist.svg" alt="Dermatologist">
                    <p>Dermatologist</p>
                </a>
                <a href="doctors.jsp?speciality=Pediatricians" class="speciality-item">
                    <img src="images/Pediatricians.svg" alt="Pediatricians">
                    <p>Pediatricians</p>
                </a>
                <a href="doctors.jsp?speciality=Neurologist" class="speciality-item">
                    <img src="images/Neurologist.svg" alt="Neurologist">
                    <p>Neurologist</p>
                </a>
                <a href="doctors.jsp?speciality=Gastroenterologist" class="speciality-item">
                    <img src="images/Gastroenterologist.svg" alt="Gastroenterologist">
                    <p>Gastroenterologist</p>
                </a>
            </div>
        </div>

        <!-- Top Doctors Section -->
        <div class="top-doctors-section">
            <h2>Top Doctors to Book</h2>
            <p>Simply browse through our extensive list of trusted doctors.</p>
            <div class="doctors-grid">
                <% 
                    try {
                        DoctorDAO docDao = new DoctorDAO();
                        List<Doctor> docList = docDao.getActiveDoctors();
                        int count = 0;
                        for(Doctor d : docList) {
                            if(count >= 10) break;
                %>
                <a href="bookAppointment?doctorId=<%= d.getId() %>" class="doctor-card">
                    <div class="img-wrapper">
                        <img src="<%= SecurityUtil.safeImageSrc(d.getImage()) %>" alt="<%= SecurityUtil.escapeHtml(d.getName()) %>">
                    </div>
                    <div class="doctor-info">
                        <div class="availability">Available</div>
                        <h3><%= SecurityUtil.escapeHtml(d.getName()) %></h3>
                        <p><%= SecurityUtil.escapeHtml(d.getSpeciality()) %></p>
                    </div>
                </a>
                <% 
                        count++; 
                        } 
                    } catch (Exception e) {
                        out.println("<p style='color:red;'>Error loading doctors: " + e.getMessage() + "</p>");
                        e.printStackTrace(new java.io.PrintWriter(out));
                    }
                %>
            </div>
            <a href="doctors.jsp" class="btn-more">more</a>
        </div>

        <!-- CTA Section -->
        <div class="cta-section">
            <div class="cta-content">
                <h2>Book Appointment<br>With 100+ Trusted Doctors</h2>
                <a href="login.jsp" class="btn-white-solid">Create account</a>
            </div>
            <div class="cta-image">
                <img src="images/appointment_img.png" alt="Appointment">
            </div>
        </div>
    </div>

    <!-- Footer -->
    <footer class="footer custom-container">
        <div class="footer-content">
            <div class="footer-col-1">
                <img src="images/logo.svg" alt="Logo" class="footer-logo">
                <p>Prescripto is a smart doctor appointment booking platform designed to simplify healthcare access. Patients can easily find doctors, book appointments, manage schedules, and connect with healthcare professionals online. Our mission is to provide a seamless, secure, and user-friendly experience that saves time and makes healthcare services more accessible for everyone.</p>
            </div>
            <div class="footer-col-2">
                <h3>COMPANY</h3>
                <ul>
                    <li><a href="index.jsp">Home</a></li>
                    <li><a href="about.jsp">About us</a></li>
                    <li><a href="contact.jsp">Contact us</a></li>
                    <li><a href="#">Privacy policy</a></li>
                </ul>
            </div>
            <div class="footer-col-3">
                <h3>GET IN TOUCH</h3>
                <ul>
                    <li>+1-212-456-7890</li>
                    <li>arvind@gmail.com</li>
                </ul>
            </div>
        </div>
        <div class="footer-bottom">
            <p>Copyright © 2024 Beingarvind - All Right Reserved.</p>
        </div>
    </footer>
    <script src="js/profile-dropdown.js?v=2"></script>
</body>
</html>
