package exception;

/**
 * Base class of every custom exception in this system.
 * It is a CHECKED exception, so the compiler forces callers to handle it.
 */
public class RescueException extends Exception {
    public RescueException(String message) { super(message); }
    public RescueException(String message, Throwable cause) { super(message, cause); }
}
