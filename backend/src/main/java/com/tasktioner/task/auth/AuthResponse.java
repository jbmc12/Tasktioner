package com.tasktioner.task.auth;

import com.tasktioner.task.user.ProfileResponse;

import java.time.Instant;

/**
 * Answer to a successful register or login.
 *
 * @param token     the signed JWT; the client sends it as {@code Authorization: Bearer <token>} from now on
 * @param expiresAt when the token expires; the clients sign the user out at that time
 * @param user      the user's profile, so the client can show it and apply the preferences straight away
 */
public record AuthResponse(String token, Instant expiresAt, ProfileResponse user) {
}
