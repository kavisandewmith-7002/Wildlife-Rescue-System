package exception;

/** Thrown when a team lacks the equipment an incident requires. */
public class MissingEquipmentException extends RescueException {
    public MissingEquipmentException(String message) { super(message); }
}
