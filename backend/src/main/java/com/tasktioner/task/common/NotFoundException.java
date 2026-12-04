package com.tasktioner.task.common;

/**
 * Thrown when a task, category or user doesn't exist, or doesn't belong to the signed-in user.
 *
 * <p>{@link ApiExceptionHandler} turns it into an HTTP {@code 404 Not Found} response whose {@code detail}
 * is this exception's message, so the message must be readable by the end user.</p>
 */
public class NotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message explanation shown to the user, e.g. "That task doesn't exist or was deleted."
     */
    public NotFoundException(String message) {
        super(message);
    }
}
