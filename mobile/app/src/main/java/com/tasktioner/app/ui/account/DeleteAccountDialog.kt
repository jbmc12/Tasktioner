package com.tasktioner.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.auth.PasswordField

/**
 * "Delete your account?" dialog: explains what will be lost, asks for the password and deletes.
 * The confirm button is red and says what it does, so it can't be mistaken for an "OK".
 *
 * @param onDismiss closes the dialog without deleting (Cancel, Back or tapping outside)
 * @param onDeleted called once the account is deleted and the session removed
 */
@Composable
fun DeleteAccountDialog(onDismiss: () -> Unit, onDeleted: () -> Unit) {
    val viewModel = appViewModel { DeleteAccountViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.deleted) { if (state.deleted) onDeleted() }

    val close = {
        // While the request runs the dialog stays open: the result must not be lost
        if (!state.deleting) {
            viewModel.reset()
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.account_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.account_delete_message))
                state.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
                PasswordField(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = stringResource(R.string.account_delete_password),
                    error = state.passwordError,
                    imeAction = ImeAction.Done,
                    onDone = viewModel::delete,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = viewModel::delete,
                enabled = !state.deleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                if (state.deleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError,
                    )
                    Text(stringResource(R.string.account_deleting), modifier = Modifier.padding(start = 8.dp))
                } else {
                    Text(stringResource(R.string.account_delete))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = close, enabled = !state.deleting) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
