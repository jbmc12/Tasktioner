package com.tasktioner.app.ui.taskform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasktioner.app.R
import com.tasktioner.app.data.ApiResult
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.data.remote.TaskRequest
import com.tasktioner.app.ui.UiText
import com.tasktioner.app.ui.navigation.TaskForm
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Same limits as the backend's TaskRequest, so the form catches them before sending
const val MAX_TITLE = 120
const val MAX_DESCRIPTION = 1000
const val MAX_CATEGORIES = 5

/**
 * Everything the task form shows, for both "new task" and "edit task".
 *
 * @property isEdit true when editing an existing task (shows Delete, different title and messages)
 * @property dueDate yyyy-MM-dd, or null for no due date
 * @property categories all of the user's categories, to choose from
 * @property selectedCategoryIds the chosen ones (at most [MAX_CATEGORIES])
 * @property serverFieldErrors per-field messages from a 400 answer
 */
data class TaskFormUiState(
    val isEdit: Boolean,
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val title: String = "",
    val description: String = "",
    val dueDate: String? = null, // yyyy-MM-dd
    val done: Boolean = false,
    val categories: List<Category> = emptyList(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val submitted: Boolean = false,
    val saving: Boolean = false,
    val serverError: UiText? = null,
    val serverFieldErrors: Map<String, String> = emptyMap(),
    /** Set when the task was saved or deleted: the screen closes and shows this message. */
    val finishedWith: UiText? = null,
) {
    val titleError: UiText?
        get() = serverFieldErrors["title"]?.let { UiText.Raw(it) } ?: when {
            !submitted -> null
            title.isBlank() -> UiText.Res(R.string.form_title_required)
            title.length > MAX_TITLE -> UiText.Res(R.string.form_title_too_long, listOf(MAX_TITLE))
            else -> null
        }

    val descriptionError: UiText?
        get() = if (description.length > MAX_DESCRIPTION) UiText.Res(R.string.form_description_too_long, listOf(MAX_DESCRIPTION)) else null

    /** False once 5 categories are chosen; the other chips are then disabled. */
    val canSelectMoreCategories: Boolean get() = selectedCategoryIds.size < MAX_CATEGORIES
}

/**
 * New / edit task logic.
 *
 * @param repository loads categories and the task, saves and deletes
 * @param taskId the task to edit, or [TaskForm.NEW_TASK] for a new one
 */
class TaskFormViewModel(private val repository: TasktionerRepository, private val taskId: Long) : ViewModel() {

    private val isEdit = taskId != TaskForm.NEW_TASK
    private val _state = MutableStateFlow(TaskFormUiState(isEdit = isEdit))
    val state: StateFlow<TaskFormUiState> = _state.asStateFlow()

    init {
        load()
    }

    /**
     * Loads the categories and (when editing) the task at the same time: `async` starts both requests
     * before waiting for either, so the form opens faster than loading them one after the other.
     */
    fun load() {
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val categoriesCall = async { repository.categories() }
            val taskCall = if (isEdit) async { repository.task(taskId) } else null
            val categories = categoriesCall.await()
            val task = taskCall?.await()
            when {
                categories is ApiResult.Failure -> _state.update { it.copy(loading = false, loadError = categories.error.message) }
                task is ApiResult.Failure -> _state.update { it.copy(loading = false, loadError = task.error.message) }
                else -> _state.update { state ->
                    val loadedCategories = (categories as ApiResult.Success).value
                    val loadedTask = (task as? ApiResult.Success)?.value
                    state.copy(
                        loading = false,
                        categories = loadedCategories,
                        title = loadedTask?.title ?: state.title,
                        description = loadedTask?.description ?: state.description,
                        dueDate = loadedTask?.dueDate ?: state.dueDate,
                        done = loadedTask?.done ?: state.done,
                        selectedCategoryIds = loadedTask?.categories?.map { it.id }?.toSet() ?: state.selectedCategoryIds,
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _state.update { it.copy(title = value, serverFieldErrors = it.serverFieldErrors - "title") }

    fun onDescriptionChange(value: String) = _state.update { it.copy(description = value) }

    fun onDueDateChange(isoDate: String?) = _state.update { it.copy(dueDate = isoDate) }

    fun onDoneChange(done: Boolean) = _state.update { it.copy(done = done) }

    /** Selects or unselects a category, never going over [MAX_CATEGORIES]. */
    fun toggleCategory(id: Long) = _state.update { state ->
        when {
            id in state.selectedCategoryIds -> state.copy(selectedCategoryIds = state.selectedCategoryIds - id)
            state.canSelectMoreCategories -> state.copy(selectedCategoryIds = state.selectedCategoryIds + id)
            else -> state
        }
    }

    /**
     * Validates, then creates or updates the task. On success [TaskFormUiState.finishedWith] is set
     * and the screen closes, confirming with that message.
     */
    fun save() {
        _state.update { it.copy(submitted = true, serverError = null, serverFieldErrors = emptyMap()) }
        val current = _state.value
        if (current.titleError != null || current.descriptionError != null || current.saving) return
        val request = TaskRequest(
            title = current.title.trim(),
            description = current.description.trim().ifBlank { null },
            dueDate = current.dueDate,
            done = current.done,
            categoryIds = current.selectedCategoryIds.toList(),
        )
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = if (isEdit) repository.updateTask(taskId, request) else repository.createTask(request)
            when (result) {
                is ApiResult.Success -> {
                    val message = if (isEdit) UiText.Res(R.string.form_saved) else UiText.Res(R.string.form_added, listOf(result.value.title))
                    _state.update { it.copy(saving = false, finishedWith = message) }
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(saving = false, serverError = result.error.message, serverFieldErrors = result.error.fieldErrors)
                }
            }
        }
    }

    /** Deletes the task being edited (only in edit mode; the screen asks for confirmation first). */
    fun delete() {
        if (!isEdit) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            when (val result = repository.deleteTask(taskId)) {
                is ApiResult.Success -> _state.update { it.copy(saving = false, finishedWith = UiText.Res(R.string.task_deleted)) }
                is ApiResult.Failure -> _state.update { it.copy(saving = false, serverError = result.error.message) }
            }
        }
    }
}
