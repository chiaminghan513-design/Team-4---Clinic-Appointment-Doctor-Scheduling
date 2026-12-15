package com.clinic.service;

import com.clinic.dao.AppointmentDao;
import com.clinic.dao.DoctorLeaveDao;
import com.clinic.dao.DoctorScheduleDao;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.DoctorLeave;
import com.clinic.model.DoctorSchedule;
import com.clinic.util.DbConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Rule S1 (Schedule & leave):
//  - slots are generated only inside a doctor's working hours
//  - no slot can be booked on a day the doctor is on leave
//  - adding leave on a day with appointments changes them to NEEDS_RESCHEDULING
public class ScheduleService {

    public static final int SLOT_MINUTES = 20;

    private final DoctorScheduleDao scheduleDao = new DoctorScheduleDao();
    private final DoctorLeaveDao leaveDao = new DoctorLeaveDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();

    // ---------- Weekly working hours (admin) ----------

    // Sets (or changes) a doctor's hours for one day of the week.
    // Future BOOKED appointments on that day that no longer fit the new slots become
    // NEEDS_RESCHEDULING, in the SAME transaction as the change.
    // Returns how many appointments were affected.
    public int setWorkingHours(int doctorId, DayOfWeek day, LocalTime start, LocalTime end) throws SQLException {
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Start time must be before end time.");
        }
        if (start.plusMinutes(SLOT_MINUTES).isAfter(end)) {
            throw new IllegalArgumentException("Working hours must be at least " + SLOT_MINUTES + " minutes.");
        }
        List<LocalTime> newSlots = splitIntoSlots(start, end);

        try (Connection conn = DbConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                scheduleDao.save(conn, new DoctorSchedule(0, doctorId, day, start, end));
                int affected = markBookingsOutsideSlots(conn, doctorId, day, newSlots);
                conn.commit();
                return affected;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Removes a working day. Every future BOOKED appointment on that day becomes
    // NEEDS_RESCHEDULING, in the same transaction. Returns how many were affected.
    public int removeWorkingDay(int doctorId, DayOfWeek day) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!scheduleDao.delete(conn, doctorId, day)) {
                    throw new IllegalArgumentException("The doctor does not work on " + day + ".");
                }
                // No slots any more on this day, so every booking on it is affected
                int affected = markBookingsOutsideSlots(conn, doctorId, day, new ArrayList<>());
                conn.commit();
                return affected;
            } catch (SQLException | IllegalArgumentException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Finds the doctor's BOOKED appointments from today on, on this day of the week,
    // whose slot is not in the new list of slots, and marks them NEEDS_RESCHEDULING.
    // Uses the caller's connection so it is part of the caller's transaction.
    private int markBookingsOutsideSlots(Connection conn, int doctorId, DayOfWeek day, List<LocalTime> slots)
            throws SQLException {
        int count = 0;
        for (Appointment a : appointmentDao.findByDoctor(conn, doctorId)) {
            boolean isBooked = a.getStatus() == AppointmentStatus.BOOKED;
            boolean notPast = !a.getAppointmentDate().isBefore(LocalDate.now());
            boolean sameDay = a.getAppointmentDate().getDayOfWeek() == day;
            if (isBooked && notPast && sameDay && !slots.contains(a.getSlotTime())) {
                appointmentDao.updateStatus(conn, a.getAppointmentId(), AppointmentStatus.NEEDS_RESCHEDULING);
                count++;
            }
        }
        return count;
    }

    public List<DoctorSchedule> getWeeklySchedule(int doctorId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return scheduleDao.findByDoctor(conn, doctorId);
        }
    }

    // ---------- Slots ----------

    // Splits working hours into 20-minute slot start times.
    // Example: 09:00-10:00 -> [09:00, 09:20, 09:40]. A slot must END by the end time,
    // so 09:00-10:10 also gives 3 slots (09:00-10:00), the last 10 minutes are not used.
    public List<LocalTime> splitIntoSlots(LocalTime start, LocalTime end) {
        List<LocalTime> slots = new ArrayList<>();
        LocalTime slot = start;
        while (!slot.plusMinutes(SLOT_MINUTES).isAfter(end)) {
            slots.add(slot);
            slot = slot.plusMinutes(SLOT_MINUTES);
        }
        return slots;
    }

    // Slots that can still be booked with this doctor on this date.
    // Empty list if the doctor is on leave, does not work that day, or every slot is taken.
    public List<LocalTime> getAvailableSlots(int doctorId, LocalDate date) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            if (leaveDao.isOnLeave(conn, doctorId, date)) {
                return new ArrayList<>();                         // rule S1: no slots on a leave day
            }
            DoctorSchedule hours = scheduleDao.findByDoctorAndDay(conn, doctorId, date.getDayOfWeek());
            if (hours == null) {
                return new ArrayList<>();                         // doctor does not work that day
            }

            List<LocalTime> slots = splitIntoSlots(hours.getStartTime(), hours.getEndTime());

            // Remove the slots that already have a BOOKED appointment
            for (Appointment booked : appointmentDao.findBookedByDoctorAndDate(conn, doctorId, date)) {
                slots.remove(booked.getSlotTime());
            }
            return slots;
        }
    }

    // True if this exact slot can be booked. The booking code should call this first.
    public boolean isSlotAvailable(int doctorId, LocalDate date, LocalTime slot) throws SQLException {
        return getAvailableSlots(doctorId, date).contains(slot);
    }

    // ---------- Leave ----------

    // Adds a leave day. Any BOOKED appointments that day become NEEDS_RESCHEDULING.
    // Both changes are in ONE transaction. Returns how many appointments were affected.
    public int addLeave(int doctorId, LocalDate date, String reason) throws SQLException {
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Leave date cannot be in the past.");
        }
        try (Connection conn = DbConnection.getConnection()) {
            if (leaveDao.isOnLeave(conn, doctorId, date)) {
                throw new IllegalArgumentException("The doctor is already on leave on " + date + ".");
            }

            conn.setAutoCommit(false);
            try {
                leaveDao.insert(conn, new DoctorLeave(0, doctorId, date, reason));
                int affected = appointmentDao.markNeedsRescheduling(conn, doctorId, date);
                conn.commit();
                return affected;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<DoctorLeave> getLeave(int doctorId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return leaveDao.findByDoctor(conn, doctorId);
        }
    }
}
