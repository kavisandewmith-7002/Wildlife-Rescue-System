package model;

import exception.InvalidTeamException;

// Tracks the availability status of a rescue team
public enum TeamStatus {
    AVAILABLE, ASSIGNED, UNAVAILABLE;

    // Converts a string into a matching TeamStatus enum, or throws an error if invalid
    public static TeamStatus fromString(String text) throws InvalidTeamException {
        if (text == null) throw new InvalidTeamException("Team status is missing");
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidTeamException("Invalid team status '" + text + "'");
        }
    }
}
