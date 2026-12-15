package com.clinic.service;

import com.clinic.dao.AppointmentDao;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.util.DbConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Business rules for patients booking, cancelling and rebooking appointments.
// Uses ScheduleService to make sure a slot is inside working hours, not on leave, and free (rule S1).
public class AppointmentService {

    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final ScheduleService scheduleService = new ScheduleService();

    // ---------- Book ----------

    // Books one 20-minute slot for a patient. Returns the new appointment.
    public Appointment book(int patientId, int doctorId, LocalDate date, LocalTime slot) throws SQLException {
        checkSlotCanBeBooked(doctorId, date, slot);

        Appointment appt = new Appointment(0, doctorId, patientId, date, slot, AppointmentStatus.BOOKED);
        try (Connection conn = DbConnection.getConnection()) {
            appt.setAppointmentId(appointmentDao.insert(conn, appt));
            return appt;
        } catch (SQLIntegrityConstraintViolationException e) {
            // Someone else booked the same slot a moment ago; the UNIQUE key stopped a double booking
            throw new IllegalArgumentException("Sorry, that slot was just taken. Please choose another.");
        }
    }

    // ---------- View ----------

    public List<Appointment> getMyAppointments(int patientId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return appointmentDao.findByPatient(conn, patientId);
        }
    }

    // Appointments that must be rebooked because the doctor took leave.
    // The patient menu shows these as a warning right after login (rule S1).
    public List<Appointment> getNeedsRescheduling(int patientId) throws SQLException {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : getMyAppointments(patientId)) {
            if (a.getStatus() == AppointmentStatus.NEEDS_RESCHEDULING) {
                result.add(a);
            }
        }
        return result;
    }

    // ---------- Cancel ----------

    // A patient cancels one of their own appointments.
    public void cancel(int patientId, int appointmentId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            Appointment appt = findOwnAppointment(conn, patientId, appointmentId);
            if (appt.getStatus() != AppointmentStatus.BOOKED
                    && appt.getStatus() != AppointmentStatus.NEEDS_RESCHEDULING) {
                throw new IllegalArgumentException("Only a booked appointment can be cancelled (this one is "
                        + appt.getStatus() + ").");
            }
            appointmentDao.updateStatus(conn, appointmentId, AppointmentStatus.CANCELLED);
        }
    }

    // ---------- Rebook ----------

    // Moves a NEEDS_RESCHEDULING appointment to a new slot (same doctor).
    // Two changes in ONE transaction: book the new slot AND cancel the old appointment.
    // If either fails, both are rolled back, so the patient never loses or doubles a booking.
    public Appointment rebook(int patientId, int oldAppointmentId, LocalDate newDate, LocalTime newSlot)
            throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            Appointment old = findOwnAppointment(conn, patientId, oldAppointmentId);
            if (old.getStatus() != AppointmentStatus.NEEDS_RESCHEDULING) {
                throw new IllegalArgumentException("Only an appointment that needs rescheduling can be rebooked.");
            }
            checkSlotCanBeBooked(old.getDoctorId(), newDate, newSlot);

            Appointment fresh = new Appointment(0, old.getDoctorId(), patientId, newDate, newSlot,
                    AppointmentStatus.BOOKED);

            conn.setAutoCommit(false);
            try {
                fresh.setAppointmentId(appointmentDao.insert(conn, fresh));
                appointmentDao.updateStatus(conn, oldAppointmentId, AppointmentStatus.CANCELLED);
                conn.commit();
                return fresh;
            } catch (SQLIntegrityConstraintViolationException e) {
                conn.rollback();
                throw new IllegalArgumentException("Sorry, that slot was just taken. Please choose another.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // ---------- Helpers ----------

    // Throws a clear message if this slot cannot be booked.
    private void checkSlotCanBeBooked(int doctorId, LocalDate date, LocalTime slot) throws SQLException {
        if (LocalDateTime.of(date, slot).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("You cannot book a time in the past.");
        }
        if (!scheduleService.isSlotAvailable(doctorId, date, slot)) {
            throw new IllegalArgumentException("That slot is not available. The doctor may be on leave, "
                    + "not working at that time, or the slot is already booked.");
        }
    }

    // Loads an appointment and makes sure it belongs to this patient.
    private Appointment findOwnAppointment(Connection conn, int patientId, int appointmentId) throws SQLException {
        Appointment appt = appointmentDao.findById(conn, appointmentId);
        if (appt == null || appt.getPatientId() != patientId) {
            throw new IllegalArgumentException("Appointment #" + appointmentId + " was not found.");
        }
        return appt;
    }
}
