package com.clinic.menu;

import com.clinic.model.Doctor;
import com.clinic.model.DoctorLeave;
import com.clinic.model.DoctorSchedule;
import com.clinic.model.Patient;
import com.clinic.model.QueueTicket;
import com.clinic.service.DoctorService;
import com.clinic.service.PatientService;
import com.clinic.service.QueueService;
import com.clinic.service.ScheduleService;
import com.clinic.util.InputHelper;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

// Admin menu: doctors, weekly working hours and leave (Package A), counter check-in (Package B).
// The menu only reads input and prints results; every rule is checked in the service classes.
public class AdminMenu {

    private final DoctorService doctorService = new DoctorService();
    private final ScheduleService scheduleService = new ScheduleService();
    private final PatientService patientService = new PatientService();
    private final QueueService queueService = new QueueService();

    public void show() {
        while (true) {
            System.out.println();
            System.out.println("=== Admin Menu ===");
            System.out.println("1. List doctors");
            System.out.println("2. Add doctor");
            System.out.println("3. Edit doctor");
            System.out.println("4. View a doctor's weekly hours");
            System.out.println("5. Set working hours for a day");
            System.out.println("6. Remove a working day");
            System.out.println("7. Add leave");
            System.out.println("8. View a doctor's leave");
            System.out.println("9. Check in a booked patient");
            System.out.println("10. Check in a walk-in patient");
            System.out.println("11. View a doctor's queue today");
            System.out.println("0. Log out");
            int choice = InputHelper.readInt("Choose: ");

            if (choice == 0) {
                return;
            }
            // One try/catch for every option: a broken rule shows its message, never a stack trace
            try {
                switch (choice) {
                    case 1 -> listDoctors();
                    case 2 -> addDoctor();
                    case 3 -> editDoctor();
                    case 4 -> viewHours();
                    case 5 -> setHours();
                    case 6 -> removeDay();
                    case 7 -> addLeave();
                    case 8 -> viewLeave();
                    case 9 -> checkInBooked();
                    case 10 -> checkInWalkIn();
                    case 11 -> viewQueue();
                    default -> System.out.println("Please choose a number from the menu.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private void listDoctors() throws SQLException {
        for (Doctor d : doctorService.getAllDoctors()) {
            System.out.println(d);
        }
    }

    private void addDoctor() throws SQLException {
        String name = InputHelper.readRequiredText("Full name: ");
        String spec = InputHelper.readText("Specialisation: ");
        String username = InputHelper.readRequiredText("Login username: ");
        String password = InputHelper.readRequiredText("Login password (min 6 characters): ");
        Doctor d = doctorService.addDoctor(username, password, name, spec);
        System.out.println("Added: " + d);
    }

    private void editDoctor() throws SQLException {
        int id = chooseDoctor();   // checks the id first, so we don't ask for a name for nothing
        String name = InputHelper.readRequiredText("New full name: ");
        String spec = InputHelper.readText("New specialisation: ");
        doctorService.updateDoctor(id, name, spec);
        System.out.println("Doctor updated.");
    }

    private void viewHours() throws SQLException {
        int id = chooseDoctor();
        List<DoctorSchedule> week = scheduleService.getWeeklySchedule(id);
        if (week.isEmpty()) {
            System.out.println("No working hours set.");
        }
        for (DoctorSchedule s : week) {
            System.out.println(s);
        }
    }

    private void setHours() throws SQLException {
        int id = chooseDoctor();
        DayOfWeek day = readDay();
        LocalTime start = InputHelper.readTime("Start time");
        LocalTime end = InputHelper.readTime("End time");
        int affected = scheduleService.setWorkingHours(id, day, start, end);
        System.out.println("Saved: " + day + " " + start + " - " + end + " ("
                + scheduleService.splitIntoSlots(start, end).size() + " slots of 20 minutes). "
                + affected + " appointment(s) changed to NEEDS_RESCHEDULING.");
    }

    private void removeDay() throws SQLException {
        int id = chooseDoctor();
        DayOfWeek day = readDay();
        int affected = scheduleService.removeWorkingDay(id, day);
        System.out.println(day + " removed. " + affected + " appointment(s) changed to NEEDS_RESCHEDULING.");
    }

    private void addLeave() throws SQLException {
        int id = chooseDoctor();
        LocalDate date = InputHelper.readDate("Leave date");
        String reason = InputHelper.readText("Reason: ");
        int affected = scheduleService.addLeave(id, date, reason);
        System.out.println("Leave added. " + affected + " appointment(s) changed to NEEDS_RESCHEDULING.");
    }

    private void viewLeave() throws SQLException {
        int id = chooseDoctor();
        List<DoctorLeave> leave = scheduleService.getLeave(id);
        if (leave.isEmpty()) {
            System.out.println("No leave days.");
        }
        for (DoctorLeave l : leave) {
            System.out.println(l);
        }
    }

    // ---------- Counter check-in (rule S2) ----------

    private void checkInBooked() throws SQLException {
        int id = InputHelper.readInt("Appointment id: ");
        QueueTicket t = queueService.checkInBooked(id, LocalDateTime.now());
        printTicket(t);
    }

    private void checkInWalkIn() throws SQLException {
        for (Patient p : patientService.getAllPatients()) {
            System.out.println(p);
        }
        int patientId = InputHelper.readInt("Patient id: ");
        int doctorId = chooseDoctor();
        QueueTicket t = queueService.checkInWalkIn(patientId, doctorId, LocalDateTime.now());
        printTicket(t);
    }

    private void printTicket(QueueTicket t) {
        System.out.println("Checked in. Queue number: " + t.getQueueNumber());
        if (t.isPriority()) {
            System.out.println("On time for the appointment, so this patient is called before walk-ins.");
        } else if (t.getAppointmentId() != null) {
            System.out.println("More than " + QueueService.LATE_LIMIT_MINUTES
                    + " minutes late, so this patient joins the queue as a walk-in.");
        }
    }

    private void viewQueue() throws SQLException {
        int doctorId = chooseDoctor();
        List<QueueTicket> queue = queueService.getQueue(doctorId, LocalDate.now());
        if (queue.isEmpty()) {
            System.out.println("Nobody has checked in yet today.");
        }
        for (QueueTicket t : queue) {
            System.out.println(t);
        }
    }

    // Shows the doctors and asks for an id that exists.
    private int chooseDoctor() throws SQLException {
        listDoctors();
        int id = InputHelper.readInt("Doctor id: ");
        if (doctorService.getDoctor(id) == null) {
            throw new IllegalArgumentException("Doctor #" + id + " was not found.");
        }
        return id;
    }

    // Asks for a day 1-7 and turns it into a DayOfWeek (1 = MONDAY ... 7 = SUNDAY).
    private DayOfWeek readDay() {
        while (true) {
            int n = InputHelper.readInt("Day (1=Mon 2=Tue 3=Wed 4=Thu 5=Fri 6=Sat 7=Sun): ");
            if (n >= 1 && n <= 7) {
                return DayOfWeek.of(n);
            }
            System.out.println("Please enter 1 to 7.");
        }
    }
}
