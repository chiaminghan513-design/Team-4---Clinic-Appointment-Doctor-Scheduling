package com.clinic.model;

// One row of the Doctor table.
// Fields are private (encapsulation): other classes use the getters and setters.
public class Doctor {

    private int doctorId;
    private int userId;            // links to the doctor's login in AppUser
    private String fullName;
    private String specialisation;

    public Doctor(int doctorId, int userId, String fullName, String specialisation) {
        this.doctorId = doctorId;
        this.userId = userId;
        this.fullName = fullName;
        this.specialisation = specialisation;
    }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getSpecialisation() { return specialisation; }
    public void setSpecialisation(String specialisation) { this.specialisation = specialisation; }

    // Used when a doctor is printed in a menu, e.g. "1. Dr Tan Wei Ming (General Practice)"
    @Override
    public String toString() {
        return doctorId + ". " + fullName + " (" + specialisation + ")";
    }
}
