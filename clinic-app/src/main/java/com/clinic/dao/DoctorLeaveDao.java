package com.clinic.dao;

import com.clinic.model.DoctorLeave;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Reads and writes the DoctorLeave table.
public class DoctorLeaveDao {

    public void insert(Connection conn, DoctorLeave leave) throws SQLException {
        String sql = "INSERT INTO DoctorLeave (doctor_id, leave_date, reason) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, leave.getDoctorId());
            ps.setDate(2, Date.valueOf(leave.getLeaveDate()));   // LocalDate -> SQL DATE
            ps.setString(3, leave.getReason());
            ps.executeUpdate();
        }
    }

    // All leave days of one doctor, earliest first.
    public List<DoctorLeave> findByDoctor(Connection conn, int doctorId) throws SQLException {
        String sql = "SELECT leave_id, doctor_id, leave_date, reason FROM DoctorLeave "
                + "WHERE doctor_id = ? ORDER BY leave_date";
        List<DoctorLeave> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new DoctorLeave(
                            rs.getInt("leave_id"),
                            rs.getInt("doctor_id"),
                            rs.getDate("leave_date").toLocalDate(),
                            rs.getString("reason")));
                }
            }
        }
        return list;
    }

    // True if the doctor is on leave on this date (used before booking a slot).
    public boolean isOnLeave(Connection conn, int doctorId, LocalDate date) throws SQLException {
        String sql = "SELECT COUNT(*) FROM DoctorLeave WHERE doctor_id = ? AND leave_date = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }
}
