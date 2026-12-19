# Clinic Appointment & Doctor Scheduling (BJV309 · T01)

A menu-driven Java console application for a family clinic with five doctors.
The admin sets each doctor's weekly working hours, the system splits them into
20-minute slots, and patients book, cancel and rebook appointments. Doctors take
leave, and on the day patients check in and get a queue number for their doctor.

Team 4: Ming Han, Hoi Yat

## Technology

- Java 25, Maven
- MySQL 8 (we used MySQL from Laragon), accessed through JDBC with `PreparedStatement` only
- Passwords are stored as SHA-256 hashes, never as plain text

## How to run

1. Start MySQL.
2. Create the database by running the two scripts in `clinic-app/database/`, in this order:
   ```
   mysql -u root < clinic-app/database/schema.sql
   mysql -u root < clinic-app/database/seed.sql
   ```
   (`schema.sql` drops and recreates `clinic_db`, so it can be run again at any time.)
3. If your MySQL settings are different, change them in
   `clinic-app/src/main/resources/db.properties`:
   ```
   db.url=jdbc:mysql://localhost:3306/clinic_db
   db.user=root
   db.password=
   ```
4. From the `clinic-app` folder, run the app with one command:
   ```
   mvn compile exec:java
   ```
   Or open `clinic-app` in IntelliJ and run `com.clinic.Main`.

### Test logins (from seed.sql, all data is fictional)

| Role    | Username                                   | Password   |
|---------|--------------------------------------------|------------|
| Admin   | admin                                      | admin123   |
| Doctor  | drtan, drlim, drkumar, drwong, drsiti      | doctor123  |
| Patient | alice, ben, chloe                          | patient123 |

## Project structure

```
clinic-app/
  database/            schema.sql, seed.sql
  src/main/java/com/clinic/
    model/             one class per table row (Doctor, Appointment, ...)
    dao/               SQL only, one class per table
    service/           business rules (Signature Rules S1 and S2) and transactions
    menu/              console menus for each role (input and output only)
    util/              DbConnection, PasswordUtil, InputHelper
    Main.java
```

## Signature Rules

- **S1 Schedule & leave** (`ScheduleService`, `AppointmentService`): slots are generated only
  inside working hours, one booked appointment per slot (also enforced by a UNIQUE key),
  no booking on a leave day, adding leave changes that day's appointments to
  NEEDS_RESCHEDULING in one transaction, and the patient sees a notice at login and can rebook
  (new booking + cancel old one in one transaction).
- **S2 Queue numbers** (`QueueService`): the admin checks patients in at the counter. Each doctor
  has a separate queue per day, starting from 1 (next number = highest number today + 1, so a number
  is never given twice; also enforced by a UNIQUE key on doctor + date + number). A booked patient who
  checks in no later than 10 minutes after their slot time is marked priority and called before any
  walk-in; a later booked patient joins as a walk-in. Checking in a booked patient changes the
  appointment to CHECKED_IN and adds the queue ticket in one transaction. The doctor calls the next
  patient from their own queue: in one transaction the current patient becomes DONE (their
  appointment COMPLETED) and the next one CALLED.

## Who built what

| Feature | Member |
|---------|--------|
| Model and DAO classes for Doctor, DoctorSchedule, DoctorLeave, Appointment | Ming Han |
| DoctorService: add, edit and list doctors (login + doctor in one transaction) | Ming Han |
| ScheduleService: weekly hours, 20-minute slots, free slots, leave (S1) | Ming Han |
| AppointmentService: book, view, cancel, rebook (S1) | Ming Han |
| Admin menu: doctors, weekly hours, leave | Ming Han |
| Patient menu: free slots, book, my appointments, cancel, Needs Rescheduling notice, rebook | Ming Han |
| Login (AuthService) and main menu routing by role | Ming Han |
| Patient, QueueTicket, patient sign-up and profile | Ming Han |
| Counter check-in and queue numbers (S2) | Ming Han |
| Doctor menu | Ming Han |
| Database schema and seed data, Maven setup, DbConnection, password hashing, README, testing | Shared |

## AI declaration (AI Level 2)

| Feature | Tool | What we asked |
|---------|------|---------------|
| Maven project setup, DbConnection, schema.sql and seed.sql | Claude (Anthropic) | Set up a Maven project with MySQL and write a connection class that reads settings from a properties file |
| Package A models and DAOs | Claude (Anthropic) | Write simple model and DAO classes for Doctor, DoctorSchedule, DoctorLeave and Appointment using PreparedStatement |
| DoctorService, ScheduleService, AppointmentService | Claude (Anthropic) | Write the services for adding doctors, 20-minute slots, leave (rule S1), booking, cancelling and rebooking, using transactions |
| Login, Admin menu, Patient menu | Claude (Anthropic) | Write the login, main menu and the Admin and Patient menus that call the services, with clear error messages |
| Package B: Patient, QueueTicket, QueueService (rule S2), Doctor menu, check-in, sign-up and profile | Claude (Anthropic) | Write patient sign-up and profile, counter check-in and daily queue numbers (rule S2) in one transaction, and the Doctor menu, keeping the code simple |

All AI-generated code was reviewed, tested and is understood by the member who submitted it.
