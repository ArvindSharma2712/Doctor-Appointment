package com.prescripto.controller;

import com.prescripto.dao.AppointmentDAO;
import com.prescripto.dao.PrescriptionDAO;
import com.prescripto.model.Admin;
import com.prescripto.model.Appointment;
import com.prescripto.model.Doctor;
import com.prescripto.model.Prescription;
import com.prescripto.model.PrescriptionMedicine;
import com.prescripto.model.User;
import com.prescripto.util.NotificationService;
import com.prescripto.util.PrescriptionPdfService;
import com.prescripto.util.SecurityUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/prescription")
public class PrescriptionServlet extends HttpServlet {
    private final PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
    private final AppointmentDAO appointmentDAO = new AppointmentDAO();
    private final NotificationService notificationService = new NotificationService();

    private boolean canView(HttpSession session, Prescription rx) {
        if (session == null || rx == null) return false;
        User user = (User) session.getAttribute("user");
        if (user != null && user.getId() == rx.getUserId()) return true;
        Doctor doctor = (Doctor) session.getAttribute("doctor");
        if (doctor != null && doctor.getId().equals(rx.getDoctorId())) return true;
        Admin admin = (Admin) session.getAttribute("admin");
        return admin != null; // Read-only audit visibility for Admin
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        String action = request.getParameter("action");

        if ("form".equals(action)) {
            Doctor doctor = session != null ? (Doctor) session.getAttribute("doctor") : null;
            if (doctor == null) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Only authorized doctors can issue or amend prescriptions.");
                return;
            }
            try {
                int apptId = Integer.parseInt(request.getParameter("appointmentId"));
                Appointment appt = appointmentDAO.getAppointmentById(apptId);
                if (appt == null || !appt.getDoctorId().equals(doctor.getId())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "You can only manage prescriptions for your own appointments.");
                    return;
                }
                Prescription existing = prescriptionDAO.getLatestByAppointmentId(apptId);
                request.setAttribute("appointment", appt);
                request.setAttribute("prescription", existing);
                request.getRequestDispatcher("prescription-form.jsp").forward(request, response);
                return;
            } catch (NumberFormatException e) {
                response.sendRedirect("doctorDashboard?view=appointments");
                return;
            }
        }

        if ("pdf".equals(action) || "view".equals(action)) {
            try {
                int rxId = Integer.parseInt(request.getParameter("id"));
                Prescription rx = prescriptionDAO.getPrescriptionById(rxId);
                if (rx == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Prescription not found.");
                    return;
                }
                if (!canView(session, rx)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "You are not authorized to access this prescription.");
                    return;
                }
                if ("pdf".equals(action)) {
                    byte[] pdfBytes = PrescriptionPdfService.loadOrRegeneratePdf(rx);
                    response.setContentType("application/pdf");
                    response.setHeader("Content-Disposition", "attachment; filename=\"" + rx.getPrescriptionCode() + ".pdf\"");
                    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
                    response.setContentLength(pdfBytes.length);
                    response.getOutputStream().write(pdfBytes);
                    return;
                }
                request.setAttribute("prescription", rx);
                request.getRequestDispatcher("prescription-view.jsp").forward(request, response);
                return;
            } catch (Exception e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Could not load prescription.");
                return;
            }
        }

        // Default: list patient's own prescriptions with optional doctor & date filter
        if (session != null && session.getAttribute("user") != null) {
            User u = (User) session.getAttribute("user");
            String doctorQuery = SecurityUtil.trimToNull(request.getParameter("doctor"));
            String dateFilter = SecurityUtil.trimToNull(request.getParameter("date"));
            request.setAttribute("prescriptions", prescriptionDAO.getPrescriptionsByUserIdFiltered(u.getId(), doctorQuery, dateFilter));
            request.setAttribute("filterDoctor", doctorQuery);
            request.setAttribute("filterDate", dateFilter);
            request.getRequestDispatcher("my-prescriptions.jsp").forward(request, response);
            return;
        }
        response.sendRedirect("login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Doctor doctor = session != null ? (Doctor) session.getAttribute("doctor") : null;
        if (doctor == null) {
            // Explicitly prevents patients and admins from issuing/amending clinical prescriptions
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Only authorized doctors can issue or amend prescriptions.");
            return;
        }

        String action = request.getParameter("action");
        String diagnosis = SecurityUtil.trimToNull(request.getParameter("diagnosis"));
        String instructions = SecurityUtil.trimToEmpty(request.getParameter("instructions"));
        String followUpDate = SecurityUtil.trimToNull(request.getParameter("followUpDate"));

        if (diagnosis == null) {
            response.sendRedirect("doctorDashboard?view=appointments&error=diagnosis_required");
            return;
        }

        List<PrescriptionMedicine> meds = parseMedicines(request);

        if ("issue".equals(action)) {
            try {
                int apptId = Integer.parseInt(request.getParameter("appointmentId"));
                Appointment appt = appointmentDAO.getAppointmentById(apptId);
                if (appt == null || !appt.getDoctorId().equals(doctor.getId())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized appointment.");
                    return;
                }
                Prescription p = new Prescription();
                p.setAppointmentId(apptId);
                p.setDoctorId(doctor.getId());
                p.setUserId(appt.getUserId());
                p.setDiagnosis(diagnosis);
                p.setInstructions(instructions);
                p.setFollowUpDate(followUpDate);
                p.setMedicines(meds);

                int rxId = prescriptionDAO.createAndIssuePrescription(p);
                if (rxId > 0) {
                    try {
                        Prescription issued = prescriptionDAO.getPrescriptionById(rxId);
                        String path = PrescriptionPdfService.savePdfToDisk(issued);
                        prescriptionDAO.updatePrescriptionFile(rxId, path);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    notificationService.onPrescriptionIssued(rxId, false);
                    response.sendRedirect("prescription?action=view&id=" + rxId + "&saved=issued");
                    return;
                }
            } catch (NumberFormatException ignored) {}
            response.sendRedirect("doctorDashboard?view=appointments&error=rx_failed");
            return;
        }

        if ("amend".equals(action)) {
            try {
                int rxId = Integer.parseInt(request.getParameter("prescriptionId"));
                String changeSummary = SecurityUtil.trimToEmpty(request.getParameter("changeSummary"));
                Prescription existing = prescriptionDAO.getPrescriptionById(rxId);
                if (existing == null || !existing.getDoctorId().equals(doctor.getId())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized prescription.");
                    return;
                }
                existing.setDiagnosis(diagnosis);
                existing.setInstructions(instructions);
                existing.setFollowUpDate(followUpDate);
                existing.setMedicines(meds);

                if (prescriptionDAO.amendPrescription(existing, doctor.getId(), changeSummary)) {
                    try {
                        Prescription amended = prescriptionDAO.getPrescriptionById(rxId);
                        String path = PrescriptionPdfService.savePdfToDisk(amended);
                        prescriptionDAO.updatePrescriptionFile(rxId, path);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    notificationService.onPrescriptionIssued(rxId, true);
                    response.sendRedirect("prescription?action=view&id=" + rxId + "&saved=amended");
                    return;
                }
            } catch (NumberFormatException ignored) {}
            response.sendRedirect("doctorDashboard?view=prescriptions&error=amend_failed");
            return;
        }

        response.sendRedirect("doctorDashboard?view=prescriptions");
    }

    private List<PrescriptionMedicine> parseMedicines(HttpServletRequest request) {
        List<PrescriptionMedicine> list = new ArrayList<>();
        String[] names = request.getParameterValues("medName");
        String[] dosages = request.getParameterValues("medDosage");
        String[] freqs = request.getParameterValues("medFrequency");
        String[] durations = request.getParameterValues("medDuration");
        String[] notes = request.getParameterValues("medNotes");
        if (names == null) return list;

        for (int i = 0; i < names.length; i++) {
            String name = SecurityUtil.trimToNull(names[i]);
            if (name == null) continue;
            list.add(new PrescriptionMedicine(
                    name,
                    safeArr(dosages, i),
                    safeArr(freqs, i),
                    safeArr(durations, i),
                    safeArr(notes, i)
            ));
        }
        return list;
    }

    private String safeArr(String[] arr, int i) {
        return (arr != null && i < arr.length) ? SecurityUtil.trimToEmpty(arr[i]) : "";
    }
}
