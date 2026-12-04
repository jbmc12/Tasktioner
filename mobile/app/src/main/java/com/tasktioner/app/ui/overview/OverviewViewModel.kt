package com.tasktioner.app.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tasktioner.app.data.ApiResult
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.data.remote.Task
import com.tasktioner.app.data.remote.TaskStatus
import com.tasktioner.app.ui.UiText
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * One bar of the "tasks per category" chart.
 *
 * @property fractionOfMax the bar's length compared with the biggest category (that one is 1.0)
 */
data class CategoryBar(val category: Category, val done: Int, val pending: Int, val fractionOfMax: Float) {
    /** Tasks in this category, done or not. */
    val total: Int get() = done + pending
}

/**
 * Every number on the overview screen, calculated from the user's tasks and categories.
 * The same rules as the web app's overview page, so both show the same numbers.
 *
 * @property completionPercent tasks done out of all tasks, rounded (0 when there are no tasks)
 * @property bars done and pending tasks per category, biggest first
 * @property dueThisWeek pending tasks due from today to 7 days ahead, soonest first
 */
data class OverviewStats(
    val total: Int,
    val done: Int,
    val pending: Int,
    val overdue: Int,
    val completionPercent: Int,
    val bars: List<CategoryBar>,
    val dueThisWeek: List<Task>,
) {
    companion object {
        /**
         * Calculates the overview. A task in two categories counts in both bars:
         * that is what the many-to-many relationship means.
         *
         * @param today the current date (a parameter so it can be fixed in tests)
         */
        fun from(tasks: List<Task>, categories: List<Category>, today: LocalDate = LocalDate.now()): OverviewStats {
            val done = tasks.count { it.done }
            val rows = categories.map { category ->
                val inCategory = tasks.filter { task -> task.categories.any { it.id == category.id } }
                val doneInCategory = inCategory.count { it.done }
                CategoryBar(category, doneInCategory, inCategory.size - doneInCategory, 0f)
            }
            // The biggest category fills the whole width; coerceAtLeast(1) avoids dividing by zero
            val max = (rows.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
            val bars = rows
                .map { it.copy(fractionOfMax = it.total.toFloat() / max) }
                .sortedByDescending { it.total }
            val dueThisWeek = tasks
                .filter { !it.done && it.dueDate != null }
                .filter { ChronoUnit.DAYS.between(today, LocalDate.parse(it.dueDate)) in 0..7 }
                // yyyy-MM-dd strings sort in date order
                .sortedBy { it.dueDate }
            return OverviewStats(
                total = tasks.size,
                done = done,
                pending = tasks.size - done,
                overdue = tasks.count { it.overdue },
                completionPercent = if (tasks.isEmpty()) 0 else (done * 100f / tasks.size).roundToInt(),
                bars = bars,
                dueThisWeek = dueThisWeek,
            )
        }
    }
}

/**
 * Everything the overview screen shows.
 *
 * @property stats null until the first load succeeds
 * @property loadError message when loading failed
 */
data class OverviewUiState(
    val loading: Boolean = true,
    val stats: OverviewStats? = null,
    val loadError: UiText? = null,
)

/**
 * Loads all tasks and categories and turns them into [OverviewStats].
 *
 * @param repository the API
 */
class OverviewViewModel(private val repository: TasktionerRepository) : ViewModel() {

    private val _state = MutableStateFlow(OverviewUiState())

    /** The screen collects this and redraws when it changes. */
    val state: StateFlow<OverviewUiState> = _state.asStateFlow()

    init {
        load()
    }

    /**
     * Loads tasks and categories at the same time (`async` starts both requests before waiting for either).
     * Also used by the "Try again" button.
     */
    fun load() {
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val tasksCall = async { repository.searchTasks("", TaskStatus.ALL, null) }
            val categoriesCall = async { repository.categories() }
            val tasks = tasksCall.await()
            val categories = categoriesCall.await()
            _state.update {
                when {
                    tasks is ApiResult.Failure -> it.copy(loading = false, loadError = tasks.error.message)
                    categories is ApiResult.Failure -> it.copy(loading = false, loadError = categories.error.message)
                    tasks is ApiResult.Success && categories is ApiResult.Success ->
                        it.copy(loading = false, stats = OverviewStats.from(tasks.value, categories.value))
                    else -> it
                }
            }
        }
    }
}
