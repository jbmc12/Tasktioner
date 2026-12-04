package com.tasktioner.app.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasktioner.app.R
import com.tasktioner.app.data.ApiResult
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.ui.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Same limit as the backend's CategoryRequest (@Size(max = 40)). */
const val MAX_CATEGORY_NAME = 40

/**
 * The create / edit dialog's state. [editingId] is null when creating.
 *
 * @property image the selected picture key; new categories start with "study"
 * @property saving true while the request runs (disables the buttons)
 * @property error server message, such as "You already have a category called ..."
 */
data class CategoryEditor(
    val editingId: Long? = null,
    val name: String = "",
    val image: String = "study",
    val submitted: Boolean = false,
    val saving: Boolean = false,
    val error: UiText? = null,
) {
    val nameError: UiText?
        get() = when {
            !submitted -> null
            name.isBlank() -> UiText.Res(R.string.categories_name_required)
            name.length > MAX_CATEGORY_NAME -> UiText.Res(R.string.categories_name_too_long, listOf(MAX_CATEGORY_NAME))
            else -> null
        }
}

/**
 * Everything the categories screen shows.
 *
 * @property editor the open dialog, or null when it is closed
 * @property message one-off snackbar text; cleared with [CategoriesViewModel.messageShown]
 */
data class CategoriesUiState(
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val categories: List<Category> = emptyList(),
    val editor: CategoryEditor? = null,
    val message: UiText? = null,
)

/**
 * Lists, creates, edits and deletes categories.
 *
 * After saving, the list is updated locally with the server's answer instead of being reloaded:
 * one request instead of two, and the list doesn't flash.
 */
class CategoriesViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(CategoriesUiState())
    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    init {
        load()
    }

    /** Loads (or reloads after an error) the user's categories. */
    fun load() {
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.categories()) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, categories = result.value) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, loadError = result.error.message) }
            }
        }
    }

    /** Opens an empty dialog. */
    fun startCreate() = _state.update { it.copy(editor = CategoryEditor()) }

    /** Opens the dialog filled in with the category's current values. */
    fun startEdit(category: Category) =
        _state.update { it.copy(editor = CategoryEditor(editingId = category.id, name = category.name, image = category.image)) }

    /** Closes the dialog without saving. */
    fun closeEditor() = _state.update { it.copy(editor = null) }

    fun onNameChange(name: String) = updateEditor { it.copy(name = name, error = null) }

    fun onImageChange(image: String) = updateEditor { it.copy(image = image) }

    /** Validates the dialog, then creates or updates the category. */
    fun save() {
        updateEditor { it.copy(submitted = true, error = null) }
        val editor = _state.value.editor ?: return
        if (editor.nameError != null || editor.saving) return
        updateEditor { it.copy(saving = true) }
        viewModelScope.launch {
            val result = if (editor.editingId == null) {
                repository.createCategory(editor.name, editor.image)
            } else {
                repository.updateCategory(editor.editingId, editor.name, editor.image)
            }
            when (result) {
                is ApiResult.Success -> _state.update { state ->
                    val saved = result.value
                    // New: add it. Edited: swap the old version for the saved one. Then re-sort A-Z like the backend does
                    val list = if (editor.editingId == null) state.categories + saved else state.categories.map { if (it.id == saved.id) saved else it }
                    val message = if (editor.editingId == null) UiText.Res(R.string.categories_created, listOf(saved.name)) else UiText.Res(R.string.categories_updated)
                    state.copy(categories = list.sortedBy { it.name.lowercase() }, editor = null, message = message)
                }
                is ApiResult.Failure -> updateEditor { it.copy(saving = false, error = result.error.message) }
            }
        }
    }

    /** Deletes a category. Its tasks stay; the backend just removes the links in task_categories. */
    fun delete(category: Category) {
        viewModelScope.launch {
            when (repository.deleteCategory(category.id)) {
                is ApiResult.Success -> _state.update { state ->
                    state.copy(categories = state.categories.filterNot { it.id == category.id }, message = UiText.Res(R.string.categories_deleted))
                }
                is ApiResult.Failure -> _state.update { it.copy(message = UiText.Res(R.string.categories_delete_failed)) }
            }
        }
    }

    /** Called after the snackbar is shown, so it isn't shown again on rotation. */
    fun messageShown() = _state.update { it.copy(message = null) }

    /** Changes the dialog's state, but only if the dialog is open. */
    private fun updateEditor(change: (CategoryEditor) -> CategoryEditor) =
        _state.update { state -> state.editor?.let { state.copy(editor = change(it)) } ?: state }
}
