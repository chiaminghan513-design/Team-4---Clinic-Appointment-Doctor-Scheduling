package com.clinic.model;

// The only allowed values for Appointment.status.
// Using an enum instead of a String means a typo like "BOOKD" will not compile.
// The names match the ENUM column in the database exactly.
public enum AppointmentStatus {
    BOOKED,
    CANCELLED,
    NEEDS_RESCHEDULING,
    CHECKED_IN,          // the patient has arrived and has a queue number
    COMPLETED            // the doctor has seen the patient
}
