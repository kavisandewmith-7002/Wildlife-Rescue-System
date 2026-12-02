package model;

import exception.InvalidPriorityException;

// Priority levels based on an incident's urgency score
public enum PriorityLevel {
    CRITICAL, HIGH, MEDIUM, LOW;

    // Converts a string into a matching PriorityLevel enum, or throws an error if invalid
    public static PriorityLevel fromString(String text) throws InvalidPriorityException {
        if (text == null) throw new InvalidPriorityException("Priority level is missing");
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidPriorityException("Invalid priority level '" + text + "'");
        }
    }
}
