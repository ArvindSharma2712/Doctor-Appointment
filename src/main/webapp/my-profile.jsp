<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <%@ page import="com.prescripto.model.User" %>
        <%@ page import="com.prescripto.util.SecurityUtil" %>
            <% User user=(User) session.getAttribute("user"); if (user==null) { response.sendRedirect("login.jsp");
                return; } String csrfToken=SecurityUtil.getCsrfToken(request); %>
                <!DOCTYPE html>
                <html lang="en">

                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>My Profile - Prescripto</title>
                    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;500;600;700&display=swap"
                        rel="stylesheet">
                    <link rel="stylesheet" href="css/style.css">
                    <link rel="stylesheet" href="css/home.css">
                    <link rel="stylesheet" href="css/user.css?v=3">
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
                        <div class="navbar-actions">
                            <% String initialGender=user.getGender() !=null ? user.getGender() : "" ; %>
                            <div class="profile-dropdown-container"
                                style="cursor: pointer; display: flex; align-items: center; gap: 0.5rem;">
                                <img src="<%= "Female".equals(initialGender) ? "images/female_profile.png" : "images/Male_profile_pic.png" %>" alt="Profile"
                                    style="width: 40px; height: 40px; border-radius: 50%;<%= ("Male".equals(initialGender) || "Female".equals(initialGender)) ? "" : " display:none;" %>">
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

                    <div class="custom-container profile-container" style="margin-top: 2.5rem;">
                            <div class="profile-img" id="profileImgBox" style="<%= ("Male".equals(initialGender) || "Female".equals(initialGender)) ? "" : "display:none;" %>">
                                <img id="profileAvatar" src="<%= "Female".equals(initialGender) ? "images/female_profile.png" : "images/Male_profile_pic.png" %>" alt="Profile Picture">
                            </div>
                            <div class="profile-name">
                                <%= SecurityUtil.escapeHtml(user.getName()) %>
                            </div>

                            <% if ("true".equals(request.getParameter("updated"))) { %>
                                <div class="alert alert-success">Profile updated successfully.</div>
                                <% } %>
                                    <% if (request.getAttribute("error") !=null) { %>
                                        <div class="alert alert-error">
                                            <%= SecurityUtil.escapeHtml((String) request.getAttribute("error")) %>
                                        </div>
                                        <% } %>

                                            <hr
                                                style="border: none; border-top: 1px solid var(--border-color); margin-bottom: 2rem;">

                                            <form action="profile" method="POST">
                                                <input type="hidden" name="csrfToken"
                                                    value="<%= SecurityUtil.escapeHtml(csrfToken) %>">

                                                <div class="profile-section-title">CONTACT INFORMATION</div>
                                                <div class="profile-grid">
                                                    <div class="profile-label">Full Name:</div>
                                                    <div class="profile-value">
                                                        <input type="text" name="name" class="profile-input" required
                                                            value="<%= SecurityUtil.escapeHtml(user.getName()) %>">
                                                    </div>

                                                    <div class="profile-label">Email Id:</div>
                                                    <div class="profile-value" style="color: var(--primary-color);">
                                                        <%= SecurityUtil.escapeHtml(user.getEmail()) %>
                                                    </div>

                                                    <div class="profile-label">Phone:</div>
                                                    <div class="profile-value">
                                                        <input type="text" name="phone" class="profile-input"
                                                            placeholder="Enter phone number"
                                                            value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(user.getPhone())) %>">
                                                    </div>

                                                    <div class="profile-label">Address:</div>
                                                    <div class="profile-value">
                                                        <textarea name="address" class="profile-textarea" rows="2"
                                                            placeholder="Enter your address"><%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(user.getAddress())) %></textarea>
                                                    </div>
                                                </div>

                                                <div class="profile-section-title">BASIC INFORMATION</div>
                                                <div class="profile-grid">
                                                    <div class="profile-label">Gender:</div>
                                                    <div class="profile-value">
                                                        <% String g=user.getGender() !=null ? user.getGender() : "" ; %>
                                                            <select name="gender" id="genderSelect"
                                                                class="profile-select">
                                                                <option value="" <%=g.isEmpty() ? "selected" : "" %>>Not
                                                                    specified</option>
                                                                <option value="Male" <%="Male" .equals(g) ? "selected"
                                                                    : "" %>>Male</option>
                                                                <option value="Female" <%="Female" .equals(g)
                                                                    ? "selected" : "" %>>Female</option>
                                                                <option value="Other" <%="Other" .equals(g) ? "selected"
                                                                    : "" %>>Other</option>
                                                            </select>
                                                    </div>

                                                    <div class="profile-label">Birth Date:</div>
                                                    <div class="profile-value">
                                                        <input type="date" name="dob" class="profile-input"
                                                            value="<%= SecurityUtil.escapeHtml(SecurityUtil.trimToEmpty(user.getDob())) %>"
                                                            style="width: auto;">
                                                    </div>
                                                </div>

                                                <div style="margin-top: 2rem;">
                                                    <button type="submit" class="btn-primary"
                                                        style="padding: 0.75rem 2rem;">Save Profile</button>
                                                </div>
                                            </form>
                    </div>

                    <footer class="footer custom-container">
                        <div class="footer-content">
                            <div class="footer-col-1">
                                <img src="images/logo.svg" alt="Logo" class="footer-logo">
                                <p>Prescripto is a smart doctor appointment booking platform designed to simplify
                                    healthcare access.</p>
                            </div>
                            <div class="footer-col-2">
                                <h3>COMPANY</h3>
                                <ul>
                                    <li><a href="index.jsp">Home</a></li>
                                    <li><a href="about.jsp">About us</a></li>
                                    <li><a href="contact.jsp">Contact us</a></li>
                                </ul>
                            </div>
                            <div class="footer-col-3">
                                <h3>GET IN TOUCH</h3>
                                <ul>
                                    <li>+91-9876543210</li>
                                    <li>care@prescripto.local</li>
                                </ul>
                            </div>
                        </div>
                        <div class="footer-bottom">
                            <p>Copyright © Prescripto - All Right Reserved.</p>
                        </div>
                    </footer>
                    <script src="js/profile-dropdown.js?v=2"></script>
                    <script>
                        (function () {
                            const genderSelect = document.getElementById('genderSelect');
                            const imgBox = document.getElementById('profileImgBox');
                            const avatar = document.getElementById('profileAvatar');
                            const navAvatar = document.querySelector('.profile-dropdown-container img[alt="Profile"]');
                            if (!genderSelect || !imgBox || !avatar) return;

                            function updateAvatar() {
                                const val = genderSelect.value;
                                if (val === 'Male') {
                                    avatar.src = 'images/Male_profile_pic.png';
                                    imgBox.style.display = 'block';
                                    if (navAvatar) { navAvatar.src = 'images/Male_profile_pic.png'; navAvatar.style.display = 'inline-block'; }
                                } else if (val === 'Female') {
                                    avatar.src = 'images/female_profile.png';
                                    imgBox.style.display = 'block';
                                    if (navAvatar) { navAvatar.src = 'images/female_profile.png'; navAvatar.style.display = 'inline-block'; }
                                } else {
                                    imgBox.style.display = 'none';
                                    if (navAvatar) { navAvatar.style.display = 'none'; }
                                }
                            }

                            genderSelect.addEventListener('change', updateAvatar);
                            updateAvatar();
                        })();
                    </script>
                </body>

                </html>