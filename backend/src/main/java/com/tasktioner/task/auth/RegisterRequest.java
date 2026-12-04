package com.tasktioner.task.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/auth/register}. The annotations are checked by {@code @Valid} in the controller;
 * each failing rule's {@code message} is sent back under its field name. The clients repeat the same rules
 * so users see mistakes before submitting.
 *
 * @param username 3-50 characters: letters, digits, dot, dash, underscore
 * @param email    a valid email address, at most 120 characters
 * @param password 8-72 characters (72 is the most BCrypt uses)
 */
public record RegisterRequest(
        @NotBlank(message = "Username is required.")
        @Size(min = 3, max = 50, message = "Username must be 3 to 50 characters.")
        @Pattern(regexp = "^[A-Za-z0-9_.-]+$", message = "Use only letters, numbers, dots, dashes and underscores.")
        String username,

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 120, message = "Email must be at most 120 characters.")
        String email,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
        String password) {
}
