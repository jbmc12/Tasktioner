package com.tasktioner.app.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasktioner.app.R
import com.tasktioner.app.data.ApiResult
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.data.remote.FontSize
import com.tasktioner.app.data.remote.PreferencesRequest
import com.tasktioner.app.data.remote.Theme
import com.tasktioner.app.ui.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The preferences form: values chosen on screen but not saved yet.
 *
 * @property avatar the selected avatar key
 * @property message snackbar text after saving
 */
data class PreferencesUiState(
    val avatar: String = "fox",
    val theme: Theme = Theme.SYSTEM,
    val fontSize: FontSize = FontSize.MEDIUM,
    val saving: Boolean = false,
    val message: UiText? = null,
)

/**
 * Avatar, theme and text size. Saving updates the stored profile, and MainActivity redraws the
 * whole app with the new theme and text size straight away.
 */
class PreferencesViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(fromStoredProfile())
    val state: StateFlow<PreferencesUiState> = _state.asStateFlow()

    init {
        // The preferences may have been changed from the web app: fetch the latest ones.
        viewModelScope.launch {
            if (repository.refreshProfile() is ApiResult.Success) {
                _state.update { fromStoredProfile().copy(message = it.message) }
            }
        }
    }

    /** Selection only; nothing is sent until [save]. */
    fun onAvatarChange(avatar: String) = _state.update { it.copy(avatar = avatar) }

    fun onThemeChange(theme: Theme) = _state.update { it.copy(theme = theme) }

    fun onFontSizeChange(fontSize: FontSize) = _state.update { it.copy(fontSize = fontSize) }

    /** Sends the three preferences to the backend. */
    fun save() {
        val current = _state.value
        if (current.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = repository.savePreferences(PreferencesRequest(current.avatar, current.theme, current.fontSize))
            val message = when (result) {
                is ApiResult.Success -> UiText.Res(R.string.prefs_saved)
                is ApiResult.Failure -> result.error.message
            }
            _state.update { it.copy(saving = false, message = message) }
        }
    }

    /** Called after the snackbar is shown. */
    fun messageShown() = _state.update { it.copy(message = null) }

    /** The form's starting values: the profile saved on the device (defaults if there is none). */
    private fun fromStoredProfile(): PreferencesUiState {
        val profile = repository.session.value?.profile ?: return PreferencesUiState()
        return PreferencesUiState(avatar = profile.avatar, theme = profile.theme, fontSize = profile.fontSize)
    }
}
