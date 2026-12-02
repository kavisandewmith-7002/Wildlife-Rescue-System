package exception;

/** Thrown when an incident or team ID already exists. */
public class DuplicateIdException extends RescueException {
    public DuplicateIdException(String message) { super(message); }
}
