package com.tasktioner.task.tasks;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Database access for {@link Task}. Queries are derived from the method names.
 *
 * <p>{@code @EntityGraph(attributePaths = "categories")} makes Hibernate load each task's categories in the
 * same query (a join with {@code task_categories} and {@code categories}). Without it, reading the categories of
 * N tasks would run N extra queries: the "N+1 queries" problem.</p>
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * The user's tasks, newest first.
     *
     * @param ownerId the user's id
     * @return all of the user's tasks with their categories, newest first
     */
    @EntityGraph(attributePaths = "categories")
    List<Task> findByOwnerIdOrderByIdDesc(Long ownerId);

    /**
     * Finds one task, only if it belongs to the user.
     *
     * @param id      task id
     * @param ownerId the user's id
     * @return the task with its categories, or empty if it doesn't exist or belongs to someone else
     */
    @EntityGraph(attributePaths = "categories")
    Optional<Task> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Tasks linked to one category. {@code CategoriesId} walks the many-to-many: Spring Data joins through
     * {@code task_categories} and filters on the category's id.
     *
     * @param ownerId    the user's id
     * @param categoryId the category's id
     * @return the user's tasks in that category
     */
    List<Task> findByOwnerIdAndCategoriesId(Long ownerId, Long categoryId);
}
