package com.tasktioner.task.tasks;

import com.tasktioner.task.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Task endpoints: search/filter and CRUD. All need a valid token and only touch the user's own tasks. */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param taskService task rules
     */
    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /**
     * {@code GET /api/tasks?q=maven&status=OVERDUE&categoryId=2}. Every parameter is optional.
     *
     * @param jwt        the signed-in user's decoded token
     * @param text       {@code q}: part of the title
     * @param categoryId only tasks in this category
     * @param status     ALL (default), PENDING, OVERDUE or DONE; any other value gives {@code 400}
     * @return the matching tasks, {@code 200}
     */
    @GetMapping
    public List<TaskResponse> search(@AuthenticationPrincipal Jwt jwt,
                                     @RequestParam(name = "q", required = false) String text,
                                     @RequestParam(required = false) Long categoryId,
                                     @RequestParam(defaultValue = "ALL") TaskStatus status) {
        return taskService.search(CurrentUser.id(jwt), text, categoryId, status);
    }

    /**
     * {@code GET /api/tasks/{id}}
     *
     * @param jwt the signed-in user's decoded token
     * @param id  task id from the URL
     * @return the task, {@code 200}; {@code 404} if not found
     */
    @GetMapping("/{id}")
    public TaskResponse findOne(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return taskService.findOne(CurrentUser.id(jwt), id);
    }

    /**
     * {@code POST /api/tasks}
     *
     * @param jwt     the signed-in user's decoded token
     * @param request task data; invalid values give {@code 400}
     * @return the new task, {@code 201}
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TaskRequest request) {
        return taskService.create(CurrentUser.id(jwt), request);
    }

    /**
     * {@code PUT /api/tasks/{id}}: replaces every editable field.
     *
     * @param jwt     the signed-in user's decoded token
     * @param id      task id from the URL
     * @param request task data
     * @return the updated task, {@code 200}
     */
    @PutMapping("/{id}")
    public TaskResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @Valid @RequestBody TaskRequest request) {
        return taskService.update(CurrentUser.id(jwt), id, request);
    }

    /**
     * {@code PATCH /api/tasks/{id}/done}: changes only the done state (PATCH = partial update).
     *
     * @param jwt     the signed-in user's decoded token
     * @param id      task id from the URL
     * @param request the new state
     * @return the updated task, {@code 200}
     */
    @PatchMapping("/{id}/done")
    public TaskResponse setDone(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                @Valid @RequestBody DoneRequest request) {
        return taskService.setDone(CurrentUser.id(jwt), id, request.done());
    }

    /**
     * {@code DELETE /api/tasks/{id}}
     *
     * @param jwt the signed-in user's decoded token
     * @param id  task id from the URL
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        taskService.delete(CurrentUser.id(jwt), id);
    }
}
