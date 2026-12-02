package model;

import exception.InvalidIncidentException;

// Tracks the lifecycle stages of an incident
public enum IncidentStatus {
    PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;

    // Converts text (like "in progress") into a valid IncidentStatus enum
    public static IncidentStatus fromString(String text) throws InvalidIncidentException {
        if (text == null) throw new InvalidIncidentException("Status is missing");
        try {
            return valueOf(text.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new InvalidIncidentException("Invalid status '" + text + "'");
        }
    }
}
