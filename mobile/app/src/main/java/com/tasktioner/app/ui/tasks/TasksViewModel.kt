package com.tasktioner.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasktioner.app.R
import com.tasktioner.app.data.ApiResult
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.data.remote.Task
import com.tasktioner.app.data.remote.TaskStatus
import com.tasktioner.app.ui.UiText
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Searches longer than a title can be can't match anything, so they aren't sent. */
const val MAX_SEARCH_LENGTH = 120

/**
 * The three filters of the task list. They combine: text AND status AND category.
 *
 * @property text part of the title
 * @property categoryId null = any category
 */
data class TaskFilters(
    val text: String = "",
    val status: TaskStatus = TaskStatus.ALL,
    val categoryId: Long? = null,
) {
    /** True when any filter is set; shows the "Clear filters" button. */
    val isFiltered: Boolean get() = text.isNotBlank() || status != TaskStatus.ALL || categoryId != null
    val searchTooLong: Boolean get() = text.length > MAX_SEARCH_LENGTH
}

/** The list always remembers which filters produced it, so the summary never describes another search. */
sealed interface TasksLoad {
    /** First load, or a new search (not pull-to-refresh, which keeps the list on screen). */
    data object Loading : TasksLoad
    /** The results and the filters that produced them. */
    data class Loaded(val tasks: List<Task>, val filters: TaskFilters) : TasksLoad
    /** The search failed; the screen shows the message and a retry button. */
    data class Failed(val message: UiText) : TasksLoad
}

/**
 * Everything the task list shows.
 *
 * @property filters what is selected in the filter controls right now
 * @property load the list's state (loading, loaded or failed)
 * @property categories for the category filter menu
 * @property busyTaskIds tasks with a request running; their checkbox is disabled meanwhile
 * @property message one-off snack bar text
 */
data class TasksUiState(
    val filters: TaskFilters = TaskFilters(),
    val load: TasksLoad = TasksLoad.Loading,
    val categories: List<Category> = emptyList(),
    val busyTaskIds: Set<Long> = emptySet(),
    val refreshing: Boolean = false,
    val message: UiText? = null,
)

/**
 * Task list logic: search and filters (run on the backend), tick / untick, delete and refresh.
 *
 * @param repository the API
 */
@OptIn(FlowPreview::class)
class TasksViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(TasksUiState())
    val state: StateFlow<TasksUiState> = _state.asStateFlow()

    // The search pipeline in init listens to these two flows
    private val filters = MutableStateFlow(TaskFilters())
    // Bumping this number re-runs the current search (retry, refresh) without changing the filters
    private val reloads = MutableStateFlow(0)
    private var loadedOnce = false

    init {
        // Every filter change runs a new search on the backend; a newer search cancels the older one.
        viewModelScope.launch {
            combine(filters, reloads) { current, _ -> current }
                // Waits until the user stops typing for 250 ms, so one search is sent instead of one per letter
                .debounce(250)
                // collectLatest cancels a search that is still running when a newer one starts
                .collectLatest { current -> search(current) }
        }
        loadCategories()
    }

    /** Search text changed (the search runs after to debounce). */
    fun onTextChange(text: String) = setFilters(filters.value.copy(text = text))

    /** Status chip changed. */
    fun onStatusChange(status: TaskStatus) = setFilters(filters.value.copy(status = status))

    /** Category filter changed; null = any category. */
    fun onCategoryChange(categoryId: Long?) = setFilters(filters.value.copy(categoryId = categoryId))

    /** Back to all tasks. */
    fun clearFilters() = setFilters(TaskFilters())

    /** Runs the same search again after an error. */
    fun retry() = reloads.update { it + 1 }

    /** Pull-to-refresh: reloads tasks and categories while the current list stays visible. */
    fun pullToRefresh() {
        _state.update { it.copy(refreshing = true) }
        loadCategories()
        reloads.update { it + 1 }
    }

    /** Coming back from the task form or categories: show the latest data. */
    fun onScreenShown() {
        if (loadedOnce) {
            loadCategories()
            reloads.update { it + 1 }
        }
    }

    /**
     * Ticks or unticks a task. The change is shown at once (optimistic update) and undone if the server fails,
     * so the checkbox feels instant even on a slow connection.
     */
    fun toggleDone(task: Task) {
        val done = !task.done
        setBusy(task.id, true)
        replaceTask(task.copy(done = done, overdue = if (done) false else task.overdue)) // optimistic
        viewModelScope.launch {
            when (val result = repository.setDone(task.id, done)) {
                is ApiResult.Success -> {
                    replaceTask(result.value)
                    val text = if (done) R.string.task_marked_done else R.string.task_marked_pending
                    showMessage(UiText.Res(text, listOf(result.value.title)))
                }
                is ApiResult.Failure -> {
                    replaceTask(task) // undo
                    showMessage(UiText.Res(R.string.task_update_failed))
                }
            }
            setBusy(task.id, false)
        }
    }

    /** Deletes a task and removes it from the list without reloading. */
    fun delete(task: Task) {
        setBusy(task.id, true)
        viewModelScope.launch {
            when (repository.deleteTask(task.id)) {
                is ApiResult.Success -> {
                    _state.update { state ->
                        val load = state.load
                        if (load is TasksLoad.Loaded) state.copy(load = load.copy(tasks = load.tasks.filterNot { it.id == task.id })) else state
                    }
                    showMessage(UiText.Res(R.string.task_deleted))
                }
                is ApiResult.Failure -> showMessage(UiText.Res(R.string.task_delete_failed))
            }
            setBusy(task.id, false)
        }
    }

    /** Called after the snack bar is shown. */
    fun messageShown() = _state.update { it.copy(message = null) }

    private fun setFilters(new: TaskFilters) {
        filters.value = new
        _state.update { it.copy(filters = new) }
    }

    /** Runs one search and stores the result together with the filters that produced it. */
    private suspend fun search(current: TaskFilters) {
        if (current.searchTooLong) {
            _state.update { it.copy(load = TasksLoad.Loaded(emptyList(), current), refreshing = false) }
            return
        }
        if (!_state.value.refreshing) {
            _state.update { it.copy(load = TasksLoad.Loading) }
        }
        val load = when (val result = repository.searchTasks(current.text, current.status, current.categoryId)) {
            is ApiResult.Success -> TasksLoad.Loaded(result.value, current)
            is ApiResult.Failure -> TasksLoad.Failed(result.error.message)
        }
        loadedOnce = true
        _state.update { it.copy(load = load, refreshing = false) }
    }

    /** Loads the categories for the filter menu. A failure is ignored: the list still works without the menu. */
    private fun loadCategories() {
        viewModelScope.launch {
            val result = repository.categories()
            if (result is ApiResult.Success) {
                _state.update { it.copy(categories = result.value) }
            }
        }
    }

    /** Swaps one task in the loaded list for a newer version. */
    private fun replaceTask(updated: Task) = _state.update { state ->
        val load = state.load
        if (load is TasksLoad.Loaded) {
            state.copy(load = load.copy(tasks = load.tasks.map { if (it.id == updated.id) updated else it }))
        } else {
            state
        }
    }

    /** Marks a task as having a request in progress (or not). */
    private fun setBusy(id: Long, busy: Boolean) =
        _state.update { it.copy(busyTaskIds = if (busy) it.busyTaskIds + id else it.busyTaskIds - id) }

    private fun showMessage(message: UiText) = _state.update { it.copy(message = message) }
}
