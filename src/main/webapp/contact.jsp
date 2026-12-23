<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Contact Us - Prescripto</title>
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
            <a href="about.jsp">ABOUT</a>
            <a href="contact.jsp" class="active">CONTACT</a>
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
        <h1 class="page-title">CONTACT <b>US</b></h1>
        
        <div class="contact-container">
            <div class="contact-image">
                <img src="images/contact_image.png" alt="Contact Us">
            </div>
            <div class="contact-content">
                <h3>OUR OFFICE</h3>
                <div class="address">
                    <p>00000 Willms Station</p>
                    <p>Suite 000, Washington, USA</p>
                </div>
                <div class="address">
                    <p>Tel: (000) 000-0000</p>
                    <p>Email: arvind@gmail.com</p>
                </div>

                <h3>CAREERS AT PRESCRIPTO</h3>
                <p>Learn more about our teams and job openings.</p>
                <a href="#" class="explore-btn">Explore Jobs</a>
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
