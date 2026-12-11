package com.tasktioner.task.user;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code DELETE /api/profile}. The password is asked again so that someone using an unlocked
 * computer or phone can't delete the account with a single click.
 *
 * @param password the account's current password
 */
public record DeleteAccountRequest(@NotBlank(message = "Enter your password to confirm.") String password) {
}
