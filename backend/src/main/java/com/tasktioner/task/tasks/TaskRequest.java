package com.tasktioner.task.tasks;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;

/**
 * Body of {@code POST /api/tasks} and {@code PUT /api/tasks/{id}}.
 *
 * @param title       required, at most 120 characters
 * @param description optional, at most 1000 characters
 * @param dueDate     optional, JSON {@code "yyyy-MM-dd"} or {@code null}
 * @param done        whether the task is finished ({@code false} if missing)
 * @param categoryIds ids of the user's categories to link, at most 5; a {@code Set} so an id can't appear twice
 */
public record TaskRequest(
        @NotBlank(message = "Title is required.")
        @Size(max = 120, message = "Title must be at most 120 characters.")
        String title,

        @Size(max = 1000, message = "Description must be at most 1000 characters.")
        String description,

        LocalDate dueDate,

        boolean done,

        @Size(max = 5, message = "Choose at most 5 categories.")
        Set<Long> categoryIds) {
}
