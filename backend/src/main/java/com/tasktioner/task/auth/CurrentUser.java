package com.tasktioner.task.auth;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Reads the signed-in user's id from their token.
 *
 * <p>{@link TokenService} puts the user id in the token's {@code sub} (subject) claim. Because the token is signed,
 * a client cannot change that id without the signature check failing, so controllers can trust it.</p>
 */
public final class CurrentUser {

    /** Utility class: only static methods, never instantiated. */
    private CurrentUser() {
    }

    /**
     * Reads the user id stored in the token.
     *
     * @param jwt the decoded token Spring Security passes to controllers via {@code @AuthenticationPrincipal}
     * @return the id of the user the token was issued to
     */
    public static Long id(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
