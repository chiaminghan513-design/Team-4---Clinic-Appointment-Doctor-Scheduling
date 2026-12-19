package com.clinic.menu;

import com.clinic.model.Appointment;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.model.QueueTicket;
import com.clinic.service.PatientService;
import com.clinic.service.QueueService;
import com.clinic.util.InputHelper;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

// Doctor menu: today's appointments, today's queue, call the next patient.
public class DoctorMenu {

    private final Doctor doctor;   // the logged-in doctor
    private final QueueService queueService = new QueueService();
    private final PatientService patientService = new PatientService();

    public DoctorMenu(Doctor doctor) {
        this.doctor = doctor;
    }

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("=== Doctor Menu (" + doctor.getFullName() + ") ===");
            System.out.println("1. Today's appointments");
            System.out.println("2. Today's queue");
            System.out.println("3. Call next patient");
            System.out.println("0. Log out");
            int choice = InputHelper.readInt("Choose: ");

            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> listAppointments();
                    case 2 -> listQueue();
                    case 3 -> callNext();
                    default -> System.out.println("Please choose a number from the menu.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private void listAppointments() throws SQLException {
        LocalDate today = LocalDate.now();
        List<Appointment> list = queueService.getAppointments(doctor.getDoctorId(), today);
        if (list.isEmpty()) {
            System.out.println("No appointments today (" + today + ").");
        }
        for (Appointment a : list) {
            System.out.println(a + "  " + patientName(a.getPatientId()));
        }
    }

    private void listQueue() throws SQLException {
        List<QueueTicket> queue = queueService.getQueue(doctor.getDoctorId(), LocalDate.now());
        if (queue.isEmpty()) {
            System.out.println("Nobody has checked in yet today.");
        }
        for (QueueTicket t : queue) {
            System.out.println(t + "  " + patientName(t.getPatientId()));
        }
    }

    private void callNext() throws SQLException {
        QueueTicket next = queueService.callNext(doctor.getDoctorId(), LocalDate.now());
        if (next == null) {
            System.out.println("Nobody is waiting.");
        } else {
            System.out.println("Calling number " + next.getQueueNumber() + ": " + patientName(next.getPatientId()));
        }
    }

    private String patientName(int patientId) throws SQLException {
        Patient p = patientService.getPatient(patientId);
        return p == null ? "(unknown patient)" : p.getFullName();
    }
}
