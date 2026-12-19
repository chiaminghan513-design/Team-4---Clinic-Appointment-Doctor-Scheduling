package com.clinic.menu;

import com.clinic.model.AppUser;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.service.AuthService;
import com.clinic.service.DoctorService;
import com.clinic.service.PatientService;
import com.clinic.util.InputHelper;

import java.sql.SQLException;

// First screen: log in, then go to the menu for the user's role.
public class MainMenu {

    private final AuthService authService = new AuthService();
    private final DoctorService doctorService = new DoctorService();
    private final PatientService patientService = new PatientService();

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("=== Family Clinic ===");
            System.out.println("1. Log in");
            System.out.println("2. Patient sign-up");
            System.out.println("0. Exit");
            int choice = InputHelper.readInt("Choose: ");

            switch (choice) {
                case 1 -> login();
                case 2 -> signUp();
                case 0 -> {
                    System.out.println("Goodbye.");
                    return;
                }
                default -> System.out.println("Please choose a number from the menu.");
            }
        }
    }

    private void login() {
        String username = InputHelper.readRequiredText("Username: ");
        String password = InputHelper.readRequiredText("Password: ");
        try {
            AppUser user = authService.login(username, password);
            System.out.println("Welcome, " + user.getUsername() + ".");

            // Send the user to the menu for their role
            switch (user.getRole()) {
                case "ADMIN" -> new AdminMenu().show();
                case "PATIENT" -> new PatientMenu(authService.getPatientId(user)).show();
                case "DOCTOR" -> openDoctorMenu(user);
                default -> System.out.println("Unknown role: " + user.getRole());
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void openDoctorMenu(AppUser user) throws SQLException {
        Doctor doctor = doctorService.getDoctorForUser(user.getUserId());
        if (doctor == null) {
            System.out.println("No doctor record found for this account.");
            return;
        }
        new DoctorMenu(doctor).show();
    }

    // A new patient creates their own login and patient record.
    private void signUp() {
        String name = InputHelper.readRequiredText("Full name: ");
        String phone = InputHelper.readRequiredText("Phone (e.g. 012-3456789): ");
        String username = InputHelper.readRequiredText("Choose a username: ");
        String password = InputHelper.readRequiredText("Choose a password (min 6 characters): ");
        try {
            Patient p = patientService.register(username, password, name, phone);
            System.out.println("Account created for " + p.getFullName() + ". You can log in now.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }
}
