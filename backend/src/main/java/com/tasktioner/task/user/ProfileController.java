package com.tasktioner.task.user;

import com.tasktioner.task.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profile endpoints: read it, change preferences, delete the account. All need a valid token;
 * {@code @AuthenticationPrincipal Jwt} gives the decoded token, so the user can only ever read, change or
 * delete their own account.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;
    private final AccountDeletionService accountDeletionService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param profileService         profile logic
     * @param accountDeletionService deletes the account and its data
     */
    public ProfileController(ProfileService profileService, AccountDeletionService accountDeletionService) {
        this.profileService = profileService;
        this.accountDeletionService = accountDeletionService;
    }

    /**
     * {@code GET /api/profile}
     *
     * @param jwt the signed-in user's decoded token
     * @return the profile, {@code 200}
     */
    @GetMapping
    public ProfileResponse getProfile(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getProfile(CurrentUser.id(jwt));
    }

    /**
     * {@code PUT /api/profile/preferences}. {@code @Valid} runs the checks declared on
     * {@link PreferencesRequest}; a failure becomes a {@code 400} with per-field messages.
     *
     * @param jwt     the signed-in user's decoded token
     * @param request the new preferences
     * @return the updated profile, {@code 200}
     */
    @PutMapping("/preferences")
    public ProfileResponse updatePreferences(@AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody PreferencesRequest request) {
        return profileService.updatePreferences(CurrentUser.id(jwt), request);
    }

    /**
     * {@code DELETE /api/profile}: deletes the signed-in user's account with all its tasks and categories.
     * The body carries the password, typed again to confirm.
     *
     * @param jwt     the signed-in user's decoded token
     * @param request the password; empty gives {@code 400}, wrong gives {@code 400} with an error on "password"
     */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteAccountRequest request) {
        accountDeletionService.deleteAccount(CurrentUser.id(jwt), request.password());
    }
}
