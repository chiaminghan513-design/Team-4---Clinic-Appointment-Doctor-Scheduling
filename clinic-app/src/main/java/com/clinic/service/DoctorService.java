package com.clinic.service;

import com.clinic.dao.AppUserDao;
import com.clinic.dao.DoctorDao;
import com.clinic.model.Doctor;
import com.clinic.util.DbConnection;
import com.clinic.util.PasswordUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// Business rules for doctors. Menus call this class; they never call the DAOs directly,
// so every menu follows the same rules.
public class DoctorService {

    private final AppUserDao appUserDao = new AppUserDao();
    private final DoctorDao doctorDao = new DoctorDao();

    // Admin adds a new doctor: creates the login (AppUser) AND the Doctor row.
    // Both inserts run in ONE transaction: if the second fails, the first is undone,
    // so we never end up with a login that has no doctor.
    // Throws IllegalArgumentException with a clear message if the input is not valid.
    public Doctor addDoctor(String username, String password, String fullName, String specialisation)
            throws SQLException {

        // 1. Check the input before touching the database
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Doctor name cannot be empty.");
        }

        try (Connection conn = DbConnection.getConnection()) {
            if (appUserDao.usernameExists(conn, username)) {
                throw new IllegalArgumentException("Username '" + username + "' is already taken.");
            }

            // 2. Start the transaction: nothing is saved until commit()
            conn.setAutoCommit(false);
            try {
                int userId = appUserDao.insert(conn, username, PasswordUtil.hash(password), "DOCTOR");

                Doctor doctor = new Doctor(0, userId, fullName, specialisation);
                int doctorId = doctorDao.insert(conn, doctor);
                doctor.setDoctorId(doctorId);

                // 3. Both inserts worked: save them together
                conn.commit();
                return doctor;
            } catch (SQLException e) {
                // Something failed: undo everything from this transaction
                conn.rollback();
                throw e;
            }
        }
    }

    // Admin edits a doctor's name and specialisation.
    public void updateDoctor(int doctorId, String fullName, String specialisation) throws SQLException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Doctor name cannot be empty.");
        }
        try (Connection conn = DbConnection.getConnection()) {
            Doctor doctor = doctorDao.findById(conn, doctorId);
            if (doctor == null) {
                throw new IllegalArgumentException("Doctor #" + doctorId + " was not found.");
            }
            doctor.setFullName(fullName);
            doctor.setSpecialisation(specialisation);
            doctorDao.update(conn, doctor);
        }
    }

    public List<Doctor> getAllDoctors() throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return doctorDao.findAll(conn);
        }
    }

    // Returns null if not found.
    public Doctor getDoctor(int doctorId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return doctorDao.findById(conn, doctorId);
        }
    }

    // Used after a doctor logs in, to find their Doctor record. Returns null if none.
    public Doctor getDoctorForUser(int userId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return doctorDao.findByUserId(conn, userId);
        }
    }
}
