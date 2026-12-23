<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%
    // GET-based cancellation is disabled to prevent CSRF and IDOR vulnerabilities.
    // Cancellation is handled via POST /cancelAppointment with ownership verification.
    response.sendRedirect("my-appointments.jsp");
%>
