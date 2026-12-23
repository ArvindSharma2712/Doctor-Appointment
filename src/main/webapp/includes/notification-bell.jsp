<%@ page import="com.prescripto.util.SecurityUtil" %>
<%
    String bellRole = request.getParameter("role");
    if (bellRole == null || bellRole.isEmpty()) bellRole = "PATIENT";
    String bellCsrf = SecurityUtil.getCsrfToken(request);
%>
<div style="position:relative;display:inline-flex;align-items:center;">
    <button type="button" id="notifBellBtn" aria-label="Notifications" style="position:relative;background:#f3f4ff;border:1px solid #e2e5ff;width:38px;height:38px;border-radius:50%;display:inline-flex;align-items:center;justify-content:center;cursor:pointer;color:#4f5de0;">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"></path>
            <path d="M13.73 21a2 2 0 0 1-3.46 0"></path>
        </svg>
        <span id="notifBadge" style="display:none;position:absolute;top:-4px;right:-4px;min-width:18px;height:18px;padding:0 4px;border-radius:999px;background:#ef4444;color:#fff;font-size:0.65rem;font-weight:600;align-items:center;justify-content:center;">0</span>
    </button>
    <div id="notifDropdownPanel" style="display:none;position:absolute;right:0;top:46px;width:330px;max-height:420px;background:#fff;border:1px solid #e5e7eb;border-radius:0.75rem;box-shadow:0 12px 24px rgba(0,0,0,0.12);z-index:1200;overflow:hidden;">
        <div style="padding:0.75rem 1rem;border-bottom:1px solid #e5e7eb;display:flex;justify-content:space-between;align-items:center;background:#f8f9fd;">
            <strong style="font-size:0.9rem;color:#1f2937;">Notifications</strong>
            <button type="button" id="notifMarkAllBtn" style="background:none;border:none;color:#5f6fff;font-size:0.75rem;font-weight:600;cursor:pointer;">Mark all read</button>
        </div>
        <div id="notifList" style="max-height:360px;overflow-y:auto;"></div>
    </div>
</div>
<script src="js/notifications.js"></script>
<script>
    initNotificationBell({
        role: '<%= SecurityUtil.escapeHtml(bellRole) %>',
        csrfToken: '<%= SecurityUtil.escapeHtml(bellCsrf) %>'
    });
</script>
