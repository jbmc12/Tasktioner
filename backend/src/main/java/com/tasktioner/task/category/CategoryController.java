package com.tasktioner.task.category;

import com.tasktioner.task.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CRUD endpoints for the signed-in user's categories. All need a valid token. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param categoryService category rules
     */
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * {@code GET /api/categories}
     *
     * @param jwt the signed-in user's decoded token
     * @return the user's categories A–Z with their task counts, {@code 200}
     */
    @GetMapping
    public List<CategoryResponse> findAll(@AuthenticationPrincipal Jwt jwt) {
        return categoryService.findAll(CurrentUser.id(jwt));
    }

    /**
     * {@code POST /api/categories}
     *
     * @param jwt     the signed-in user's decoded token
     * @param request name and picture
     * @return the new category, {@code 201}; {@code 409} if the name exists
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CategoryRequest request) {
        return categoryService.create(CurrentUser.id(jwt), request);
    }

    /**
     * {@code PUT /api/categories/{id}}
     *
     * @param jwt     the signed-in user's decoded token
     * @param id      category id from the URL
     * @param request new name and picture
     * @return the updated category, {@code 200}; {@code 404} or {@code 409} on errors
     */
    @PutMapping("/{id}")
    public CategoryResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                   @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(CurrentUser.id(jwt), id, request);
    }

    /**
     * {@code DELETE /api/categories/{id}}. The category's tasks are kept.
     *
     * @param jwt the signed-in user's decoded token
     * @param id  category id from the URL
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        categoryService.delete(CurrentUser.id(jwt), id);
    }
}
