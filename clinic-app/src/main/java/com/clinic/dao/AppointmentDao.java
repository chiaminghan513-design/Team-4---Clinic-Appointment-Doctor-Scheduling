package com.clinic.dao;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Reads and writes the Appointment table.
public class AppointmentDao {

    private static final String COLUMNS =
            "appointment_id, doctor_id, patient_id, appointment_date, slot_time, status";

    // Books a slot and returns the new appointment_id.
    // If the slot is already BOOKED, MySQL's UNIQUE key rejects it and this throws
    // SQLIntegrityConstraintViolationException, so a slot can never be double-booked.
    public int insert(Connection conn, Appointment appt) throws SQLException {
        String sql = "INSERT INTO Appointment (doctor_id, patient_id, appointment_date, slot_time, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, appt.getDoctorId());
            ps.setInt(2, appt.getPatientId());
            ps.setDate(3, Date.valueOf(appt.getAppointmentDate()));
            ps.setTime(4, Time.valueOf(appt.getSlotTime()));
            ps.setString(5, appt.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // Changes the status of one appointment, e.g. to CANCELLED. Returns true if it was found.
    public boolean updateStatus(Connection conn, int appointmentId, AppointmentStatus status) throws SQLException {
        String sql = "UPDATE Appointment SET status = ? WHERE appointment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        }
    }

    // Rule S1: when leave is added, every BOOKED appointment that day becomes NEEDS_RESCHEDULING.
    // Returns how many appointments were changed.
    public int markNeedsRescheduling(Connection conn, int doctorId, LocalDate date) throws SQLException {
        String sql = "UPDATE Appointment SET status = 'NEEDS_RESCHEDULING' "
                + "WHERE doctor_id = ? AND appointment_date = ? AND status = 'BOOKED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            return ps.executeUpdate();
        }
    }

    // A doctor's taken slots on one date, by slot time (used to work out free slots).
    // A CHECKED_IN or COMPLETED appointment also keeps its slot taken: the patient came in that slot.
    public List<Appointment> findBookedByDoctorAndDate(Connection conn, int doctorId, LocalDate date)
            throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Appointment "
                + "WHERE doctor_id = ? AND appointment_date = ? AND status IN ('BOOKED', 'CHECKED_IN', 'COMPLETED') "
                + "ORDER BY slot_time";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            return readList(ps);
        }
    }

    // All appointments of a doctor (any status), newest first.
    public List<Appointment> findByDoctor(Connection conn, int doctorId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Appointment WHERE doctor_id = ? "
                + "ORDER BY appointment_date DESC, slot_time DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            return readList(ps);
        }
    }

    // All appointments of a patient (any status), newest first.
    public List<Appointment> findByPatient(Connection conn, int patientId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Appointment WHERE patient_id = ? "
                + "ORDER BY appointment_date DESC, slot_time DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            return readList(ps);
        }
    }

    // Returns null if not found.
    public Appointment findById(Connection conn, int appointmentId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Appointment WHERE appointment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            List<Appointment> list = readList(ps);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    // Runs the query and turns every row into an Appointment.
    private List<Appointment> readList(PreparedStatement ps) throws SQLException {
        List<Appointment> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Appointment(
                        rs.getInt("appointment_id"),
                        rs.getInt("doctor_id"),
                        rs.getInt("patient_id"),
                        rs.getDate("appointment_date").toLocalDate(),
                        rs.getTime("slot_time").toLocalTime(),
                        AppointmentStatus.valueOf(rs.getString("status"))));   // "BOOKED" -> enum
            }
        }
        return list;
    }
}
