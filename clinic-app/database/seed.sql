-- Sample data for clinic_db. All names and phone numbers are fictional.
-- Run schema.sql first, then this file.
--
-- Test logins (passwords are stored as SHA-256 hex, the same way the Java code hashes them):
--   admin                         / admin123
--   drtan, drlim, drkumar, drwong, drsiti / doctor123
--   alice, ben, chloe             / patient123

USE clinic_db;

INSERT INTO AppUser (user_id, username, password_hash, role) VALUES
(1,  'admin',   '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN'),
(2,  'drtan',   'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(3,  'drlim',   'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(4,  'drkumar', 'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(5,  'drwong',  'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(6,  'drsiti',  'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'DOCTOR'),
(7,  'alice',   'd4587ea9ead060c13fd994f21ecfa7926272a78854a2c20136b10a3c9e53e71e', 'PATIENT'),
(8,  'ben',     'd4587ea9ead060c13fd994f21ecfa7926272a78854a2c20136b10a3c9e53e71e', 'PATIENT'),
(9,  'chloe',   'd4587ea9ead060c13fd994f21ecfa7926272a78854a2c20136b10a3c9e53e71e', 'PATIENT');

INSERT INTO Doctor (doctor_id, user_id, full_name, specialisation) VALUES
(1, 2, 'Dr Tan Wei Ming',   'General Practice'),
(2, 3, 'Dr Lim Mei Ling',   'General Practice'),
(3, 4, 'Dr Kumar Rajan',    'Paediatrics'),
(4, 5, 'Dr Wong Kar Hoe',   'General Practice'),
(5, 6, 'Dr Siti Aminah',    'Women''s Health');

-- Weekly hours (each shift is split into 20-minute slots by the Java code)
INSERT INTO DoctorSchedule (doctor_id, day_of_week, start_time, end_time) VALUES
(1, 'MONDAY',    '09:00', '13:00'),
(1, 'WEDNESDAY', '09:00', '13:00'),
(1, 'FRIDAY',    '14:00', '17:00'),
(2, 'MONDAY',    '14:00', '18:00'),
(2, 'TUESDAY',   '09:00', '13:00'),
(2, 'WEDNESDAY', '09:00', '12:00'),
(3, 'TUESDAY',   '10:00', '16:00'),
(3, 'THURSDAY',  '10:00', '16:00'),
(4, 'MONDAY',    '09:00', '12:00'),
(4, 'THURSDAY',  '14:00', '18:00'),
(4, 'SATURDAY',  '09:00', '12:00'),
(5, 'WEDNESDAY', '14:00', '18:00'),
(5, 'FRIDAY',    '09:00', '13:00');

INSERT INTO Patient (patient_id, user_id, full_name, phone) VALUES
(1, 7, 'Alice Ng',     '012-0000001'),
(2, 8, 'Ben Chong',    '012-0000002'),
(3, 9, 'Chloe Rahman', '012-0000003');

-- Dr Lim is on leave on Wednesday 23 Dec 2026
INSERT INTO DoctorLeave (doctor_id, leave_date, reason) VALUES
(2, '2026-12-23', 'Annual leave');

-- 21 Dec 2026 is a Monday, 22 Dec a Tuesday
INSERT INTO Appointment (doctor_id, patient_id, appointment_date, slot_time, status) VALUES
(1, 1, '2026-12-21', '09:00', 'BOOKED'),
(1, 2, '2026-12-21', '09:20', 'BOOKED'),
(3, 3, '2026-12-22', '10:40', 'BOOKED'),
(2, 1, '2026-12-22', '09:00', 'CANCELLED');
