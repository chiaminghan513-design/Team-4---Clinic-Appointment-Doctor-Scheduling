package com.clinic.model;

import java.time.LocalDate;
import java.time.LocalTime;

// One row of the Appointment table: a patient booked into one 20-minute slot.
public class Appointment {

    private int appointmentId;
    private int doctorId;
    private int patientId;
    private LocalDate appointmentDate;
    private LocalTime slotTime;        // start of the 20-minute slot, e.g. 09:20
    private AppointmentStatus status;

    public Appointment(int appointmentId, int doctorId, int patientId,
                       LocalDate appointmentDate, LocalTime slotTime, AppointmentStatus status) {
        this.appointmentId = appointmentId;
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.appointmentDate = appointmentDate;
        this.slotTime = slotTime;
        this.status = status;
    }

    public int getAppointmentId() { return appointmentId; }
    public void setAppointmentId(int appointmentId) { this.appointmentId = appointmentId; }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate appointmentDate) { this.appointmentDate = appointmentDate; }

    public LocalTime getSlotTime() { return slotTime; }
    public void setSlotTime(LocalTime slotTime) { this.slotTime = slotTime; }

    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; }

    @Override
    public String toString() {
        return "#" + appointmentId + " " + appointmentDate + " " + slotTime + " [" + status + "]";
    }
}
