package com.clinic.model;

import java.time.LocalDate;

// One row of the DoctorLeave table: a date the doctor is not working.
// No appointment can be booked with this doctor on this date (rule S1).
public class DoctorLeave {

    private int leaveId;
    private int doctorId;
    private LocalDate leaveDate;
    private String reason;

    public DoctorLeave(int leaveId, int doctorId, LocalDate leaveDate, String reason) {
        this.leaveId = leaveId;
        this.doctorId = doctorId;
        this.leaveDate = leaveDate;
        this.reason = reason;
    }

    public int getLeaveId() { return leaveId; }
    public void setLeaveId(int leaveId) { this.leaveId = leaveId; }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public LocalDate getLeaveDate() { return leaveDate; }
    public void setLeaveDate(LocalDate leaveDate) { this.leaveDate = leaveDate; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    @Override
    public String toString() {
        return leaveDate + " (" + reason + ")";
    }
}
