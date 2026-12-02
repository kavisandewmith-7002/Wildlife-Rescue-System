package exception;

/** Thrown when priority information is invalid or the score is out of range. */
public class InvalidPriorityException extends RescueException {
    public InvalidPriorityException(String message) { super(message); }
}
