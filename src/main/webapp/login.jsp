<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.prescripto.util.SecurityUtil" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login - Prescripto</title>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <nav class="navbar">
        <a href="index.jsp" class="logo">
            <img src="images/logo.svg" alt="Prescripto Logo" width="150">
        </a>
        <div class="navbar-links" style="display: flex; gap: 1rem;">
            <a href="admin-login.jsp" class="btn-outline">Admin Portal</a>
            <a href="doctor-login.jsp" class="btn-outline">Doctor Portal</a>
        </div>
    </nav>

    <div class="auth-container">
        <div class="auth-card">
            <h2 id="form-title">Login</h2>
            <p id="form-subtitle">Please log in to book an appointment</p>

            <% if(request.getAttribute("error") != null) { %>
                <div class="alert alert-error"><%= SecurityUtil.escapeHtml((String) request.getAttribute("error")) %></div>
            <% } %>
            <% if("true".equals(request.getParameter("registered"))) { %>
                <div class="alert alert-success">Registration successful! Please login.</div>
            <% } %>

            <form action="userAuth" method="POST" id="authForm">
                <input type="hidden" name="action" id="action" value="login">
                
                <div class="form-group" id="name-group" style="display: none;">
                    <label>Full Name</label>
                    <input type="text" name="name" id="name" placeholder="Enter your full name">
                </div>

                <div class="form-group">
                    <label>Email</label>
                    <input type="email" name="email" required placeholder="Enter your email">
                </div>

                <div class="form-group">
                    <label>Password</label>
                    <input type="password" name="password" required placeholder="Enter your password">
                </div>

                <button type="submit" class="btn-primary" id="submit-btn">Login</button>
            </form>

            <div class="auth-links">
                <p id="toggle-text">Don't have an account? <a href="javascript:void(0)" onclick="toggleForm()">Sign up here</a></p>
            </div>
        </div>
    </div>

    <script>
        let isLogin = true;
        function toggleForm() {
            isLogin = !isLogin;
            const title = document.getElementById('form-title');
            const subtitle = document.getElementById('form-subtitle');
            const nameGroup = document.getElementById('name-group');
            const nameInput = document.getElementById('name');
            const action = document.getElementById('action');
            const submitBtn = document.getElementById('submit-btn');
            const toggleText = document.getElementById('toggle-text');

            if (isLogin) {
                title.innerText = 'Login';
                subtitle.innerText = 'Please log in to book an appointment';
                nameGroup.style.display = 'none';
                nameInput.removeAttribute('required');
                action.value = 'login';
                submitBtn.innerText = 'Login';
                toggleText.innerHTML = 'Don\'t have an account? <a href="javascript:void(0)" onclick="toggleForm()">Sign up here</a>';
            } else {
                title.innerText = 'Create Account';
                subtitle.innerText = 'Please sign up to book an appointment';
                nameGroup.style.display = 'block';
                nameInput.setAttribute('required', 'true');
                action.value = 'register';
                submitBtn.innerText = 'Create Account';
                toggleText.innerHTML = 'Already have an account? <a href="javascript:void(0)" onclick="toggleForm()">Login here</a>';
            }
        }
    </script>
</body>
</html>
