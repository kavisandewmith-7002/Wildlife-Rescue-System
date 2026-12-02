package exception;

// Throw away when an incident or team ID already exists.

public class DuplicateIdException extends RescueException {
    public DuplicateIdException(String message) { super(message); }
}
