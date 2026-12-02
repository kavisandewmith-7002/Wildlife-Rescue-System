package exception;

// Throw away a file cannot be read or written (Input and output failures).

public class DataFileException extends RescueException {
    public DataFileException(String message, Throwable cause) { super(message, cause); }
}
