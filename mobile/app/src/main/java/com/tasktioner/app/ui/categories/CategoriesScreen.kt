package com.tasktioner.app.ui.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.ui.CategoryImages
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.categoryImage
import com.tasktioner.app.ui.components.AppIcon
import com.tasktioner.app.ui.components.ConfirmDialog
import com.tasktioner.app.ui.components.EmptyState
import com.tasktioner.app.ui.components.ErrorState
import com.tasktioner.app.ui.components.LoadingState

/**
 * Manage categories: list with task counts, create / edit dialog and delete with confirmation.
 *
 * @param onBack closes the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(onBack: () -> Unit) {
    val viewModel = appViewModel { CategoriesViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    // The category waiting for delete confirmation; null = no dialog
    var pendingDelete by remember { mutableStateOf<Category?>(null) }

    val message = state.message?.asString()
    // Show each one-off message once, then tell the ViewModel so it isn't shown again after rotation
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.categories_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { AppIcon(R.drawable.ic_back, contentDescription = stringResource(R.string.action_back)) }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::startCreate,
                icon = { AppIcon(R.drawable.ic_add) },
                text = { Text(stringResource(R.string.categories_new)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            state.loading -> LoadingState(stringResource(R.string.loading), Modifier.padding(padding))
            state.loadError != null -> ErrorState(
                title = stringResource(R.string.categories_load_failed),
                message = state.loadError!!.asString(),
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding),
            )
            state.categories.isEmpty() -> EmptyState(
                R.drawable.ic_tag,
                stringResource(R.string.categories_empty),
                Modifier.padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        stringResource(R.string.categories_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(state.categories, key = { it.id }) { category ->
                    CategoryRow(category, onEdit = { viewModel.startEdit(category) }, onDelete = { pendingDelete = category })
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
        }
    }

    state.editor?.let { editor ->
        CategoryEditorDialog(
            editor = editor,
            onNameChange = viewModel::onNameChange,
            onImageChange = viewModel::onImageChange,
            onSave = viewModel::save,
            onDismiss = viewModel::closeEditor,
        )
    }

    pendingDelete?.let { category ->
        val count = category.taskCount.toInt()
        ConfirmDialog(
            title = stringResource(R.string.categories_delete_title, category.name),
            message = if (count > 0) {
                pluralStringResource(R.plurals.categories_delete_keeps_tasks, count, count)
            } else {
                stringResource(R.string.categories_delete_no_tasks)
            },
            confirmLabel = stringResource(R.string.categories_delete_confirm),
            onConfirm = {
                viewModel.delete(category)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

/** One category: picture, name, number of tasks, and edit / delete buttons. */
@Composable
private fun CategoryRow(category: Category, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(categoryImage(category.image)), contentDescription = null, modifier = Modifier.size(44.dp))
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(category.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.task_count, category.taskCount.toInt(), category.taskCount.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit) {
                AppIcon(R.drawable.ic_edit, contentDescription = stringResource(R.string.categories_edit_named, category.name))
            }
            IconButton(onClick = onDelete) {
                AppIcon(R.drawable.ic_delete, contentDescription = stringResource(R.string.categories_delete_named, category.name))
            }
        }
    }
}

/** Create / edit dialog: name field and a grid of pictures to choose from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    editor: CategoryEditor,
    onNameChange: (String) -> Unit,
    onImageChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val nameError = editor.nameError?.asString()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (editor.editingId == null) R.string.categories_new else R.string.categories_edit))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                editor.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
                OutlinedTextField(
                    value = editor.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.categories_name_label)) },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = if (nameError != null) {
                        { Text(nameError) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.categories_picture_label), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryImages.forEach { option ->
                        val selected = option.key == editor.image
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                if (selected) 3.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.selectable(selected = selected, role = Role.RadioButton) { onImageChange(option.key) },
                        ) {
                            Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(painterResource(option.drawable), contentDescription = null, modifier = Modifier.size(40.dp))
                                Text(stringResource(option.label), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !editor.saving) {
                Text(stringResource(if (editor.editingId == null) R.string.categories_add else R.string.form_save_changes))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
