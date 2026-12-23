package com.prescripto.model;

public class DoctorBlockedDate {
    private int id;
    private String doctorId;
    private String doctorName;
    private String blockedDate; // yyyy-MM-dd
    private String startTime;   // HH:mm or null for full day
    private String endTime;     // HH:mm or null for full day
    private String reason;
    private String blockType;   // HOLIDAY or BLOCKED_SLOT

    public DoctorBlockedDate() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public String getBlockedDate() { return blockedDate; }
    public void setBlockedDate(String blockedDate) { this.blockedDate = blockedDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getBlockType() { return blockType; }
    public void setBlockType(String blockType) { this.blockType = blockType; }

    public boolean isFullDay() {
        return startTime == null || startTime.trim().isEmpty() || endTime == null || endTime.trim().isEmpty();
    }
}
