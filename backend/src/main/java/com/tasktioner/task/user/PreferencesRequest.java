package com.tasktioner.task.user;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Body of {@code PUT /api/profile/preferences}. All three values are required; the clients always send the
 * full set. Invalid values are rejected with {@code 400} before reaching the service.
 *
 * @param avatar   one of fox, owl, cat, frog, panda, robot
 * @param theme    preferred theme
 * @param fontSize preferred font size
 */
public record PreferencesRequest(
        @NotNull(message = "Choose an avatar.")
        @Pattern(regexp = "fox|owl|cat|frog|panda|robot", message = "Unknown avatar.")
        String avatar,

        @NotNull(message = "Choose a theme.")
        Theme theme,

        @NotNull(message = "Choose a font size.")
        FontSize fontSize) {
}
