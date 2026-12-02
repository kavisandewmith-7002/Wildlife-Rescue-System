package exception;

// Throw away when assigning a team that is unavailable or at its workload limit.

public class TeamUnavailableException extends RescueException {
    public TeamUnavailableException(String message) { super(message); }
}
