package com.clinic.model;

// One row of the AppUser table: a login account.
// The password hash is not kept here, so it is never passed around the program after login.
public class AppUser {

    private int userId;
    private String username;
    private String role;   // "PATIENT", "ADMIN" or "DOCTOR"

    public AppUser(int userId, String username, String role) {
        this.userId = userId;
        this.username = username;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getRole() { return role; }

    @Override
    public String toString() {
        return username + " (" + role + ")";
    }
}
