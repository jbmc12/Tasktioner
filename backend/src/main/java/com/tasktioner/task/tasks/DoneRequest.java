package com.tasktioner.task.tasks;

import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code PATCH /api/tasks/{id}/done}: the only change needed when a user ticks a task.
 * {@code Boolean} (not {@code boolean}) so a missing value is caught as {@code null} instead of becoming {@code false}.
 *
 * @param done {@code true} to mark the task finished, {@code false} to make it pending again
 */
public record DoneRequest(@NotNull(message = "Say whether the task is done.") Boolean done) {
}
