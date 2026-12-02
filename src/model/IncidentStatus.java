package model;

import exception.InvalidIncidentException;

/** Life cycle of an incident: PENDING_ASSIGNMENT -> ASSIGNED -> IN_PROGRESS -> COMPLETED. */
public enum IncidentStatus {
    PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;

    public static IncidentStatus fromString(String text) throws InvalidIncidentException {
        if (text == null) throw new InvalidIncidentException("Status is missing");
        try {
            return valueOf(text.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new InvalidIncidentException("Invalid status '" + text + "'");
        }
    }
}
