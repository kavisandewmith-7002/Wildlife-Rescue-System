package model;

import exception.InvalidTeamException;

/** Availability of a rescue team. */
public enum TeamStatus {
    AVAILABLE, ASSIGNED, UNAVAILABLE;

    public static TeamStatus fromString(String text) throws InvalidTeamException {
        if (text == null) throw new InvalidTeamException("Team status is missing");
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidTeamException("Invalid team status '" + text + "'");
        }
    }
}
