package com.clinic.dao;

import com.clinic.model.Doctor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Reads and writes the Doctor table. Only SQL lives here; business rules go in the service classes.
// Every method takes a Connection from the caller, so a service can run several DAO calls
// inside one transaction (all saved together, or all rolled back).
public class DoctorDao {

    // Adds a doctor and returns the new doctor_id that MySQL generated.
    public int insert(Connection conn, Doctor doctor) throws SQLException {
        String sql = "INSERT INTO Doctor (user_id, full_name, specialisation) VALUES (?, ?, ?)";
        // RETURN_GENERATED_KEYS lets us read back the AUTO_INCREMENT id
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, doctor.getUserId());
            ps.setString(2, doctor.getFullName());
            ps.setString(3, doctor.getSpecialisation());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // Changes a doctor's name and specialisation. Returns true if the doctor was found.
    public boolean update(Connection conn, Doctor doctor) throws SQLException {
        String sql = "UPDATE Doctor SET full_name = ?, specialisation = ? WHERE doctor_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctor.getFullName());
            ps.setString(2, doctor.getSpecialisation());
            ps.setInt(3, doctor.getDoctorId());
            return ps.executeUpdate() > 0;
        }
    }

    public List<Doctor> findAll(Connection conn) throws SQLException {
        String sql = "SELECT doctor_id, user_id, full_name, specialisation FROM Doctor ORDER BY doctor_id";
        List<Doctor> doctors = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                doctors.add(toDoctor(rs));
            }
        }
        return doctors;
    }

    // Returns null if there is no doctor with this id.
    public Doctor findById(Connection conn, int doctorId) throws SQLException {
        String sql = "SELECT doctor_id, user_id, full_name, specialisation FROM Doctor WHERE doctor_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toDoctor(rs) : null;
            }
        }
    }

    // Finds the doctor for a login account (used after a doctor logs in). Returns null if none.
    public Doctor findByUserId(Connection conn, int userId) throws SQLException {
        String sql = "SELECT doctor_id, user_id, full_name, specialisation FROM Doctor WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toDoctor(rs) : null;
            }
        }
    }

    // Turns the current row of the ResultSet into a Doctor object.
    private Doctor toDoctor(ResultSet rs) throws SQLException {
        return new Doctor(
                rs.getInt("doctor_id"),
                rs.getInt("user_id"),
                rs.getString("full_name"),
                rs.getString("specialisation"));
    }
}
