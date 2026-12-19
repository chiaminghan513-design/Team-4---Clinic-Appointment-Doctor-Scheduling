-- Clinic Appointment & Doctor Scheduling (BJV309 T01)
-- MySQL schema. Run this whole file once to (re)create the database.

DROP DATABASE IF EXISTS clinic_db;
CREATE DATABASE clinic_db;
USE clinic_db;

-- Login accounts for every user (patient, admin, doctor)
CREATE TABLE AppUser (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,          -- never store plain passwords
    role          ENUM('PATIENT', 'ADMIN', 'DOCTOR') NOT NULL
);

-- Doctor details, linked to one login account
CREATE TABLE Doctor (
    doctor_id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id        INT          NOT NULL UNIQUE,
    full_name      VARCHAR(100) NOT NULL,
    specialisation VARCHAR(100),
    FOREIGN KEY (user_id) REFERENCES AppUser(user_id)
);

-- Weekly working hours: one row per doctor per working day
CREATE TABLE DoctorSchedule (
    schedule_id INT AUTO_INCREMENT PRIMARY KEY,
    doctor_id   INT NOT NULL,
    day_of_week ENUM('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY') NOT NULL,
    start_time  TIME NOT NULL,
    end_time    TIME NOT NULL,
    FOREIGN KEY (doctor_id) REFERENCES Doctor(doctor_id),
    UNIQUE (doctor_id, day_of_week)                -- one shift per doctor per day
);

-- Leave days: the doctor cannot be booked on these dates
CREATE TABLE DoctorLeave (
    leave_id   INT AUTO_INCREMENT PRIMARY KEY,
    doctor_id  INT  NOT NULL,
    leave_date DATE NOT NULL,
    reason     VARCHAR(200),
    FOREIGN KEY (doctor_id) REFERENCES Doctor(doctor_id),
    UNIQUE (doctor_id, leave_date)                 -- same leave day cannot be added twice
);

-- Patient details, linked to one login account (fictional data only)
CREATE TABLE Patient (
    patient_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id    INT          NOT NULL UNIQUE,
    full_name  VARCHAR(100) NOT NULL,
    phone      VARCHAR(20),
    FOREIGN KEY (user_id) REFERENCES AppUser(user_id)
);

-- Booked 20-minute slots
CREATE TABLE Appointment (
    appointment_id   INT AUTO_INCREMENT PRIMARY KEY,
    doctor_id        INT  NOT NULL,
    patient_id       INT  NOT NULL,
    appointment_date DATE NOT NULL,
    slot_time        TIME NOT NULL,                -- start time of the 20-minute slot
    status           ENUM('BOOKED', 'CANCELLED', 'NEEDS_RESCHEDULING', 'CHECKED_IN', 'COMPLETED') NOT NULL DEFAULT 'BOOKED',
    -- 1 when BOOKED or CHECKED_IN, otherwise NULL. MySQL lets NULLs repeat in a UNIQUE key,
    -- so a cancelled slot can be booked again, but two active rows cannot share a slot.
    active_flag      TINYINT AS (IF(status IN ('BOOKED', 'CHECKED_IN'), 1, NULL)) STORED,
    FOREIGN KEY (doctor_id)  REFERENCES Doctor(doctor_id),
    FOREIGN KEY (patient_id) REFERENCES Patient(patient_id),
    UNIQUE (doctor_id, appointment_date, slot_time, active_flag) -- one active appointment per slot
);

-- Daily queue numbers per doctor (start from 1 every day)
CREATE TABLE QueueTicket (
    ticket_id      INT AUTO_INCREMENT PRIMARY KEY,
    doctor_id      INT     NOT NULL,
    patient_id     INT     NOT NULL,
    appointment_id INT     NULL,                   -- NULL for walk-in patients
    queue_date     DATE    NOT NULL,
    queue_number   INT     NOT NULL,
    is_priority    BOOLEAN NOT NULL DEFAULT FALSE, -- TRUE = booked patient on time, called before walk-ins
    checkin_time   DATETIME NOT NULL,
    status         ENUM('WAITING', 'CALLED', 'DONE') NOT NULL DEFAULT 'WAITING',
    FOREIGN KEY (doctor_id)      REFERENCES Doctor(doctor_id),
    FOREIGN KEY (patient_id)     REFERENCES Patient(patient_id),
    FOREIGN KEY (appointment_id) REFERENCES Appointment(appointment_id),
    UNIQUE (doctor_id, queue_date, queue_number)   -- a queue number is never given twice
);
