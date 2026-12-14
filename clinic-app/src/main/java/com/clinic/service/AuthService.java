package com.clinic.service;

import com.clinic.dao.AppUserDao;
import com.clinic.dao.PatientLookupDao;
import com.clinic.model.AppUser;
import com.clinic.util.DbConnection;
import com.clinic.util.PasswordUtil;

import java.sql.Connection;
import java.sql.SQLException;

// Login for every role.
public class AuthService {

    private final AppUserDao appUserDao = new AppUserDao();
    private final PatientLookupDao patientLookupDao = new PatientLookupDao();

    // Returns the logged-in user, or throws a clear message if the login is wrong.
    // The message does not say WHICH part was wrong, so nobody can guess usernames.
    public AppUser login(String username, String password) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            AppUser user = appUserDao.findByLogin(conn, username, PasswordUtil.hash(password));
            if (user == null) {
                throw new IllegalArgumentException("Wrong username or password.");
            }
            return user;
        }
    }

    // The patient_id that belongs to a PATIENT login.
    public int getPatientId(AppUser user) throws SQLException {
        try (Connection conn = DbConnection.getConnection()) {
            int patientId = patientLookupDao.findPatientIdByUserId(conn, user.getUserId());
            if (patientId == -1) {
                throw new IllegalArgumentException("No patient record found for this account.");
            }
            return patientId;
        }
    }
}
