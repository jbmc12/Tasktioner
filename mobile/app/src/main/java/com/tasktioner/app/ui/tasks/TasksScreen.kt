package com.tasktioner.app.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.data.remote.Task
import com.tasktioner.app.data.remote.TaskStatus
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.avatarImage
import com.tasktioner.app.ui.categoryImage
import com.tasktioner.app.ui.components.AppIcon
import com.tasktioner.app.ui.components.CategoryChip
import com.tasktioner.app.ui.components.ConfirmDialog
import com.tasktioner.app.ui.components.EmptyState
import com.tasktioner.app.ui.components.ErrorState
import com.tasktioner.app.ui.components.LoadingState
import com.tasktioner.app.ui.dueLabel
import com.tasktioner.app.ui.theme.LocalExtraColors
import com.tasktioner.app.ui.todayLabel

/**
 * Home screen: today's date, search, status and category filters, the task list and the "New task" button.
 *
 * @param avatar the user's avatar key, shown on the account button
 * @param onNewTask opens an empty task form
 * @param onEditTask opens the form for that task id
 * @param onAccount opens the account menu
 * @param onOverview opens the overview (progress) screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    avatar: String?,
    onNewTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onAccount: () -> Unit,
    onOverview: () -> Unit,
) {
    val viewModel = appViewModel { TasksViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    // The task waiting for delete confirmation; null = no dialog
    var pendingDelete by remember { mutableStateOf<Task?>(null) }

    // Runs each time the screen is shown again (e.g. back from the form), so the list is never stale
    LaunchedEffect(Unit) { viewModel.onScreenShown() }
    val message = state.message?.asString()
    // Show each one-off message once, then tell the ViewModel so it isn't shown again after rotation
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.messageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewTask,
                icon = { AppIcon(R.drawable.ic_add) },
                text = { Text(stringResource(R.string.task_new)) },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::pullToRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Header(avatar = avatar, onAccount = onAccount, onOverview = onOverview) }
                item {
                    SearchField(
                        text = state.filters.text,
                        tooLong = state.filters.searchTooLong,
                        onTextChange = viewModel::onTextChange,
                    )
                }
                item {
                    FilterRow(
                        filters = state.filters,
                        categories = state.categories,
                        onStatusChange = viewModel::onStatusChange,
                        onCategoryChange = viewModel::onCategoryChange,
                    )
                }
                item { ResultsBar(state = state, onClearFilters = viewModel::clearFilters) }

                when (val load = state.load) {
                    TasksLoad.Loading -> item { LoadingState(stringResource(R.string.tasks_searching)) }
                    is TasksLoad.Failed -> item {
                        ErrorState(
                            title = stringResource(R.string.tasks_load_failed),
                            message = load.message.asString(),
                            onRetry = viewModel::retry,
                        )
                    }
                    is TasksLoad.Loaded -> if (load.tasks.isEmpty()) {
                        item {
                            when {
                                load.filters.searchTooLong -> EmptyState(R.drawable.ic_search, stringResource(R.string.tasks_shorten_search))
                                load.filters.isFiltered -> EmptyState(R.drawable.ic_search, stringResource(R.string.tasks_no_matches)) {
                                    OutlinedButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.action_clear_filters)) }
                                }
                                else -> EmptyState(R.drawable.ic_check, stringResource(R.string.tasks_none_yet))
                            }
                        }
                    } else {
                        items(load.tasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                busy = task.id in state.busyTaskIds,
                                onToggle = { viewModel.toggleDone(task) },
                                onEdit = { onEditTask(task.id) },
                                onDelete = { pendingDelete = task },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(88.dp)) } // room for the "New task" button
            }
        }
    }

    pendingDelete?.let { task ->
        ConfirmDialog(
            title = stringResource(R.string.task_delete_title),
            message = stringResource(R.string.task_delete_message, task.title),
            confirmLabel = stringResource(R.string.task_delete_confirm),
            onConfirm = {
                viewModel.delete(task)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

/** Today's date, the overview button and the avatar button that opens the account menu. */
@Composable
private fun Header(avatar: String?, onAccount: () -> Unit, onOverview: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.tasks_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(todayLabel(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onOverview, modifier = Modifier.size(48.dp)) {
            AppIcon(R.drawable.ic_chart, contentDescription = stringResource(R.string.overview_open))
        }
        IconButton(onClick = onAccount, modifier = Modifier.size(56.dp)) {
            Image(
                painterResource(avatarImage(avatar)),
                contentDescription = stringResource(R.string.account_open),
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
            )
        }
    }
}

/**
 * Search by title. Shows a warning instead of searching when the text is longer than a title can be.
 *
 * @param tooLong true when the text is over [MAX_SEARCH_LENGTH] characters
 */
@Composable
private fun SearchField(text: String, tooLong: Boolean, onTextChange: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = { Text(stringResource(R.string.tasks_search_placeholder)) },
        leadingIcon = { AppIcon(R.drawable.ic_search) },
        trailingIcon = if (text.isNotEmpty()) {
            {
                IconButton(onClick = { onTextChange("") }) {
                    AppIcon(R.drawable.ic_close, contentDescription = stringResource(R.string.action_clear_search))
                }
            }
        } else {
            null
        },
        isError = tooLong,
        supportingText = if (tooLong) {
            { Text(stringResource(R.string.tasks_search_too_long, MAX_SEARCH_LENGTH)) }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    )
}

/** Status chips (All / Pending / Overdue / Done) and the category menu, in one row that scrolls sideways. */
@Composable
private fun FilterRow(
    filters: TaskFilters,
    categories: List<Category>,
    onStatusChange: (TaskStatus) -> Unit,
    onCategoryChange: (Long?) -> Unit,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val selectedCategory = categories.firstOrNull { it.id == filters.categoryId }
    val overdueColor = LocalExtraColors.current.overdue

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            FilterChip(
                selected = selectedCategory != null,
                onClick = { menuOpen = true },
                label = {
                    Text(stringResource(R.string.filter_category, selectedCategory?.name ?: stringResource(R.string.status_all)))
                },
                leadingIcon = { AppIcon(R.drawable.ic_tag, modifier = Modifier.size(18.dp)) },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.status_all)) },
                    onClick = {
                        onCategoryChange(null)
                        menuOpen = false
                    },
                )
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.name) },
                        leadingIcon = {
                            Image(painterResource(categoryImage(category.image)), contentDescription = null, modifier = Modifier.size(24.dp))
                        },
                        onClick = {
                            onCategoryChange(category.id)
                            menuOpen = false
                        },
                    )
                }
            }
        }
        TaskStatus.entries.forEach { status ->
            val selected = filters.status == status
            val isOverdue = status == TaskStatus.OVERDUE
            FilterChip(
                selected = selected,
                onClick = { onStatusChange(status) },
                label = { Text(stringResource(status.label)) },
                leadingIcon = if (isOverdue) {
                    { AppIcon(R.drawable.ic_clock, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                colors = if (isOverdue) {
                    FilterChipDefaults.filterChipColors(labelColor = overdueColor, iconColor = overdueColor)
                } else {
                    FilterChipDefaults.filterChipColors()
                },
            )
        }
    }
}

/** "1 result for “pg” in Overdue" + Clear filters. Announced by screen readers when it changes. */
@Composable
private fun ResultsBar(state: TasksUiState, onClearFilters: () -> Unit) {
    val load = state.load as? TasksLoad.Loaded ?: return
    val filters = load.filters
    val count = load.tasks.size
    val parts = buildList {
        add(
            when {
                filters.isFiltered && count == 1 -> stringResource(R.string.summary_results_one, count)
                filters.isFiltered -> stringResource(R.string.summary_results_many, count)
                count == 1 -> stringResource(R.string.summary_tasks_one, count)
                else -> stringResource(R.string.summary_tasks_many, count)
            },
        )
        if (filters.text.isNotBlank()) add(stringResource(R.string.summary_for, filters.text.trim()))
        if (filters.status != TaskStatus.ALL) add(stringResource(R.string.summary_in, stringResource(filters.status.label)))
        state.categories.firstOrNull { it.id == filters.categoryId }?.let { add("· ${it.name}") }
    }
    val overdue = load.tasks.count { it.overdue }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(parts.joinToString(" "), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (!filters.isFiltered && overdue > 0) {
            Text(
                stringResource(R.string.summary_overdue, overdue),
                color = LocalExtraColors.current.overdue,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        if (filters.isFiltered && count > 0) {
            TextButton(onClick = onClearFilters) { Text(stringResource(R.string.action_clear_filters)) }
        }
    }
}

/**
 * One task: checkbox, picture of its first category, title, due label and category chips.
 * Overdue is shown with color, an icon and text, so it doesn't depend on seeing colors.
 *
 * @param busy true while a request for this task runs; disables the checkbox and delete button
 * @param onEdit tapping the card opens the form
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(task: Task, busy: Boolean, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val extra = LocalExtraColors.current
    val doneDescription = stringResource(R.string.task_done_checkbox, task.title)
    Card(
        onClick = onEdit,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, if (task.overdue) extra.overdue.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
            Checkbox(
                checked = task.done,
                onCheckedChange = { onToggle() },
                enabled = !busy,
                modifier = Modifier.semantics { contentDescription = doneDescription },
            )
            Image(
                painterResource(categoryImage(task.categories.firstOrNull()?.image)),
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 4.dp, end = 12.dp)
                    .size(40.dp),
            )
            Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                task.description?.takeIf { it.isNotBlank() }?.let { description ->
                    TaskDescription(description, taskId = task.id)
                }
                when {
                    task.overdue -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_clock), contentDescription = null, tint = extra.overdue, modifier = Modifier.size(14.dp))
                        Text(
                            dueLabel(task).asString(),
                            color = extra.overdue,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    task.done -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = extra.success, modifier = Modifier.size(14.dp))
                        Text(
                            stringResource(R.string.status_done),
                            color = extra.success,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    else -> Text(dueLabel(task).asString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (task.categories.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        task.categories.forEach { CategoryChip(it) }
                    }
                }
            }
            IconButton(onClick = onDelete, enabled = !busy) {
                AppIcon(R.drawable.ic_delete, contentDescription = stringResource(R.string.task_delete_named, task.title))
            }
        }
    }
}

/** The string resource for each status filter chip. */
val TaskStatus.label: Int
    get() = when (this) {
        TaskStatus.ALL -> R.string.status_all
        TaskStatus.PENDING -> R.string.status_pending
        TaskStatus.OVERDUE -> R.string.status_overdue
        TaskStatus.DONE -> R.string.status_done
    }

/**
 * The task's description under its title, cut to 3 lines. "Show more" only appears when the text really is cut
 * (Compose measures it in onTextLayout) and shows the whole description in place, without opening the form.
 *
 * @param taskId keys the saved state, so each card remembers its own expanded / collapsed state
 */
@Composable
private fun TaskDescription(description: String, taskId: Long) {
    var expanded by rememberSaveable(taskId) { mutableStateOf(false) }
    var cut by remember(description) { mutableStateOf(false) }
    Text(
        description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = if (expanded) Int.MAX_VALUE else 3,
        overflow = TextOverflow.Ellipsis,
        // Only measured while collapsed: once expanded nothing is cut, but "Show less" must stay
        onTextLayout = { result -> if (!expanded) cut = result.hasVisualOverflow },
    )
    if (cut || expanded) {
        TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(horizontal = 0.dp)) {
            Text(stringResource(if (expanded) R.string.task_show_less else R.string.task_show_more))
        }
    }
}
