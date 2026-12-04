package com.tasktioner.task.tasks;

import com.tasktioner.task.category.Category;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * A task as sent to the clients.
 *
 * @param id          task id
 * @param title       title
 * @param description description, or {@code null}
 * @param dueDate     due date ({@code "yyyy-MM-dd"}), or {@code null}
 * @param done        whether it is finished
 * @param overdue     calculated by the server, so both clients agree on what "overdue" means
 * @param createdAt   creation time
 * @param categories  the task's categories, A–Z, without their task counts
 */
public record TaskResponse(
        Long id,
        String title,
        String description,
        LocalDate dueDate,
        boolean done,
        boolean overdue,
        Instant createdAt,
        List<CategorySummary> categories) {

    /**
     * The short form of a category shown on a task.
     *
     * @param id    category id
     * @param name  display name
     * @param image picture key
     */
    public record CategorySummary(Long id, String name, String image) {
    }

    /**
     * Copies an entity into a response, sorting its categories by name.
     *
     * @param task  the entity (its categories must already be loaded)
     * @param today the date used to decide whether it is overdue
     * @return the response record
     */
    public static TaskResponse from(Task task, LocalDate today) {
        List<CategorySummary> categories = task.getCategories().stream()
                .sorted(Comparator.comparing(Category::getName, String.CASE_INSENSITIVE_ORDER))
                .map(category -> new CategorySummary(category.getId(), category.getName(), category.getImage()))
                .toList();
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.getDueDate(),
                task.isDone(), task.isOverdue(today), task.getCreatedAt(), categories);
    }
}
