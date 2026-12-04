package com.tasktioner.app.ui.taskform

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.categoryImage
import com.tasktioner.app.ui.components.AppIcon
import com.tasktioner.app.ui.components.ConfirmDialog
import com.tasktioner.app.ui.components.ErrorState
import com.tasktioner.app.ui.components.LoadingState
import com.tasktioner.app.ui.formatForField
import com.tasktioner.app.ui.isoDateToUtcMillis
import com.tasktioner.app.ui.utcMillisToIsoDate

/**
 * New / edit task form: title, description, due date, done and up to 5 categories.
 *
 * @param taskId the task to edit, or [com.tasktioner.app.ui.navigation.TaskForm.NEW_TASK]
 * @param onClose returns to the list (after saving, deleting or pressing back)
 * @param onManageCategories opens the categories screen, for when the right category doesn't exist yet
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskFormScreen(taskId: Long, onClose: () -> Unit, onManageCategories: () -> Unit) {
    val viewModel = appViewModel { TaskFormViewModel(it.repository, taskId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val finishedMessage = state.finishedWith?.asString()
    // Saved or deleted: confirm with a Toast (it stays visible after the screen closes) and go back
    LaunchedEffect(finishedMessage) {
        if (finishedMessage != null) {
            Toast.makeText(context, finishedMessage, Toast.LENGTH_SHORT).show()
            onClose()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(if (state.isEdit) R.string.form_edit_title else R.string.form_new_title)) },
                navigationIcon = {
                    IconButton(onClick = onClose) { AppIcon(R.drawable.ic_back, contentDescription = stringResource(R.string.action_back)) }
                },
                actions = {
                    if (state.isEdit && !state.loading && state.loadError == null) {
                        IconButton(onClick = { confirmDelete = true }, enabled = !state.saving) {
                            AppIcon(R.drawable.ic_delete, contentDescription = stringResource(R.string.task_delete_confirm))
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!state.loading && state.loadError == null) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Button(
                        onClick = viewModel::save,
                        enabled = !state.saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(16.dp)
                            .height(52.dp),
                    ) {
                        if (state.saving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.form_saving), modifier = Modifier.padding(start = 8.dp))
                        } else {
                            Text(stringResource(if (state.isEdit) R.string.form_save_changes else R.string.form_add_task))
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            state.loading -> LoadingState(stringResource(R.string.loading), Modifier.padding(padding))
            state.loadError != null -> ErrorState(
                title = stringResource(R.string.form_load_failed),
                message = state.loadError!!.asString(),
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding),
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                state.serverError?.let { error ->
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(error.asString(), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                val titleError = state.titleError?.asString()
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    label = { Text(stringResource(R.string.form_title_label)) },
                    placeholder = { Text(stringResource(R.string.form_title_placeholder)) },
                    singleLine = true,
                    isError = titleError != null,
                    supportingText = if (titleError != null) {
                        { Text(titleError) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )

                val descriptionError = state.descriptionError?.asString()
                OutlinedTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = { Text(stringResource(R.string.form_description_label)) },
                    placeholder = { Text(stringResource(R.string.form_description_placeholder)) },
                    minLines = 3,
                    isError = descriptionError != null,
                    supportingText = { Text(descriptionError ?: "${state.description.length} / $MAX_DESCRIPTION") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.form_categories_label, MAX_CATEGORIES),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.categories.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.form_no_categories), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            TextButton(onClick = onManageCategories) { Text(stringResource(R.string.form_create_category)) }
                        }
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.categories.forEach { category ->
                                val selected = category.id in state.selectedCategoryIds
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.toggleCategory(category.id) },
                                    enabled = selected || state.canSelectMoreCategories,
                                    label = { Text(category.name) },
                                    leadingIcon = {
                                        Image(painterResource(categoryImage(category.image)), contentDescription = null, modifier = Modifier.size(22.dp))
                                    },
                                )
                            }
                        }
                    }
                }

                // Read-only field that opens the date picker
                Box {
                    OutlinedTextField(
                        value = state.dueDate?.let(::formatForField).orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.form_due_label)) },
                        placeholder = { Text(stringResource(R.string.form_due_placeholder)) },
                        trailingIcon = { AppIcon(R.drawable.ic_calendar) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(
                                onClickLabel = stringResource(R.string.form_pick_date),
                                role = Role.Button,
                            ) { showDatePicker = true },
                    )
                }
                if (state.dueDate != null) {
                    TextButton(onClick = { viewModel.onDueDateChange(null) }) {
                        AppIcon(R.drawable.ic_close, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.form_remove_date), modifier = Modifier.padding(start = 6.dp))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Checkbox) { viewModel.onDoneChange(!state.done) },
                ) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.form_mark_done), modifier = Modifier.weight(1f))
                        Checkbox(checked = state.done, onCheckedChange = null)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        // Opens on the current due date, if there is one
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = state.dueDate?.let(::isoDateToUtcMillis))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { viewModel.onDueDateChange(utcMillisToIsoDate(it)) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.task_delete_title),
            message = stringResource(R.string.task_delete_message, state.title),
            confirmLabel = stringResource(R.string.task_delete_confirm),
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
