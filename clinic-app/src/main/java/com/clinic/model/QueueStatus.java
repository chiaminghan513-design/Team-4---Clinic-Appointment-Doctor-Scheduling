package com.clinic.model;

// The only allowed values for QueueTicket.status. The names match the ENUM column in the database.
public enum QueueStatus {
    WAITING,   // checked in, waiting to be called
    CALLED,    // the doctor is seeing this patient now
    DONE       // finished
}
