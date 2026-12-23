<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin Login - Prescripto</title>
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
            <a href="doctor-login.jsp" class="btn-outline">Doctor Portal</a>
        </div>
    </nav>

    <div class="auth-container">
        <div class="auth-card">
            <h2>Admin Login</h2>
            <p>Enter your credentials to access the admin dashboard</p>

            <% if (request.getAttribute("error") != null) { %>
                <div class="alert alert-error"><%= SecurityUtil.escapeHtml((String) request.getAttribute("error")) %></div>
            <% } %>

            <form action="adminAuth" method="POST">
                <div class="form-group">
                    <label>Username</label>
                    <input type="text" name="username" required placeholder="Enter admin username" autocomplete="username">
                </div>

                <div class="form-group">
                    <label>Password</label>
                    <input type="password" name="password" required placeholder="Enter admin password" autocomplete="current-password">
                </div>

                <button type="submit" class="btn-primary">Login to Admin</button>
            </form>
        </div>
    </div>
</body>
</html>
