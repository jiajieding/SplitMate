package splitmate.util;

/**
 * Thrown by controllers when user input or a business rule fails.
 * The message is safe to show directly in a JOptionPane.
 */
public class ValidationException extends Exception {

    public ValidationException(String message) {
        super(message);
    }
}
