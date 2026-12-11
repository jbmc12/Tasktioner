package com.tasktioner.app.ui.account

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
 * The "Delete account" dialog's state.
 *
 * @property passwordError message under the password field (empty or wrong password)
 * @property error any other failure (no connection, server error...), shown above the field
 * @property deleting true while the request runs (buttons disabled, spinner shown)
 * @property deleted becomes true once the account is gone; the screen then navigates to sign-in
 */
data class DeleteAccountUiState(
    val password: String = "",
    val passwordError: UiText? = null,
    val error: UiText? = null,
    val deleting: Boolean = false,
    val deleted: Boolean = false,
)

/**
 * Deleting the account: checks the password field, calls DELETE /api/profile and reports the result.
 * The repository removes the session from the phone when it succeeds.
 *
 * @param repository the API
 */
class DeleteAccountViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(DeleteAccountUiState())

    /** The dialog collects this and redraws when it changes. */
    val state: StateFlow<DeleteAccountUiState> = _state.asStateFlow()

    /** Typing clears the previous error, which no longer applies. */
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null, error = null) }

    /** Clears the form when the dialog is closed, so the password isn't kept in memory. */
    fun reset() = _state.update { DeleteAccountUiState() }

    /**
     * Sends the request. Ignored while one is already running. A wrong password comes back as a 400 with
     * `fieldErrors["password"]`, shown under the field; anything else is shown as a general error.
     */
    fun delete() {
        val current = _state.value
        if (current.deleting) return
        if (current.password.isEmpty()) {
            _state.update { it.copy(passwordError = UiText.Res(R.string.account_delete_password_required)) }
            return
        }
        _state.update { it.copy(deleting = true, passwordError = null, error = null) }
        viewModelScope.launch {
            when (val result = repository.deleteAccount(current.password)) {
                is ApiResult.Success -> _state.update { it.copy(deleting = false, deleted = true, password = "") }
                is ApiResult.Failure -> {
                    val fieldMessage = result.error.fieldErrors["password"]
                    _state.update {
                        if (fieldMessage != null) {
                            it.copy(deleting = false, passwordError = UiText.Raw(fieldMessage))
                        } else {
                            it.copy(deleting = false, error = result.error.message)
                        }
                    }
                }
            }
        }
    }
}
