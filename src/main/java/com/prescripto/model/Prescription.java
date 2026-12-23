package com.prescripto.model;

import java.util.ArrayList;
import java.util.List;

public class Prescription {
    private int id;
    private String prescriptionCode;
    private int appointmentId;
    private String doctorId;
    private int userId;
    private String diagnosis;
    private String instructions;
    private String followUpDate;
    private String status; // ISSUED, AMENDED
    private String prescriptionFile; // stored outside webroot
    private String issuedAt;
    private String updatedAt;

    // Joined display fields
    private String doctorName;
    private String doctorSpeciality;
    private String doctorDegree;
    private String doctorEmail;
    private String patientName;
    private String patientEmail;
    private String patientGender;
    private String patientDob;
    private String appointmentDate;
    private String appointmentTime;

    private List<PrescriptionMedicine> medicines = new ArrayList<>();
    private List<PrescriptionAuditLog> auditLogs = new ArrayList<>();

    public Prescription() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPrescriptionCode() { return prescriptionCode; }
    public void setPrescriptionCode(String prescriptionCode) { this.prescriptionCode = prescriptionCode; }

    public int getAppointmentId() { return appointmentId; }
    public void setAppointmentId(int appointmentId) { this.appointmentId = appointmentId; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public String getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(String followUpDate) { this.followUpDate = followUpDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPrescriptionFile() { return prescriptionFile; }
    public void setPrescriptionFile(String prescriptionFile) { this.prescriptionFile = prescriptionFile; }

    public String getIssuedAt() { return issuedAt; }
    public void setIssuedAt(String issuedAt) { this.issuedAt = issuedAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public String getDoctorSpeciality() { return doctorSpeciality; }
    public void setDoctorSpeciality(String doctorSpeciality) { this.doctorSpeciality = doctorSpeciality; }

    public String getDoctorDegree() { return doctorDegree; }
    public void setDoctorDegree(String doctorDegree) { this.doctorDegree = doctorDegree; }

    public String getDoctorEmail() { return doctorEmail; }
    public void setDoctorEmail(String doctorEmail) { this.doctorEmail = doctorEmail; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getPatientEmail() { return patientEmail; }
    public void setPatientEmail(String patientEmail) { this.patientEmail = patientEmail; }

    public String getPatientGender() { return patientGender; }
    public void setPatientGender(String patientGender) { this.patientGender = patientGender; }

    public String getPatientDob() { return patientDob; }
    public void setPatientDob(String patientDob) { this.patientDob = patientDob; }

    public String getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(String appointmentDate) { this.appointmentDate = appointmentDate; }

    public String getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(String appointmentTime) { this.appointmentTime = appointmentTime; }

    public List<PrescriptionMedicine> getMedicines() { return medicines; }
    public void setMedicines(List<PrescriptionMedicine> medicines) { this.medicines = medicines; }

    public List<PrescriptionAuditLog> getAuditLogs() { return auditLogs; }
    public void setAuditLogs(List<PrescriptionAuditLog> auditLogs) { this.auditLogs = auditLogs; }
}
