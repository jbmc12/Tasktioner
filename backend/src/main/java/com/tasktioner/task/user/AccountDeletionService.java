package com.tasktioner.task.user;

import com.tasktioner.task.category.CategoryRepository;
import com.tasktioner.task.common.FieldErrorException;
import com.tasktioner.task.common.NotFoundException;
import com.tasktioner.task.tasks.TaskRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes an account and everything it owns.
 *
 * <p>The order follows the foreign keys, children before parents:</p>
 * <ol>
 *   <li>the user's <b>tasks</b>: Hibernate first deletes their rows in {@code task_categories} (Task owns the
 *       many-to-many), then the tasks;</li>
 *   <li>the user's <b>categories</b>: no task links to them anymore;</li>
 *   <li>the <b>user</b>.</li>
 * </ol>
 * <p>{@code docs/database.sql} also declares {@code ON DELETE CASCADE} on every foreign key, so the database would
 * do this on its own. Deleting explicitly keeps it working when the tables were created by Hibernate instead
 * (which doesn't add cascades), and makes the order visible in the code.</p>
 *
 * <p>Everything runs in one transaction: if any step fails, nothing is deleted.</p>
 */
@Service
public class AccountDeletionService {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Created by Spring (constructor injection). Repositories are used instead of the task and category
     * services because those services already depend on {@link ProfileService}; depending on them back
     * would create a circular dependency.
     *
     * @param userRepository     access to {@code users}
     * @param taskRepository     access to {@code tasks}
     * @param categoryRepository access to {@code categories}
     * @param passwordEncoder    BCrypt, to check the password
     */
    public AccountDeletionService(UserRepository userRepository, TaskRepository taskRepository,
                                  CategoryRepository categoryRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Checks the password, then deletes the user's tasks, categories and account.
     *
     * <p>Tokens can't be "taken back" (the server keeps no list of them), so a token issued before the deletion
     * keeps passing the signature check until it expires. It is harmless: every endpoint looks the user up and
     * finds nothing ({@code 404} or an empty list). The clients sign out straight after deleting.</p>
     *
     * @param userId   the signed-in user's id (from the token)
     * @param password the password typed to confirm
     * @throws FieldErrorException if the password is wrong ({@code 400}, shown under the password field)
     * @throws NotFoundException if the account was already deleted ({@code 404})
     */
    @Transactional
    public void deleteAccount(Long userId, String password) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Your account no longer exists. Please sign in again."));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new FieldErrorException("password", "That password isn't right.");
        }
        taskRepository.deleteAll(taskRepository.findByOwnerIdOrderByIdDesc(userId));
        categoryRepository.deleteAll(categoryRepository.findByOwnerIdOrderByNameAsc(userId));
        userRepository.delete(user);
    }
}
