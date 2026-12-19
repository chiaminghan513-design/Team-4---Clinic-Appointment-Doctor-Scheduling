package com.clinic.service;

import com.clinic.dao.AppointmentDao;
import com.clinic.dao.DoctorDao;
import com.clinic.dao.DoctorLeaveDao;
import com.clinic.dao.DoctorScheduleDao;
import com.clinic.dao.PatientDao;
import com.clinic.dao.QueueTicketDao;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.QueueStatus;
import com.clinic.model.QueueTicket;
import com.clinic.util.DbConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Rule S2: check-in at the counter and the daily queue numbers.
//  - Each doctor has a separate queue per day, numbered from 1 every morning.
//  - A booked patient who checks in no later than 10 minutes after their slot time
//    is called before any walk-in. A booked patient who is later joins as a walk-in.
//  - A queue number is never given twice (numbers only go up, tickets are never deleted,
//    and the database has a UNIQUE key on doctor + date + number).
// The menus pass in "now", so the rule can be tested with any time.
public class QueueService {

    public static final int LATE_LIMIT_MINUTES = 10;

    private final QueueTicketDao ticketDao = new QueueTicketDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final PatientDao patientDao = new PatientDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final DoctorLeaveDao leaveDao = new DoctorLeaveDao();
    private final DoctorScheduleDao scheduleDao = new DoctorScheduleDao();

    // ---------- Check-in ----------

    // A patient with an appointment today checks in. Returns their ticket.
    // Two changes in ONE transaction: the appointment becomes CHECKED_IN AND a queue ticket
    // is added. Both are saved, or neither.
    public QueueTicket checkInBooked(int appointmentId, LocalDateTime now) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            Appointment appt = appointmentDao.findById(conn, appointmentId);
            if (appt == null) {
                throw new IllegalArgumentException("Appointment #" + appointmentId + " was not found.");
            }
            if (appt.getStatus() != AppointmentStatus.BOOKED) {
                throw new IllegalArgumentException("Only a BOOKED appointment can check in (this one is "
                        + appt.getStatus() + ").");
            }
            if (!appt.getAppointmentDate().equals(now.toLocalDate())) {
                throw new IllegalArgumentException("This appointment is on " + appt.getAppointmentDate()
                        + ", not today.");
            }

            // On time = no later than slot time + 10 minutes. Early is also on time.
            LocalDateTime latest = LocalDateTime.of(appt.getAppointmentDate(), appt.getSlotTime())
                    .plusMinutes(LATE_LIMIT_MINUTES);
            boolean onTime = !now.isAfter(latest);

            conn.setAutoCommit(false);
            try {
                appointmentDao.updateStatus(conn, appointmentId, AppointmentStatus.CHECKED_IN);
                QueueTicket ticket = addTicket(conn, appt.getDoctorId(), appt.getPatientId(),
                        appointmentId, onTime, now);
                conn.commit();
                return ticket;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // A patient without an appointment checks in for a doctor today. Returns their ticket.
    public QueueTicket checkInWalkIn(int patientId, int doctorId, LocalDateTime now) throws SQLException {
        LocalDate today = now.toLocalDate();
        try (Connection conn = DbConnection.getConnection()) {
            if (patientDao.findById(conn, patientId) == null) {
                throw new IllegalArgumentException("Patient #" + patientId + " was not found.");
            }
            if (doctorDao.findById(conn, doctorId) == null) {
                throw new IllegalArgumentException("Doctor #" + doctorId + " was not found.");
            }
            if (leaveDao.isOnLeave(conn, doctorId, today)) {
                throw new IllegalArgumentException("This doctor is on leave today.");
            }
            if (scheduleDao.findByDoctorAndDay(conn, doctorId, today.getDayOfWeek()) == null) {
                throw new IllegalArgumentException("This doctor does not work on " + today.getDayOfWeek() + ".");
            }
            if (ticketDao.isInQueue(conn, patientId, doctorId, today)) {
                throw new IllegalArgumentException("This patient is already in this doctor's queue today.");
            }

            conn.setAutoCommit(false);
            try {
                QueueTicket ticket = addTicket(conn, doctorId, patientId, null, false, now);
                conn.commit();
                return ticket;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Gives the next queue number and saves the ticket. Must be called inside a transaction,
    // so the number stays locked until the ticket is saved.
    private QueueTicket addTicket(Connection conn, int doctorId, int patientId, Integer appointmentId,
                                  boolean priority, LocalDateTime now) throws SQLException {
        LocalDate today = now.toLocalDate();
        int number = ticketDao.nextQueueNumber(conn, doctorId, today);
        QueueTicket ticket = new QueueTicket(0, doctorId, patientId, appointmentId, today, number,
                priority, now, QueueStatus.WAITING);
        ticket.setTicketId(ticketDao.insert(conn, ticket));
        return ticket;
    }

    // ---------- Doctor ----------

    // The doctor's queue for one day, in calling order.
    public List<QueueTicket> getQueue(int doctorId, LocalDate date) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return ticketDao.findByDoctorAndDate(conn, doctorId, date);
        }
    }

    // The doctor calls the next patient, in ONE transaction:
    //  1. the patient they were seeing becomes DONE (and their appointment, if any, COMPLETED)
    //  2. the next WAITING patient becomes CALLED.
    // Returns the called ticket, or null if nobody is waiting.
    public QueueTicket callNext(int doctorId, LocalDate date) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                QueueTicket current = ticketDao.findCalled(conn, doctorId, date);
                if (current != null) {
                    ticketDao.updateStatus(conn, current.getTicketId(), QueueStatus.DONE);
                    if (current.getAppointmentId() != null) {
                        appointmentDao.updateStatus(conn, current.getAppointmentId(), AppointmentStatus.COMPLETED);
                    }
                }
                QueueTicket next = ticketDao.findNextWaiting(conn, doctorId, date);
                if (next != null) {
                    ticketDao.updateStatus(conn, next.getTicketId(), QueueStatus.CALLED);
                    next.setStatus(QueueStatus.CALLED);
                }
                conn.commit();
                return next;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // The doctor's appointments on one day (any status), earliest first.
    public List<Appointment> getAppointments(int doctorId, LocalDate date) throws SQLException {
        List<Appointment> result = new ArrayList<>();
        try (Connection conn = DbConnection.getConnection()) {
            for (Appointment a : appointmentDao.findByDoctor(conn, doctorId)) {
                if (a.getAppointmentDate().equals(date)) {
                    result.add(0, a);     // the DAO gives newest first, so add to the front
                }
            }
        }
        return result;
    }
}
