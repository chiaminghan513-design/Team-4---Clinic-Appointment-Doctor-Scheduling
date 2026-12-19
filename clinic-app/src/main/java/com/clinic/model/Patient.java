package com.clinic.model;

// One row of the Patient table. All patient data in this project is fictional.
public class Patient {

    private int patientId;
    private int userId;        // links to the patient's login in AppUser
    private String fullName;
    private String phone;

    public Patient(int patientId, int userId, String fullName, String phone) {
        this.patientId = patientId;
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
    }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    // e.g. "1. Alice Ng (012-0000001)"
    @Override
    public String toString() {
        return patientId + ". " + fullName + " (" + phone + ")";
    }
}
