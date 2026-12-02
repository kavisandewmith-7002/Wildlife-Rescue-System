package model;

import exception.InvalidIncidentException;

/** The condition of the animal. Each condition carries severity points used in the priority score. */
public enum Condition {
    INJURED(40), TRAPPED(30), ABANDONED(20), DISPLACED(10);

    private final int severityPoints;

    Condition(int severityPoints) { this.severityPoints = severityPoints; }

    public int getSeverityPoints() { return severityPoints; }

    /** Converts text such as "injured" into the enum value, or throws if unknown. */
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
