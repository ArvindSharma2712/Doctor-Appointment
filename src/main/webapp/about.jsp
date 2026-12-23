<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>About Us - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
    <link rel="stylesheet" href="css/home.css">
    <link rel="stylesheet" href="css/pages.css">
    <link rel="stylesheet" href="css/user.css?v=3">
</head>
<body>
    <nav class="navbar custom-container">
        <a href="index.jsp" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links-center">
            <a href="index.jsp">HOME</a>
            <a href="doctors.jsp">ALL DOCTORS</a>
            <a href="about.jsp" class="active">ABOUT</a>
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
        <h1 class="page-title">ABOUT <b>US</b></h1>
        
        <div class="about-container">
            <div class="about-image">
                <img src="images/about_image.png" alt="About Us">
            </div>
            <div class="about-content">
                <p>Welcome to Prescripto, your trusted partner in managing your healthcare needs conveniently and efficiently. At Prescripto, we understand the challenges individuals face when it comes to scheduling doctor appointments and managing their health records.</p>
                <p>Prescripto is committed to excellence in healthcare technology. We continuously strive to enhance our platform, integrating the latest advancements to improve user experience and deliver superior service. Whether you're booking your first appointment or managing ongoing care, Prescripto is here to support you every step of the way.</p>
                <h3>Our Vision</h3>
                <p>Our vision at Prescripto is to create a seamless healthcare experience for every user. We aim to bridge the gap between patients and healthcare providers, making it easier for you to access the care you need, when you need it.</p>
            </div>
        </div>

        <h2 class="why-choose-us-title">WHY CHOOSE US</h2>
        <div class="why-choose-us-grid">
            <div class="why-box">
                <h4>EFFICIENCY:</h4>
                <p>Streamlined appointment scheduling that fits into your busy lifestyle.</p>
            </div>
            <div class="why-box">
                <h4>CONVENIENCE:</h4>
                <p>Access to a network of trusted healthcare professionals in your area.</p>
            </div>
            <div class="why-box">
                <h4>PERSONALIZATION:</h4>
                <p>Tailored recommendations and reminders to help you stay on top of your health.</p>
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