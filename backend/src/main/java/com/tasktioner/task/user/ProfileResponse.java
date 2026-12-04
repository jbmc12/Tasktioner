package com.tasktioner.task.user;

import java.time.Instant;

/**
 * The signed-in user's profile as sent to the clients. Leaves out the password hash on purpose.
 *
 * @param id        account id
 * @param username  username
 * @param email     email address
 * @param avatar    avatar key
 * @param theme     preferred theme
 * @param fontSize  preferred font size
 * @param createdAt when the account was created (ISO-8601 in JSON)
 */
public record ProfileResponse(
        Long id,
        String username,
        String email,
        String avatar,
        Theme theme,
        FontSize fontSize,
        Instant createdAt) {

    /**
     * Copies the public fields of an entity.
     *
     * @param user the entity
     * @return the response record
     */
    public static ProfileResponse from(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatar(),
                user.getTheme(),
                user.getFontSize(),
                user.getCreatedAt());
    }
}
