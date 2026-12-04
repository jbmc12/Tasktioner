package com.tasktioner.task.common;

/**
 * Thrown when a request would create a duplicate: a username or email that is already registered,
 * or a category name the user already has.
 *
 * <p>{@link ApiExceptionHandler} turns it into an HTTP {@code 409 Conflict} response.</p>
 */
public class ConflictException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message explanation shown to the user, e.g. "The username \"demo\" is already taken."
     */
    public ConflictException(String message) {
        super(message);
    }
}
