package exception;

/** Thrown when an incident ID does not exist. */
public class IncidentNotFoundException extends RescueException {
    public IncidentNotFoundException(String message) { super(message); }
}
