package com.tasktioner.task.common;

/**
 * Thrown when one form field has a value the server rejects for a reason annotations can't check,
 * for example a wrong password when confirming the deletion of an account.
 *
 * <p>{@link ApiExceptionHandler} turns it into a {@code 400 Bad Request} with the same {@code errors} map as a
 * validation failure, so the clients show the message under that field without any extra code.
 * (A {@code 401} would be wrong here: both clients read 401 as "your session expired" and sign the user out.)</p>
 */
public class FieldErrorException extends RuntimeException {

    /** Name of the field the message belongs to, e.g. {@code "password"}. */
    private final String field;

    /**
     * Creates the exception.
     *
     * @param field   the form field's name, as in the request body
     * @param message explanation shown under that field
     */
    public FieldErrorException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** {@return the name of the field the message belongs to} */
    public String getField() {
        return field;
    }
}
