package com.prescripto.model;

public class DoctorAvailability {
    private int id;
    private String doctorId;
    private int dayOfWeek; // 1 = Monday .. 7 = Sunday (java.time.DayOfWeek)
    private boolean working;
    private String startTime; // HH:mm
    private String endTime;   // HH:mm
    private String breakStart; // HH:mm (optional)
    private String breakEnd;   // HH:mm (optional)
    private int slotDurationMinutes;

    public DoctorAvailability() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public boolean isWorking() { return working; }
    public void setWorking(boolean working) { this.working = working; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getBreakStart() { return breakStart; }
    public void setBreakStart(String breakStart) { this.breakStart = breakStart; }

    public String getBreakEnd() { return breakEnd; }
    public void setBreakEnd(String breakEnd) { this.breakEnd = breakEnd; }

    public int getSlotDurationMinutes() { return slotDurationMinutes; }
    public void setSlotDurationMinutes(int slotDurationMinutes) { this.slotDurationMinutes = slotDurationMinutes; }

    public String getDayName() {
        switch (dayOfWeek) {
            case 1: return "Monday";
            case 2: return "Tuesday";
            case 3: return "Wednesday";
            case 4: return "Thursday";
            case 5: return "Friday";
            case 6: return "Saturday";
            case 7: return "Sunday";
            default: return "Day " + dayOfWeek;
        }
    }
}
