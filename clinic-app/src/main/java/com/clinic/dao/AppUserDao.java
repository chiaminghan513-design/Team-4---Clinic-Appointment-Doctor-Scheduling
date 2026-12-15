package com.clinic.dao;

import com.clinic.model.AppUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Reads and writes the AppUser (login) table. Shared by both team members.
public class AppUserDao {

    // Adds a login account and returns the new user_id.
    public int insert(Connection conn, String username, String passwordHash, String role) throws SQLException {
        String sql = "INSERT INTO AppUser (username, password_hash, role) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, role);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // True if this username is already taken.
    public boolean usernameExists(Connection conn, String username) throws SQLException {
        String sql = "SELECT COUNT(*) FROM AppUser WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // Login check: returns the user only if BOTH the username and the password hash match.
    // Returns null otherwise. We compare hashes, never plain passwords.
    public AppUser findByLogin(Connection conn, String username, String passwordHash) throws SQLException {
        String sql = "SELECT user_id, username, role FROM AppUser WHERE username = ? AND password_hash = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new AppUser(rs.getInt("user_id"), rs.getString("username"), rs.getString("role"));
                }
                return null;
            }
        }
    }
}
