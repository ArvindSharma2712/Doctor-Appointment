package com.prescripto.util;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Central authentication, authorization, CSRF protection, and security headers filter.
 */
@WebFilter("/*")
public class SecurityFilter implements Filter {

    private static final Set<String> PATIENT_PATHS = new HashSet<>(Arrays.asList(
            "/dashboard", "/dashboard.jsp",
            "/my-appointments.jsp",
            "/my-profile.jsp", "/profile",
            "/bookAppointment", "/book-appointment.jsp",
            "/reschedule", "/reschedule-appointment.jsp",
            "/cancelAppointment", "/cancel-appointment.jsp"
    ));

    private static final Set<String> DOCTOR_PATHS = new HashSet<>(Arrays.asList(
            "/doctorDashboard", "/doctor-dashboard.jsp"
    ));

    private static final Set<String> ADMIN_PATHS = new HashSet<>(Arrays.asList(
            "/adminDashboard", "/admin-dashboard.jsp"
    ));

    private static final Set<String> CSRF_EXEMPT_PATHS = new HashSet<>(Arrays.asList(
            "/userAuth", "/doctorAuth", "/adminAuth"
    ));

    @Override
    public void init(FilterConfig filterConfig) {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        request.setCharacterEncoding("UTF-8");
        addSecurityHeaders(response);

        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;

        // Skip static resources
        if (path.startsWith("/css/") || path.startsWith("/images/") || path.startsWith("/js/")) {
            chain.doFilter(req, res);
            return;
        }

        // Ensure CSRF token is available for forms rendered in this request
        HttpSession session = request.getSession(true);
        request.setAttribute("csrfToken", SecurityUtil.getOrCreateCsrfToken(session));

        // Authentication / Authorization checks
        if (PATIENT_PATHS.contains(path) && session.getAttribute("user") == null) {
            response.sendRedirect(contextPath + "/login.jsp");
            return;
        }
        if (DOCTOR_PATHS.contains(path) && session.getAttribute("doctor") == null) {
            response.sendRedirect(contextPath + "/doctor-login.jsp");
            return;
        }
        if (ADMIN_PATHS.contains(path) && session.getAttribute("admin") == null) {
            response.sendRedirect(contextPath + "/admin-login.jsp");
            return;
        }

        // CSRF validation for state-changing POST requests
        if ("POST".equalsIgnoreCase(request.getMethod()) && !CSRF_EXEMPT_PATHS.contains(path)) {
            if (!SecurityUtil.isValidCsrfToken(request)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
                return;
            }
        }

        chain.doFilter(req, res);
    }

    private void addSecurityHeaders(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
    }

    @Override
    public void destroy() {}
}
