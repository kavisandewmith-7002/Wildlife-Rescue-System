package exception;

// Throw away when a team ID does not exist.

public class TeamNotFoundException extends RescueException {
    public TeamNotFoundException(String message) { super(message); }
}
