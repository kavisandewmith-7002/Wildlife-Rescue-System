package model;

import exception.InvalidIncidentException;

// Animal conditions with their severity points for priority scoring
public enum Condition {
    INJURED(40), TRAPPED(30), ABANDONED(20), DISPLACED(10);

    private final int severityPoints;

    // Assigns severity points to each condition
    Condition(int severityPoints) { this.severityPoints = severityPoints; }

    public int getSeverityPoints() { return severityPoints; }

    // Converts a string into a matching Condition enum, or throws an error if invalid
    public static Condition fromString(String text) throws InvalidIncidentException {
        if (text == null) throw new InvalidIncidentException("Condition is missing");
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidIncidentException("Invalid condition '" + text
                    + "' (use injured, trapped, abandoned or displaced)");
        }
    }
}
