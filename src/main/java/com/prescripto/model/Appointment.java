package com.prescripto.model;

public class Appointment {
    private int id;
    private int userId;
    private String doctorId;
    private String appointmentDate;
    private String appointmentTime;
    private String status;
    private String consultationType = "OFFLINE";
    private String reason;
    private String paymentStatus = "UNPAID";
    private Integer rescheduledFromId;

    // Additional fields for joined views
    private String userName;
    private String userEmail;
    private String userDob;
    private String doctorName;
    private String doctorImage;
    private String doctorSpeciality;
    private String doctorAddressLine1;
    private String doctorAddressLine2;
    private int doctorFees;

    public Appointment() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public String getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(String appointmentDate) { this.appointmentDate = appointmentDate; }

    public String getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(String appointmentTime) { this.appointmentTime = appointmentTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getConsultationType() { return consultationType; }
    public void setConsultationType(String consultationType) { this.consultationType = consultationType; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public Integer getRescheduledFromId() { return rescheduledFromId; }
    public void setRescheduledFromId(Integer rescheduledFromId) { this.rescheduledFromId = rescheduledFromId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public String getUserDob() { return userDob; }
    public void setUserDob(String userDob) { this.userDob = userDob; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public String getDoctorImage() { return doctorImage; }
    public void setDoctorImage(String doctorImage) { this.doctorImage = doctorImage; }

    public String getDoctorSpeciality() { return doctorSpeciality; }
    public void setDoctorSpeciality(String doctorSpeciality) { this.doctorSpeciality = doctorSpeciality; }

    public String getDoctorAddressLine1() { return doctorAddressLine1; }
    public void setDoctorAddressLine1(String doctorAddressLine1) { this.doctorAddressLine1 = doctorAddressLine1; }

    public String getDoctorAddressLine2() { return doctorAddressLine2; }
    public void setDoctorAddressLine2(String doctorAddressLine2) { this.doctorAddressLine2 = doctorAddressLine2; }

    public int getDoctorFees() { return doctorFees; }
    public void setDoctorFees(int doctorFees) { this.doctorFees = doctorFees; }
}
