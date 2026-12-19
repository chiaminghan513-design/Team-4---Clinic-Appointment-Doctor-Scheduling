package com.clinic.menu;

import com.clinic.model.Appointment;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.service.AppointmentService;
import com.clinic.service.DoctorService;
import com.clinic.service.PatientService;
import com.clinic.service.ScheduleService;
import com.clinic.util.InputHelper;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Patient menu: free slots, booking, my appointments, cancel, rebook (Package A) and profile (Package B).
public class PatientMenu {

    private final int patientId;   // the logged-in patient
    private final AppointmentService appointmentService = new AppointmentService();
    private final ScheduleService scheduleService = new ScheduleService();
    private final DoctorService doctorService = new DoctorService();
    private final PatientService patientService = new PatientService();

    public PatientMenu(int patientId) {
        this.patientId = patientId;
    }

    public void show() {
        showReschedulingWarning();   // rule S1: the patient sees this when they log in

        while (true) {
            System.out.println();
            System.out.println("=== Patient Menu ===");
            System.out.println("1. View free slots");
            System.out.println("2. Book an appointment");
            System.out.println("3. My appointments");
            System.out.println("4. Cancel an appointment");
            System.out.println("5. Rebook an appointment that needs rescheduling");
            System.out.println("6. My profile");
            System.out.println("7. Edit my profile");
            System.out.println("0. Log out");
            int choice = InputHelper.readInt("Choose: ");

            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> viewFreeSlots();
                    case 2 -> book();
                    case 3 -> listMine();
                    case 4 -> cancel();
                    case 5 -> rebook();
                    case 6 -> viewProfile();
                    case 7 -> editProfile();
                    default -> System.out.println("Please choose a number from the menu.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private void showReschedulingWarning() {
        try {
            List<Appointment> list = appointmentService.getNeedsRescheduling(patientId);
            if (!list.isEmpty()) {
                System.out.println();
                System.out.println("*** NOTICE: your doctor is on leave. These appointments need rescheduling: ***");
                for (Appointment a : list) {
                    System.out.println("  " + a);
                }
                System.out.println("Use option 5 to choose a new slot.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // Shows the free slots and returns them (empty if none).
    private List<LocalTime> showFreeSlots(int doctorId, LocalDate date) throws SQLException {
        List<LocalTime> slots = scheduleService.getAvailableSlots(doctorId, date);
        if (slots.isEmpty()) {
            System.out.println("No free slots on " + date + " (the doctor may be on leave or not working that day).");
        } else {
            System.out.println("Free slots on " + date + ": " + slots);
        }
        return slots;
    }

    private void viewFreeSlots() throws SQLException {
        int doctorId = chooseDoctor();
        LocalDate date = InputHelper.readDate("Date");
        showFreeSlots(doctorId, date);
    }

    private void book() throws SQLException {
        int doctorId = chooseDoctor();
        LocalDate date = InputHelper.readDate("Date");
        if (showFreeSlots(doctorId, date).isEmpty()) {
            return;
        }
        LocalTime slot = InputHelper.readTime("Slot");
        Appointment a = appointmentService.book(patientId, doctorId, date, slot);
        System.out.println("Booked: " + a);
    }

    private void listMine() throws SQLException {
        List<Appointment> list = appointmentService.getMyAppointments(patientId);
        if (list.isEmpty()) {
            System.out.println("You have no appointments.");
        }
        for (Appointment a : list) {
            System.out.println(a + "  with " + doctorService.getDoctor(a.getDoctorId()).getFullName());
        }
    }

    private void cancel() throws SQLException {
        listMine();
        int id = InputHelper.readInt("Appointment id to cancel: ");
        appointmentService.cancel(patientId, id);
        System.out.println("Appointment #" + id + " cancelled.");
    }

    private void rebook() throws SQLException {
        List<Appointment> list = appointmentService.getNeedsRescheduling(patientId);
        if (list.isEmpty()) {
            System.out.println("You have no appointments that need rescheduling.");
            return;
        }
        for (Appointment a : list) {
            System.out.println(a);
        }
        int oldId = InputHelper.readInt("Appointment id to rebook: ");
        Appointment old = null;
        for (Appointment a : list) {
            if (a.getAppointmentId() == oldId) {
                old = a;
            }
        }
        if (old == null) {
            System.out.println("Please choose an id from the list.");
            return;
        }
        LocalDate date = InputHelper.readDate("New date");
        if (showFreeSlots(old.getDoctorId(), date).isEmpty()) {
            return;
        }
        LocalTime slot = InputHelper.readTime("New slot");
        Appointment fresh = appointmentService.rebook(patientId, oldId, date, slot);
        System.out.println("Rebooked: " + fresh + " (old appointment #" + oldId + " cancelled)");
    }

    private void viewProfile() throws SQLException {
        Patient p = patientService.getPatient(patientId);
        System.out.println("Name:  " + p.getFullName());
        System.out.println("Phone: " + p.getPhone());
    }

    private void editProfile() throws SQLException {
        String name = InputHelper.readRequiredText("New full name: ");
        String phone = InputHelper.readRequiredText("New phone (e.g. 012-3456789): ");
        patientService.updateProfile(patientId, name, phone);
        System.out.println("Profile updated.");
    }

    private int chooseDoctor() throws SQLException {
        for (Doctor d : doctorService.getAllDoctors()) {
            System.out.println(d);
        }
        int id = InputHelper.readInt("Doctor id: ");
        if (doctorService.getDoctor(id) == null) {
            throw new IllegalArgumentException("Doctor #" + id + " was not found.");
        }
        return id;
    }
}
