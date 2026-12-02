package exception;

// Throw away invalid incident data like(bad animal type, missing location, bad status)

public class InvalidIncidentException extends RescueException {
    public InvalidIncidentException(String message) { super(message); }
}
