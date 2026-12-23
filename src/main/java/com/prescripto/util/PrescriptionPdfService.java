package com.prescripto.util;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.prescripto.model.Prescription;
import com.prescripto.model.PrescriptionMedicine;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class PrescriptionPdfService {
    private static final Color PRIMARY = new Color(95, 111, 255);
    private static final Color LIGHT_BG = new Color(248, 249, 253);
    private static final Color BORDER = new Color(229, 231, 235);

    private PrescriptionPdfService() {}

    public static Path getStorageDir() {
        String custom = AppConfig.getEnv("PRESCRIPTION_STORAGE_DIR", null);
        if (custom != null && !custom.isEmpty()) {
            return Paths.get(custom).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.home"), "prescripto_prescriptions").toAbsolutePath().normalize();
    }

    /**
     * Saves the prescription PDF outside the publicly accessible web directory.
     * Returns the absolute file path.
     */
    public static String savePdfToDisk(Prescription p) throws DocumentException, IOException {
        Path dir = getStorageDir();
        Files.createDirectories(dir);
        byte[] bytes = generatePdf(p);
        String safeFileName = p.getPrescriptionCode().replaceAll("[^A-Za-z0-9._-]", "_") + ".pdf";
        Path filePath = dir.resolve(safeFileName).normalize();
        if (!filePath.startsWith(dir)) {
            throw new SecurityException("Invalid prescription storage path");
        }
        Files.write(filePath, bytes);
        return filePath.toString();
    }

    public static byte[] loadOrRegeneratePdf(Prescription p) throws DocumentException, IOException {
        if (p.getPrescriptionFile() != null && !p.getPrescriptionFile().trim().isEmpty()) {
            Path stored = Paths.get(p.getPrescriptionFile()).toAbsolutePath().normalize();
            Path dir = getStorageDir();
            if (stored.startsWith(dir) && Files.exists(stored) && Files.isRegularFile(stored)) {
                return Files.readAllBytes(stored);
            }
        }
        return generatePdf(p);
    }

    public static byte[] generatePdf(Prescription p) throws DocumentException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.WHITE);
        Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.WHITE);
        Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, PRIMARY);
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.DARK_GRAY);
        Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
        Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

        // Header banner
        PdfPTable header = new PdfPTable(2);
        header.setWidthPercentage(100);
        header.setWidths(new float[]{65, 35});

        PdfPCell left = new PdfPCell();
        left.setBackgroundColor(PRIMARY);
        left.setPadding(16);
        left.setBorder(PdfPCell.NO_BORDER);
        left.addElement(new Paragraph("PRESCRIPTO HEALTH CLINIC", titleFont));
        left.addElement(new Paragraph("Digital Medical Prescription", subtitleFont));

        PdfPCell right = new PdfPCell();
        right.setBackgroundColor(PRIMARY);
        right.setPadding(16);
        right.setBorder(PdfPCell.NO_BORDER);
        Paragraph rxCode = new Paragraph(p.getPrescriptionCode(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.WHITE));
        rxCode.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(rxCode);
        Paragraph statusP = new Paragraph("Status: " + p.getStatus(), subtitleFont);
        statusP.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(statusP);
        Paragraph issuedP = new Paragraph("Issued: " + safe(p.getIssuedAt()), subtitleFont);
        issuedP.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(issuedP);

        header.addCell(left);
        header.addCell(right);
        doc.add(header);
        doc.add(new Paragraph(" "));

        // Doctor & Patient info
        PdfPTable info = new PdfPTable(2);
        info.setWidthPercentage(100);
        info.setWidths(new float[]{50, 50});

        PdfPCell docCell = new PdfPCell();
        docCell.setBackgroundColor(LIGHT_BG);
        docCell.setBorderColor(BORDER);
        docCell.setPadding(12);
        docCell.addElement(new Paragraph("PRESCRIBING DOCTOR", sectionFont));
        docCell.addElement(new Paragraph(safe(p.getDoctorName()), labelFont));
        docCell.addElement(new Paragraph(safe(p.getDoctorDegree()) + " - " + safe(p.getDoctorSpeciality()), textFont));
        docCell.addElement(new Paragraph("Email: " + safe(p.getDoctorEmail()), smallFont));

        PdfPCell patCell = new PdfPCell();
        patCell.setBackgroundColor(LIGHT_BG);
        patCell.setBorderColor(BORDER);
        patCell.setPadding(12);
        patCell.addElement(new Paragraph("PATIENT DETAILS", sectionFont));
        patCell.addElement(new Paragraph(safe(p.getPatientName()), labelFont));
        patCell.addElement(new Paragraph("Email: " + safe(p.getPatientEmail()), textFont));
        patCell.addElement(new Paragraph("Appointment: #" + p.getAppointmentId() + " (" + safe(p.getAppointmentDate()) + " " + safe(p.getAppointmentTime()) + ")", smallFont));

        info.addCell(docCell);
        info.addCell(patCell);
        doc.add(info);
        doc.add(new Paragraph(" "));

        // Diagnosis
        doc.add(new Paragraph("DIAGNOSIS", sectionFont));
        Paragraph diag = new Paragraph(safe(p.getDiagnosis()), textFont);
        diag.setSpacingAfter(12);
        doc.add(diag);

        // Medicines Table
        doc.add(new Paragraph("PRESCRIBED MEDICINES (Rx)", sectionFont));
        PdfPTable medsTable = new PdfPTable(5);
        medsTable.setWidthPercentage(100);
        medsTable.setSpacingBefore(6);
        medsTable.setSpacingAfter(12);
        medsTable.setWidths(new float[]{28, 16, 18, 16, 22});

        String[] headers = {"Medicine", "Dosage", "Frequency", "Duration", "Notes"};
        for (String h : headers) {
            PdfPCell hc = new PdfPCell(new Phrase(h, labelFont));
            hc.setBackgroundColor(LIGHT_BG);
            hc.setBorderColor(BORDER);
            hc.setPadding(7);
            medsTable.addCell(hc);
        }

        if (p.getMedicines() != null && !p.getMedicines().isEmpty()) {
            for (PrescriptionMedicine m : p.getMedicines()) {
                addCell(medsTable, safe(m.getMedicineName()), textFont);
                addCell(medsTable, safe(m.getDosage()), textFont);
                addCell(medsTable, safe(m.getFrequency()), textFont);
                addCell(medsTable, safe(m.getDuration()), textFont);
                addCell(medsTable, safe(m.getNotes()), textFont);
            }
        } else {
            PdfPCell empty = new PdfPCell(new Phrase("No medicines listed.", textFont));
            empty.setColspan(5);
            empty.setPadding(8);
            empty.setBorderColor(BORDER);
            medsTable.addCell(empty);
        }
        doc.add(medsTable);

        // Instructions
        if (p.getInstructions() != null && !p.getInstructions().trim().isEmpty()) {
            doc.add(new Paragraph("MEDICAL INSTRUCTIONS", sectionFont));
            Paragraph inst = new Paragraph(p.getInstructions().trim(), textFont);
            inst.setSpacingAfter(12);
            doc.add(inst);
        }

        // Follow-up
        if (p.getFollowUpDate() != null && !p.getFollowUpDate().trim().isEmpty()) {
            doc.add(new Paragraph("FOLLOW-UP DATE", sectionFont));
            Paragraph fu = new Paragraph(p.getFollowUpDate().trim(), labelFont);
            fu.setSpacingAfter(20);
            doc.add(fu);
        }

        // Footer
        Paragraph sig = new Paragraph("Digitally issued by " + safe(p.getDoctorName()) + " via Prescripto Healthcare Platform.", smallFont);
        sig.setSpacingBefore(24);
        doc.add(sig);
        doc.add(new Paragraph("This prescription is linked to Appointment #" + p.getAppointmentId() + " (" + AppConfig.TIMEZONE_ID + ").", smallFont));

        doc.close();
        return out.toByteArray();
    }

    private static void addCell(PdfPTable table, String value, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(value, font));
        c.setBorderColor(BORDER);
        c.setPadding(7);
        table.addCell(c);
    }

    private static String safe(String s) {
        return s == null ? "-" : s.trim();
    }
}
