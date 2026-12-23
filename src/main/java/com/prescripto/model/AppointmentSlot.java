package com.prescripto.model;

public class AppointmentSlot {
    private String time;       // Formatted display time e.g. "09:00 AM"
    private String value;      // Canonical value sent on booking
    private boolean available;
    private String reason;     // AVAILABLE, BOOKED, BREAK, BLOCKED, PAST

    public AppointmentSlot() {}

    public AppointmentSlot(String time, boolean available, String reason) {
        this.time = time;
        this.value = time;
        this.available = available;
        this.reason = reason;
    }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
