package com.tasktioner.app.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasktioner.app.R
import com.tasktioner.app.data.ApiResult
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.ui.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Everything the sign-in screen shows. Immutable: every change creates a copy, and Compose redraws what changed.
 *
 * Field errors are calculated properties, so they can never be out of date with the field values.
 * They only appear after the first submit ([submitted]), so an empty form isn't covered in red on arrival.
 *
 * @property error message from the server (wrong credentials, no connection...)
 * @property signedIn becomes true once the session is saved; the screen then navigates away
 */
data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val submitted: Boolean = false,
    val loading: Boolean = false,
    val error: UiText? = null,
    val signedIn: Boolean = false,
) {
    val usernameError: UiText? get() = if (submitted && username.isBlank()) UiText.Res(R.string.login_username_required) else null
    val passwordError: UiText? get() = if (submitted && password.isEmpty()) UiText.Res(R.string.login_password_required) else null
}

/**
 * Sign-in logic. Keeps the form state across screen rotation.
 *
 * @param repository signs in and saves the session
 */
class LoginViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    /** The screen collects this and redraws when it changes. */
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    /** Typing clears the previous server error, which no longer applies. */
    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    /**
     * Validates, then signs in. Ignored while a request is already running (no double submits).
     * The values are read once into `current` so the request uses exactly what was validated.
     */
    fun submit() {
        _state.update { it.copy(submitted = true, error = null) }
        val current = _state.value
        if (current.usernameError != null || current.passwordError != null || current.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (val result = repository.login(current.username, current.password)) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, signedIn = true) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = result.error.message) }
            }
        }
    }
}

/**
 * Everything the create-account screen shows. The rules match the backend's RegisterRequest,
 * so most mistakes are caught before any request is sent.
 */
data class RegisterUiState(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val submitted: Boolean = false,
    val loading: Boolean = false,
    val error: UiText? = null,
    /** Messages from the server for one field, e.g. "The username … is already taken." */
    val serverFieldErrors: Map<String, String> = emptyMap(),
    val signedIn: Boolean = false,
) {
    // Letters, numbers and _ . - only (the same pattern as the backend's @Pattern)
    private val usernamePattern = Regex("^[A-Za-z0-9_.-]+$")

    /** A server message for this field (e.g. "already taken") wins over the local checks. */
    val usernameError: UiText?
        get() = serverFieldErrors["username"]?.let { UiText.Raw(it) } ?: when {
            !submitted -> null
            username.isBlank() -> UiText.Res(R.string.register_username_required)
            username.trim().length !in 3..50 -> UiText.Res(R.string.register_username_length)
            !usernamePattern.matches(username.trim()) -> UiText.Res(R.string.register_username_chars)
            else -> null
        }

    val emailError: UiText?
        get() = serverFieldErrors["email"]?.let { UiText.Raw(it) } ?: when {
            !submitted -> null
            email.isBlank() -> UiText.Res(R.string.register_email_required)
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> UiText.Res(R.string.register_email_invalid)
            else -> null
        }

    val passwordError: UiText?
        get() = when {
            !submitted -> null
            password.isEmpty() -> UiText.Res(R.string.register_password_required)
            password.length !in 8..72 -> UiText.Res(R.string.register_password_length)
            else -> null
        }

    val confirmError: UiText?
        get() = when {
            !submitted -> null
            confirmPassword.isEmpty() -> UiText.Res(R.string.register_confirm_required)
            confirmPassword != password -> UiText.Res(R.string.register_confirm_mismatch)
            else -> null
        }

    /** True when no field has an error; the form is only sent then. */
    val isValid: Boolean
        get() = listOf(usernameError, emailError, passwordError, confirmError).all { it == null }
}

/**
 * Create-account logic.
 *
 * @param repository creates the account and saves the session (the user is signed in straight away)
 */
class RegisterViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String) =
        _state.update { it.copy(username = value, serverFieldErrors = it.serverFieldErrors - "username") }

    /** Editing a field removes the server's message for that field only. */
    fun onEmailChange(value: String) =
        _state.update { it.copy(email = value, serverFieldErrors = it.serverFieldErrors - "email") }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value) }

    fun onConfirmChange(value: String) = _state.update { it.copy(confirmPassword = value) }

    /**
     * Validates everything, then registers. A 409 (username or email already used) is shown under the
     * field that clashes, decided from the server's message.
     */
    fun submit() {
        _state.update { it.copy(submitted = true, error = null, serverFieldErrors = emptyMap()) }
        val current = _state.value
        if (!current.isValid || current.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (val result = repository.register(current.username, current.email, current.password)) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, signedIn = true) }
                is ApiResult.Failure -> {
                    val error = result.error
                    // 409 = account exists: show it under the field that clashes
                    val conflictField = if (error.status == 409) {
                        val text = (error.message as? UiText.Raw)?.text.orEmpty()
                        if (text.contains("email", ignoreCase = true)) "email" else "username"
                    } else {
                        null
                    }
                    val fieldErrors = error.fieldErrors + listOfNotNull(
                        conflictField?.let { it to ((error.message as? UiText.Raw)?.text ?: "") },
                    )
                    _state.update { it.copy(loading = false, error = error.message, serverFieldErrors = fieldErrors) }
                }
            }
        }
    }
}
