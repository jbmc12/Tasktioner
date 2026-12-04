package com.tasktioner.task.user;

import com.tasktioner.task.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profile endpoints. Both need a valid token; {@code @AuthenticationPrincipal Jwt} gives the decoded token
 * so the user can only ever read or change their own profile.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    /**
     * Created by Spring (constructor injection).
     *
     * @param profileService profile logic
     */
    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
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
}
