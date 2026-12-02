package exception;

// Throw away when rescue team details are invalid.

public class InvalidTeamException extends RescueException {
    public InvalidTeamException(String message) { super(message); }
}
