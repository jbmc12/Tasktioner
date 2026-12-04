package com.tasktioner.task.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code POST /api/auth/login}.
 *
 * @param username the account's username
 * @param password the plain password, compared with the stored BCrypt hash and never stored
 */
public record LoginRequest(
        @NotBlank(message = "Username is required.")
        String username,

        @NotBlank(message = "Password is required.")
        String password) {
}
