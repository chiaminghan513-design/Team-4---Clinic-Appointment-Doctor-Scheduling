package com.clinic.dao;

import com.clinic.model.Patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Reads and writes the Patient table. Only SQL lives here; rules go in PatientService.
public class PatientDao {

    private static final String COLUMNS = "patient_id, user_id, full_name, phone";

    // Adds a patient and returns the new patient_id.
    public int insert(Connection conn, Patient patient) throws SQLException {
        String sql = "INSERT INTO Patient (user_id, full_name, phone) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, patient.getUserId());
            ps.setString(2, patient.getFullName());
            ps.setString(3, patient.getPhone());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // Changes a patient's name and phone. Returns true if the patient was found.
    public boolean update(Connection conn, Patient patient) throws SQLException {
        String sql = "UPDATE Patient SET full_name = ?, phone = ? WHERE patient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, patient.getFullName());
            ps.setString(2, patient.getPhone());
            ps.setInt(3, patient.getPatientId());
            return ps.executeUpdate() > 0;
        }
    }

    public List<Patient> findAll(Connection conn) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Patient ORDER BY patient_id";
        List<Patient> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(toPatient(rs));
            }
        }
        return list;
    }

    // Returns null if there is no patient with this id.
    public Patient findById(Connection conn, int patientId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Patient WHERE patient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toPatient(rs) : null;
            }
        }
    }

    private Patient toPatient(ResultSet rs) throws SQLException {
        return new Patient(
                rs.getInt("patient_id"),
                rs.getInt("user_id"),
                rs.getString("full_name"),
                rs.getString("phone"));
    }
}
