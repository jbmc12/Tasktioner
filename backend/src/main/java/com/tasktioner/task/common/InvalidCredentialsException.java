package com.tasktioner.task.common;

/**
 * Thrown when a login uses an unknown username or the wrong password.
 *
 * <p>{@link ApiExceptionHandler} turns it into an HTTP {@code 401 Unauthorized} response. The message never says
 * which of the two was wrong, so nobody can use the login form to find out which usernames exist.</p>
 */
public class InvalidCredentialsException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message explanation shown to the user, e.g. "Wrong username or password."
     */
    public InvalidCredentialsException(String message) {
        super(message);
    }
}
