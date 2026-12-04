package com.tasktioner.task.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/categories} and {@code PUT /api/categories/{id}}.
 *
 * @param name  display name, 1-40 characters
 * @param image one of the picture keys the clients know: study, home, work, health, shopping, travel, money, other
 */
public record CategoryRequest(
        @NotBlank(message = "Name is required.")
        @Size(max = 40, message = "Name must be at most 40 characters.")
        String name,

        @NotBlank(message = "Choose an image.")
        @Pattern(regexp = "study|home|work|health|shopping|travel|money|other", message = "Unknown image.")
        String image) {
}
