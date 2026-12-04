package com.tasktioner.task.category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Database access for {@link Category}. Spring Data derives each query from the method name;
 * {@code OwnerId} walks the {@code owner} relationship to its {@code id}.
 * Every lookup includes the owner, so a user can never reach someone else's categories.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * The user's categories, sorted by name.
     *
     * @param ownerId the user's id
     * @return all of the user's categories, A–Z
     */
    List<Category> findByOwnerIdOrderByNameAsc(Long ownerId);

    /**
     * Finds one category, only if it belongs to the user.
     *
     * @param id      category id
     * @param ownerId the user's id
     * @return the category, or empty if it doesn't exist or belongs to someone else
     */
    Optional<Category> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Loads several of the user's categories at once (the ones chosen for a task).
     *
     * @param ownerId the user's id
     * @param ids     category ids ({@code WHERE id IN (...)})
     * @return those of the ids that exist and belong to the user
     */
    List<Category> findByOwnerIdAndIdIn(Long ownerId, Collection<Long> ids);

    /**
     * Checks whether a category name is already used by this user.
     *
     * @param ownerId the user's id
     * @param name    a category name
     * @return {@code true} if the user already has a category with that name, ignoring upper/lower case
     */
    boolean existsByOwnerIdAndNameIgnoreCase(Long ownerId, String name);
}
