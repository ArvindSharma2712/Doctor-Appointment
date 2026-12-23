<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Doctor Login - Prescripto</title>
    <link rel="icon" type="image/svg+xml" href="images/logo.svg">
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <nav class="navbar">
        <a href="index.jsp" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links" style="display: flex; gap: 1rem;">
            <a href="login.jsp" class="btn-outline">User Login</a>
            <a href="admin-login.jsp" class="btn-outline">Admin Portal</a>
        </div>
    </nav>

    <div class="auth-container">
        <div class="auth-card">
            <h2>Doctor Login</h2>
            <p>Please log in to access your doctor portal</p>

            <% if(request.getAttribute("error") != null) { %>
                <div class="alert alert-error"><%= SecurityUtil.escapeHtml((String) request.getAttribute("error")) %></div>
            <% } %>

            <form action="doctorAuth" method="POST">
                <input type="hidden" name="action" value="login">
                
                <div class="form-group">
                    <label>Email</label>
                    <input type="email" name="email" required placeholder="Enter your email">
                </div>

                <div class="form-group">
                    <label>Password</label>
                    <input type="password" name="password" required placeholder="Enter your password">
                </div>

                <button type="submit" class="btn-primary" style="background-color: #059669;">Login</button>
            </form>
        </div>
    </div>
</body>
</html>
