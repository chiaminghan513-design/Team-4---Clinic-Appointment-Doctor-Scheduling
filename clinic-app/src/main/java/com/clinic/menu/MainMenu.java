package com.clinic.menu;

import com.clinic.model.AppUser;
import com.clinic.service.AuthService;
import com.clinic.util.InputHelper;

import java.sql.SQLException;

// First screen: log in, then go to the menu for the user's role.
public class MainMenu {

    private final AuthService authService = new AuthService();

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("=== Family Clinic ===");
            System.out.println("1. Log in");
            // Hoi Yat: add "Patient sign-up" here
            System.out.println("0. Exit");
            int choice = InputHelper.readInt("Choose: ");

            switch (choice) {
                case 1 -> login();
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
                case "DOCTOR" -> System.out.println("Doctor menu is not built yet."); // Hoi Yat: open DoctorMenu here
                default -> System.out.println("Unknown role: " + user.getRole());
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }
}
