package exception;

/** Thrown for invalid incident data (bad animal type, missing location, bad status, ...). */
public class InvalidIncidentException extends RescueException {
    public InvalidIncidentException(String message) { super(message); }
}
