package com.clinic.model;

import java.time.DayOfWeek;
import java.time.LocalTime;

// One row of the DoctorSchedule table: a doctor's working hours on one day of the week.
// Example: Dr Tan works MONDAY 09:00 to 13:00.
public class DoctorSchedule {

    private int scheduleId;
    private int doctorId;
    private DayOfWeek dayOfWeek;   // Java's built-in enum: MONDAY ... SUNDAY (same names as the database)
    private LocalTime startTime;
    private LocalTime endTime;

    public DoctorSchedule(int scheduleId, int doctorId, DayOfWeek dayOfWeek,
                          LocalTime startTime, LocalTime endTime) {
        this.scheduleId = scheduleId;
        this.doctorId = doctorId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    @Override
    public String toString() {
        return dayOfWeek + " " + startTime + " - " + endTime;
    }
}
