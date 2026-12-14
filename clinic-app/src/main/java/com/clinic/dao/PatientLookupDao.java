package com.clinic.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Small read-only lookup on the Patient table, needed by login and the booking menu.
// The Patient table itself (sign-up, profile, PatientDao) is Hoi Yat's part.
public class PatientLookupDao {

    // The patient_id for a login account, or -1 if this user has no patient record.
    public int findPatientIdByUserId(Connection conn, int userId) throws SQLException {
        String sql = "SELECT patient_id FROM Patient WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("patient_id") : -1;
            }
        }
    }
}
