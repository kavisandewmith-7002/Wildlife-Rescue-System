package model;

import exception.InvalidPriorityException;

/** Priority category derived from the numeric score. */
public enum PriorityLevel {
    CRITICAL, HIGH, MEDIUM, LOW;

    public static PriorityLevel fromString(String text) throws InvalidPriorityException {
        if (text == null) throw new InvalidPriorityException("Priority level is missing");
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidPriorityException("Invalid priority level '" + text + "'");
        }
    }
}
