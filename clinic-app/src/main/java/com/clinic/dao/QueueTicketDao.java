package com.clinic.dao;

import com.clinic.model.QueueStatus;
import com.clinic.model.QueueTicket;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Reads and writes the QueueTicket table. Only SQL lives here; rule S2 is in QueueService.
public class QueueTicketDao {

    private static final String COLUMNS = "ticket_id, doctor_id, patient_id, appointment_id, queue_date, "
            + "queue_number, is_priority, checkin_time, status";

    // The next queue number for this doctor on this date: the highest number so far + 1,
    // or 1 if nobody has checked in yet today. Tickets are never deleted, so a number is never reused.
    // FOR UPDATE locks these rows until the transaction ends, so two check-ins at the same
    // moment cannot both get the same number.
    public int nextQueueNumber(Connection conn, int doctorId, LocalDate date) throws SQLException {
        String sql = "SELECT COALESCE(MAX(queue_number), 0) + 1 FROM QueueTicket "
                + "WHERE doctor_id = ? AND queue_date = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // Adds a ticket and returns the new ticket_id.
    public int insert(Connection conn, QueueTicket t) throws SQLException {
        String sql = "INSERT INTO QueueTicket (doctor_id, patient_id, appointment_id, queue_date, "
                + "queue_number, is_priority, checkin_time, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getDoctorId());
            ps.setInt(2, t.getPatientId());
            if (t.getAppointmentId() == null) {
                ps.setNull(3, Types.INTEGER);          // walk-in: no appointment
            } else {
                ps.setInt(3, t.getAppointmentId());
            }
            ps.setDate(4, Date.valueOf(t.getQueueDate()));
            ps.setInt(5, t.getQueueNumber());
            ps.setBoolean(6, t.isPriority());
            ps.setTimestamp(7, Timestamp.valueOf(t.getCheckinTime()));
            ps.setString(8, t.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // True if this patient already has a WAITING or CALLED ticket for this doctor on this date.
    public boolean isInQueue(Connection conn, int patientId, int doctorId, LocalDate date) throws SQLException {
        String sql = "SELECT COUNT(*) FROM QueueTicket WHERE patient_id = ? AND doctor_id = ? "
                + "AND queue_date = ? AND status IN ('WAITING', 'CALLED')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, doctorId);
            ps.setDate(3, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // The whole queue of one doctor on one date, in the order patients will be called:
    // booked-on-time patients first, then walk-ins, each group by queue number.
    public List<QueueTicket> findByDoctorAndDate(Connection conn, int doctorId, LocalDate date)
            throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM QueueTicket WHERE doctor_id = ? AND queue_date = ? "
                + "ORDER BY is_priority DESC, queue_number";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            return readList(ps);
        }
    }

    // The next WAITING ticket to call (same order as above), or null if nobody is waiting.
    public QueueTicket findNextWaiting(Connection conn, int doctorId, LocalDate date) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM QueueTicket WHERE doctor_id = ? AND queue_date = ? "
                + "AND status = 'WAITING' ORDER BY is_priority DESC, queue_number LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            List<QueueTicket> list = readList(ps);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    public void updateStatus(Connection conn, int ticketId, QueueStatus status) throws SQLException {
        String sql = "UPDATE QueueTicket SET status = ? WHERE ticket_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, ticketId);
            ps.executeUpdate();
        }
    }

    // The patient the doctor is seeing now (status CALLED), or null if none.
    public QueueTicket findCalled(Connection conn, int doctorId, LocalDate date) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM QueueTicket WHERE doctor_id = ? AND queue_date = ? "
                + "AND status = 'CALLED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            List<QueueTicket> list = readList(ps);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    private List<QueueTicket> readList(PreparedStatement ps) throws SQLException {
        List<QueueTicket> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int apptId = rs.getInt("appointment_id");
                Integer appointmentId = rs.wasNull() ? null : apptId;   // NULL column -> null
                list.add(new QueueTicket(
                        rs.getInt("ticket_id"),
                        rs.getInt("doctor_id"),
                        rs.getInt("patient_id"),
                        appointmentId,
                        rs.getDate("queue_date").toLocalDate(),
                        rs.getInt("queue_number"),
                        rs.getBoolean("is_priority"),
                        rs.getTimestamp("checkin_time").toLocalDateTime(),
                        QueueStatus.valueOf(rs.getString("status"))));
            }
        }
        return list;
    }
}
