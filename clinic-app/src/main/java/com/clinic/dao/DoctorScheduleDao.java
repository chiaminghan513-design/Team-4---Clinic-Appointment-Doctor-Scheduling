package com.clinic.dao;

import com.clinic.model.DoctorSchedule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

// Reads and writes the DoctorSchedule table (weekly working hours).
public class DoctorScheduleDao {

    // Sets a doctor's hours for one day. The table allows one row per doctor per day,
    // so if that day already exists, ON DUPLICATE KEY UPDATE changes its times instead.
    public void save(Connection conn, DoctorSchedule schedule) throws SQLException {
        String sql = "INSERT INTO DoctorSchedule (doctor_id, day_of_week, start_time, end_time) "
                + "VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE start_time = VALUES(start_time), end_time = VALUES(end_time)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, schedule.getDoctorId());
            ps.setString(2, schedule.getDayOfWeek().name());          // e.g. "MONDAY"
            ps.setTime(3, Time.valueOf(schedule.getStartTime()));     // LocalTime -> SQL TIME
            ps.setTime(4, Time.valueOf(schedule.getEndTime()));
            ps.executeUpdate();
        }
    }

    // Removes a working day. Returns true if a row was deleted.
    public boolean delete(Connection conn, int doctorId, DayOfWeek day) throws SQLException {
        String sql = "DELETE FROM DoctorSchedule WHERE doctor_id = ? AND day_of_week = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setString(2, day.name());
            return ps.executeUpdate() > 0;
        }
    }

    // All working days of one doctor, Monday first.
    public List<DoctorSchedule> findByDoctor(Connection conn, int doctorId) throws SQLException {
        // FIELD(...) sorts the days in week order instead of alphabetical order
        String sql = "SELECT schedule_id, doctor_id, day_of_week, start_time, end_time FROM DoctorSchedule "
                + "WHERE doctor_id = ? "
                + "ORDER BY FIELD(day_of_week,'MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY')";
        List<DoctorSchedule> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(toSchedule(rs));
                }
            }
        }
        return list;
    }

    // The doctor's hours on one day of the week, or null if they do not work that day.
    public DoctorSchedule findByDoctorAndDay(Connection conn, int doctorId, DayOfWeek day) throws SQLException {
        String sql = "SELECT schedule_id, doctor_id, day_of_week, start_time, end_time FROM DoctorSchedule "
                + "WHERE doctor_id = ? AND day_of_week = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setString(2, day.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toSchedule(rs) : null;
            }
        }
    }

    private DoctorSchedule toSchedule(ResultSet rs) throws SQLException {
        return new DoctorSchedule(
                rs.getInt("schedule_id"),
                rs.getInt("doctor_id"),
                DayOfWeek.valueOf(rs.getString("day_of_week")),   // "MONDAY" -> DayOfWeek.MONDAY
                rs.getTime("start_time").toLocalTime(),           // SQL TIME -> LocalTime
                rs.getTime("end_time").toLocalTime());
    }
}
