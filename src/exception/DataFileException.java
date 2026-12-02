package exception;

/** Thrown when a file cannot be read or written (I/O failure). */
public class DataFileException extends RescueException {
    public DataFileException(String message, Throwable cause) { super(message, cause); }
}
