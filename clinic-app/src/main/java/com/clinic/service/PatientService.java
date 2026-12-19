package com.clinic.service;

import com.clinic.dao.AppUserDao;
import com.clinic.dao.PatientDao;
import com.clinic.model.Patient;
import com.clinic.util.DbConnection;
import com.clinic.util.PasswordUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// Patient sign-up and profile.
public class PatientService {

    private final AppUserDao appUserDao = new AppUserDao();
    private final PatientDao patientDao = new PatientDao();

    // A new patient signs up: creates the login (AppUser) AND the Patient row.
    // Both inserts run in ONE transaction, so we never end up with a login that has no patient.
    public Patient register(String username, String password, String fullName, String phone)
            throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        checkProfile(fullName, phone);

        try (Connection conn = DbConnection.getConnection()) {
            if (appUserDao.usernameExists(conn, username)) {
                throw new IllegalArgumentException("Username '" + username + "' is already taken.");
            }

            conn.setAutoCommit(false);
            try {
                int userId = appUserDao.insert(conn, username, PasswordUtil.hash(password), "PATIENT");
                Patient patient = new Patient(0, userId, fullName, phone);
                patient.setPatientId(patientDao.insert(conn, patient));
                conn.commit();
                return patient;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Returns null if not found.
    public Patient getPatient(int patientId) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return patientDao.findById(conn, patientId);
        }
    }

    public List<Patient> getAllPatients() throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            return patientDao.findAll(conn);
        }
    }

    // A patient changes their own name and phone number.
    public void updateProfile(int patientId, String fullName, String phone) throws SQLException {
        checkProfile(fullName, phone);
        try (Connection conn = DbConnection.getConnection()) {
            Patient patient = patientDao.findById(conn, patientId);
            if (patient == null) {
                throw new IllegalArgumentException("Patient #" + patientId + " was not found.");
            }
            patient.setFullName(fullName);
            patient.setPhone(phone);
            patientDao.update(conn, patient);
        }
    }

    // Name is required. Phone is digits and dashes only, e.g. 012-3456789.
    private void checkProfile(String fullName, String phone) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        if (phone == null || !phone.matches("[0-9-]{7,20}")) {
            throw new IllegalArgumentException("Phone must be 7 to 20 digits or dashes, e.g. 012-3456789.");
        }
    }
}
