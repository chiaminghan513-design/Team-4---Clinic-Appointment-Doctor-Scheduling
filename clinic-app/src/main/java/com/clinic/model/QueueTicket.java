package com.clinic.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

// One row of the QueueTicket table: a queue number given to a patient at check-in.
public class QueueTicket {

    private int ticketId;
    private int doctorId;
    private int patientId;
    private Integer appointmentId;     // null for a walk-in (Integer, not int, so it can be null)
    private LocalDate queueDate;
    private int queueNumber;           // 1, 2, 3 ... per doctor per day
    private boolean priority;          // true = booked patient on time, called before walk-ins
    private LocalDateTime checkinTime;
    private QueueStatus status;

    public QueueTicket(int ticketId, int doctorId, int patientId, Integer appointmentId, LocalDate queueDate,
                       int queueNumber, boolean priority, LocalDateTime checkinTime, QueueStatus status) {
        this.ticketId = ticketId;
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.appointmentId = appointmentId;
        this.queueDate = queueDate;
        this.queueNumber = queueNumber;
        this.priority = priority;
        this.checkinTime = checkinTime;
        this.status = status;
    }

    public int getTicketId() { return ticketId; }
    public void setTicketId(int ticketId) { this.ticketId = ticketId; }

    public int getDoctorId() { return doctorId; }
    public int getPatientId() { return patientId; }
    public Integer getAppointmentId() { return appointmentId; }
    public LocalDate getQueueDate() { return queueDate; }

    public int getQueueNumber() { return queueNumber; }
    public void setQueueNumber(int queueNumber) { this.queueNumber = queueNumber; }

    public boolean isPriority() { return priority; }
    public LocalDateTime getCheckinTime() { return checkinTime; }

    public QueueStatus getStatus() { return status; }
    public void setStatus(QueueStatus status) { this.status = status; }

    // e.g. "No. 3  BOOKED  checked in 09:05  [WAITING]"
    @Override
    public String toString() {
        String type = priority ? "BOOKED " : "WALK-IN";
        return "No. " + queueNumber + "  " + type + "  checked in "
                + checkinTime.toLocalTime().withSecond(0).withNano(0) + "  [" + status + "]";
    }
}
