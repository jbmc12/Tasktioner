package com.tasktioner.task.config;

import com.tasktioner.task.category.Category;
import com.tasktioner.task.category.CategoryRepository;
import com.tasktioner.task.tasks.Task;
import com.tasktioner.task.tasks.TaskRepository;
import com.tasktioner.task.user.User;
import com.tasktioner.task.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Fills an empty database with a demo account so the app can be tried straight away.
 *
 * <p>Runs once at start-up ({@link CommandLineRunner}) and only when {@code app.seed-demo=true}.
 * It does nothing if any user already exists, so it never touches real data.
 * The account is <b>demo / demo1234</b>, with four categories and seven tasks whose due dates are relative
 * to today, so there are always overdue, upcoming and done tasks to show.</p>
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TaskRepository taskRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Created by Spring with the repositories it needs (constructor injection).
     *
     * @param userRepository     saves the demo user
     * @param categoryRepository saves the demo categories
     * @param taskRepository     saves the demo tasks
     * @param passwordEncoder    hashes the demo password
     */
    public DemoDataSeeder(UserRepository userRepository, CategoryRepository categoryRepository,
                          TaskRepository taskRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.taskRepository = taskRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates the demo data if the {@code users} table is empty. Everything is saved in one transaction.
     *
     * @param args application arguments (not used)
     */
    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        User demo = userRepository.save(new User("demo", "demo@tasktioner.local", passwordEncoder.encode("demo1234")));

        Category study = categoryRepository.save(new Category("Study", "study", demo));
        Category home = categoryRepository.save(new Category("Home", "home", demo));
        Category work = categoryRepository.save(new Category("Work", "work", demo));
        Category money = categoryRepository.save(new Category("Money", "money", demo));

        LocalDate today = LocalDate.now();
        saveTask(demo, "PGL - finish MiTarjetaPersonal", "Card layout with strings.xml and colors.xml.",
                today.minusDays(2), false, List.of(study));
        saveTask(demo, "Buy printer ink", null, today.minusDays(1), false, List.of(home, money));
        saveTask(demo, "AED - Maven setup notes", "POM, standard folders, the build lifecycle phases.",
                today.plusDays(2), false, List.of(study));
        saveTask(demo, "Pay the internet bill", null, today.plusDays(5), false, List.of(home, money));
        saveTask(demo, "Review the SSG revision sheet", null, today.plusDays(8), false, List.of(study));
        saveTask(demo, "Send CV to the placement company", "Attach the PDF version.", null, false, List.of(work));
        saveTask(demo, "Clean the fridge", null, today.minusDays(3), true, List.of(home));
        log.info("Demo data created. Sign in with demo / demo1234");
    }

    /**
     * Saves one demo task.
     *
     * @param owner       the demo user
     * @param title       task title
     * @param description optional description, or {@code null}
     * @param dueDate     optional due date, or {@code null}
     * @param done        whether the task is finished
     * @param categories  categories to link (rows in {@code task_categories})
     */
    private void saveTask(User owner, String title, String description, LocalDate dueDate, boolean done,
                          List<Category> categories) {
        Task task = new Task(owner);
        task.setTitle(title);
        task.setDescription(description);
        task.setDueDate(dueDate);
        task.setDone(done);
        task.replaceCategories(categories);
        taskRepository.save(task);
    }
}
