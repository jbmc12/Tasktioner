package com.tasktioner.task.tasks;

/** Values of the {@code status} filter in {@code GET /api/tasks?status=...}. */
public enum TaskStatus {
    /** Every task (the default). */
    ALL,
    /** Tasks not done yet. */
    PENDING,
    /** Tasks not done whose due date is before today. */
    OVERDUE,
    /** Finished tasks. */
    DONE
}
