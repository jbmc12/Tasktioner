package com.tasktioner.task.category;

import com.tasktioner.task.common.ConflictException;
import com.tasktioner.task.common.NotFoundException;
import com.tasktioner.task.tasks.Task;
import com.tasktioner.task.tasks.TaskRepository;
import com.tasktioner.task.user.ProfileService;
import com.tasktioner.task.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Rules for a user's categories: unique names per user, task counts, and deleting without losing tasks. */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TaskRepository taskRepository;
    private final ProfileService profileService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param categoryRepository access to {@code categories}
     * @param taskRepository     access to {@code tasks}, for counts and unlinking
     * @param profileService     loads the owner when creating a category
     */
    public CategoryService(CategoryRepository categoryRepository, TaskRepository taskRepository,
                           ProfileService profileService) {
        this.categoryRepository = categoryRepository;
        this.taskRepository = taskRepository;
        this.profileService = profileService;
    }

    /**
     * Lists the user's categories with how many tasks each one has.
     *
     * <p>The counts are worked out from the user's tasks (one query that also loads their categories),
     * instead of running one count query per category.</p>
     *
     * @param userId the signed-in user's id
     * @return the categories, A–Z
     */
    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll(Long userId) {
        // category id -> number of tasks linked to it
        Map<Long, Long> taskCounts = taskRepository.findByOwnerIdOrderByIdDesc(userId).stream()
                .flatMap(task -> task.getCategories().stream())
                .collect(Collectors.groupingBy(Category::getId, Collectors.counting()));
        return categoryRepository.findByOwnerIdOrderByNameAsc(userId).stream()
                .map(category -> CategoryResponse.from(category, taskCounts.getOrDefault(category.getId(), 0L)))
                .toList();
    }

    /**
     * Creates a category.
     *
     * @param userId  the signed-in user's id
     * @param request validated name and picture
     * @return the new category (with 0 tasks)
     * @throws ConflictException if the user already has a category with that name ({@code 409})
     */
    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByOwnerIdAndNameIgnoreCase(userId, name)) {
            throw new ConflictException("You already have a category called \"" + name + "\".");
        }
        User owner = profileService.findUser(userId);
        Category category = categoryRepository.save(new Category(name, request.image(), owner));
        return CategoryResponse.from(category, 0);
    }

    /**
     * Renames a category and/or changes its picture. Changes are written when the transaction commits.
     *
     * @param userId     the signed-in user's id
     * @param categoryId the category to change
     * @param request    validated name and picture
     * @return the updated category with its task count
     * @throws NotFoundException if the category doesn't exist or isn't the user's ({@code 404})
     * @throws ConflictException if the new name is taken by another of the user's categories ({@code 409})
     */
    @Transactional
    public CategoryResponse update(Long userId, Long categoryId, CategoryRequest request) {
        Category category = findOwned(userId, categoryId);
        String name = request.name().trim();
        // Changing only the picture, or only the case of the name, must not clash with itself
        boolean renamed = !category.getName().equalsIgnoreCase(name);
        if (renamed && categoryRepository.existsByOwnerIdAndNameIgnoreCase(userId, name)) {
            throw new ConflictException("You already have a category called \"" + name + "\".");
        }
        category.setName(name);
        category.setImage(request.image());
        long taskCount = taskRepository.findByOwnerIdAndCategoriesId(userId, categoryId).size();
        return CategoryResponse.from(category, taskCount);
    }

    /**
     * Deletes a category but keeps its tasks: they are first unlinked (their rows in {@code task_categories}
     * are removed), then the category itself is deleted.
     *
     * @param userId     the signed-in user's id
     * @param categoryId the category to delete
     * @throws NotFoundException if the category doesn't exist or isn't the user's ({@code 404})
     */
    @Transactional
    public void delete(Long userId, Long categoryId) {
        Category category = findOwned(userId, categoryId);
        for (Task task : taskRepository.findByOwnerIdAndCategoriesId(userId, categoryId)) {
            task.getCategories().remove(category);
        }
        categoryRepository.delete(category);
    }

    /**
     * Loads the categories chosen for a task, making sure every one exists and belongs to the user.
     * Used by {@code TaskService} when a task is created or edited.
     *
     * @param userId      the signed-in user's id
     * @param categoryIds the chosen ids, possibly empty or {@code null}
     * @return the matching categories (empty if none were chosen)
     * @throws NotFoundException if any id is unknown or someone else's ({@code 404})
     */
    @Transactional(readOnly = true)
    public List<Category> findOwnedByIds(Long userId, Set<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Category> found = categoryRepository.findByOwnerIdAndIdIn(userId, categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        // Fewer results than ids means at least one id was wrong: reject the whole request
        if (found.size() != categoryIds.size()) {
            throw new NotFoundException("One of the chosen categories no longer exists.");
        }
        return List.copyOf(found.values());
    }

    /**
     * Loads a category only if it belongs to the user, otherwise {@code 404}.
     *
     * @param userId     the signed-in user's id
     * @param categoryId the category to load
     * @return the category if it exists and belongs to the user
     * @throws NotFoundException otherwise
     */
    private Category findOwned(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndOwnerId(categoryId, userId)
                .orElseThrow(() -> new NotFoundException("That category doesn't exist."));
    }
}
