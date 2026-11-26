package kidscheckin.dao;

/**
 * Unchecked wrapper for SQLException, so the service and UI layers never
 * depend on JDBC types. The layers stay separate.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
