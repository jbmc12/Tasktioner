package com.tasktioner.task.tasks;

import com.tasktioner.task.category.CategoryService;
import com.tasktioner.task.common.NotFoundException;
import com.tasktioner.task.user.ProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Task rules: search and filters, create, edit, complete and delete.
 *
 * <p>Every method receives the signed-in user's id and only ever touches that user's tasks:
 * a task id that belongs to someone else behaves exactly like one that doesn't exist ({@code 404}).</p>
 */
@Service
public class TaskService {

    /** List order: pending before done, then by due date (tasks without a date last), then newest first. */
    private static final Comparator<Task> LIST_ORDER = Comparator
            .comparing(Task::isDone)
            .thenComparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Task::getId, Comparator.reverseOrder());

    private final TaskRepository taskRepository;
    private final CategoryService categoryService;
    private final ProfileService profileService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param taskRepository  access to {@code tasks}
     * @param categoryService checks the categories chosen for a task
     * @param profileService  loads the owner of a new task
     */
    public TaskService(TaskRepository taskRepository, CategoryService categoryService,
                       ProfileService profileService) {
        this.taskRepository = taskRepository;
        this.categoryService = categoryService;
        this.profileService = profileService;
    }

    /**
     * Searches and filters the user's tasks. Every filter is optional and they combine (AND).
     *
     * <p>The user's tasks are loaded once (with their categories) and filtered in Java with one
     * {@link Predicate} per filter. A personal task list is small, and this keeps each rule easy to read
     * and to test.</p>
     *
     * @param userId     the signed-in user's id
     * @param text       part of the title to look for, ignoring case; {@code null} or blank = any title
     * @param categoryId keep only tasks linked to this category; {@code null} = any category
     * @param status     ALL, PENDING, OVERDUE or DONE; {@code null} = ALL
     * @return the matching tasks in {@link #LIST_ORDER}
     */
    @Transactional(readOnly = true)
    public List<TaskResponse> search(Long userId, String text, Long categoryId, TaskStatus status) {
        LocalDate today = LocalDate.now();
        Predicate<Task> filter = matchesText(text)
                .and(matchesCategory(categoryId))
                .and(matchesStatus(status == null ? TaskStatus.ALL : status, today));
        return taskRepository.findByOwnerIdOrderByIdDesc(userId).stream()
                .filter(filter)
                .sorted(LIST_ORDER)
                .map(task -> TaskResponse.from(task, today))
                .toList();
    }

    /**
     * Reads one of the user's tasks.
     *
     * @param userId the signed-in user's id
     * @param taskId the task to read
     * @return the task
     * @throws NotFoundException if it doesn't exist or isn't the user's ({@code 404})
     */
    @Transactional(readOnly = true)
    public TaskResponse findOne(Long userId, Long taskId) {
        return TaskResponse.from(findOwned(userId, taskId), LocalDate.now());
    }

    /**
     * Creates a task.
     *
     * @param userId  the signed-in user's id
     * @param request validated task data
     * @return the saved task
     * @throws NotFoundException if a chosen category doesn't exist or isn't the user's ({@code 404})
     */
    @Transactional
    public TaskResponse create(Long userId, TaskRequest request) {
        Task task = new Task(profileService.findUser(userId));
        apply(userId, task, request);
        return TaskResponse.from(taskRepository.save(task), LocalDate.now());
    }

    /**
     * Replaces all the editable fields of a task, including its categories.
     *
     * @param userId  the signed-in user's id
     * @param taskId  the task to change
     * @param request validated task data
     * @return the updated task
     * @throws NotFoundException if the task or a chosen category doesn't exist or isn't the user's ({@code 404})
     */
    @Transactional
    public TaskResponse update(Long userId, Long taskId, TaskRequest request) {
        Task task = findOwned(userId, taskId);
        apply(userId, task, request);
        return TaskResponse.from(task, LocalDate.now());
    }

    /**
     * Marks a task as done or pending again (the checkbox in both clients).
     *
     * @param userId the signed-in user's id
     * @param taskId the task to change
     * @param done   the new state
     * @return the updated task
     * @throws NotFoundException if the task doesn't exist or isn't the user's ({@code 404})
     */
    @Transactional
    public TaskResponse setDone(Long userId, Long taskId, boolean done) {
        Task task = findOwned(userId, taskId);
        task.setDone(done);
        return TaskResponse.from(task, LocalDate.now());
    }

    /**
     * Deletes a task. Hibernate also deletes its rows in {@code task_categories}; its categories are kept.
     *
     * @param userId the signed-in user's id
     * @param taskId the task to delete
     * @throws NotFoundException if the task doesn't exist or isn't the user's ({@code 404})
     */
    @Transactional
    public void delete(Long userId, Long taskId) {
        taskRepository.delete(findOwned(userId, taskId));
    }

    /**
     * Copies the request onto the entity: trims the title, turns a blank description into {@code null},
     * and replaces the categories with the (checked) chosen ones.
     */
    private void apply(Long userId, Task task, TaskRequest request) {
        task.setTitle(request.title().trim());
        task.setDescription(blankToNull(request.description()));
        task.setDueDate(request.dueDate());
        task.setDone(request.done());
        Set<Long> categoryIds = request.categoryIds() == null ? Set.of() : request.categoryIds();
        task.replaceCategories(categoryService.findOwnedByIds(userId, categoryIds));
    }

    /** Loads a task only if it belongs to the user, otherwise {@code 404}. */
    private Task findOwned(Long userId, Long taskId) {
        return taskRepository.findByIdAndOwnerId(taskId, userId)
                .orElseThrow(() -> new NotFoundException("That task doesn't exist or was deleted."));
    }

    /** Title contains the text, ignoring case. No text = every task matches. */
    private static Predicate<Task> matchesText(String text) {
        if (text == null || text.isBlank()) {
            return task -> true;
        }
        // Locale.ROOT: lower-casing must not depend on the server's language settings
        String needle = text.trim().toLowerCase(Locale.ROOT);
        return task -> task.getTitle().toLowerCase(Locale.ROOT).contains(needle);
    }

    /** Task is linked to the category. No category = every task matches. */
    private static Predicate<Task> matchesCategory(Long categoryId) {
        if (categoryId == null) {
            return task -> true;
        }
        return task -> task.getCategories().stream().anyMatch(category -> category.getId().equals(categoryId));
    }

    /** One rule per status value; the switch must cover every enum constant or it won't compile. */
    private static Predicate<Task> matchesStatus(TaskStatus status, LocalDate today) {
        return switch (status) {
            case ALL -> task -> true;
            case PENDING -> task -> !task.isDone();
            case OVERDUE -> task -> task.isOverdue(today);
            case DONE -> Task::isDone;
        };
    }

    /** {@return the trimmed text, or {@code null} if it is {@code null} or only spaces} */
    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
