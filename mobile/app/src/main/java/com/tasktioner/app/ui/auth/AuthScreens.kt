package com.tasktioner.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.ui.UiText
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.components.AppIcon

/**
 * Sign-in screen. Screens only draw the state and forward user actions; the logic lives in [LoginViewModel].
 *
 * @param sessionExpired true when the app came here because the server rejected the token; shows why
 * @param accountDeleted true right after the user deleted their account; confirms it
 * @param onSignedIn called once the session is saved
 * @param onCreateAccount opens the create-account screen
 * @param onHelp opens the help screen (available before signing in)
 */
@Composable
fun LoginScreen(
    sessionExpired: Boolean,
    accountDeleted: Boolean,
    onSignedIn: () -> Unit,
    onCreateAccount: () -> Unit,
    onHelp: () -> Unit,
) {
    val viewModel = appViewModel { LoginViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Navigation is a one-off side effect, so it runs in LaunchedEffect and not directly while drawing
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }

    val usernameError = state.usernameError?.asString()
    AuthLayout {
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.login_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (sessionExpired && state.error == null) {
            MessageBox(UiText.Res(R.string.error_session_expired), isError = false)
        }
        if (accountDeleted && state.error == null) {
            MessageBox(UiText.Res(R.string.login_account_deleted), isError = false)
        }
        state.error?.let { MessageBox(it, isError = true) }

        OutlinedTextField(
            value = state.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text(stringResource(R.string.field_username)) },
            singleLine = true,
            isError = usernameError != null,
            supportingText = if (usernameError != null) {
                { Text(usernameError) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = stringResource(R.string.field_password),
            error = state.passwordError,
            onDone = viewModel::submit,
        )
        SubmitButton(
            text = stringResource(R.string.login_submit),
            loadingText = stringResource(R.string.login_submitting),
            loading = state.loading,
            onClick = viewModel::submit,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.login_new_here), color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onCreateAccount) { Text(stringResource(R.string.login_create_account)) }
        }
        Text(
            stringResource(R.string.login_demo_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onHelp) {
            AppIcon(R.drawable.ic_help, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.help_and_faq), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/**
 * Create-account screen. All four fields are checked before sending (see [RegisterUiState]).
 *
 * @param onRegistered called once the account exists and the user is signed in
 * @param onBack returns to sign in
 */
@Composable
fun RegisterScreen(onRegistered: () -> Unit, onBack: () -> Unit) {
    val viewModel = appViewModel { RegisterViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onRegistered() }

    val emailError = state.emailError?.asString()
    AuthLayout {
        Text(stringResource(R.string.register_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.register_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.error?.let { MessageBox(it, isError = true) }

        OutlinedTextField(
            value = state.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text(stringResource(R.string.field_username)) },
            singleLine = true,
            isError = state.usernameError != null,
            supportingText = {
                Text(state.usernameError?.asString() ?: stringResource(R.string.register_username_hint))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text(stringResource(R.string.field_email)) },
            singleLine = true,
            isError = emailError != null,
            supportingText = if (emailError != null) {
                { Text(emailError) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = stringResource(R.string.field_password),
            error = state.passwordError,
            hint = stringResource(R.string.register_password_hint),
            imeAction = ImeAction.Next,
        )
        PasswordField(
            value = state.confirmPassword,
            onValueChange = viewModel::onConfirmChange,
            label = stringResource(R.string.field_repeat_password),
            error = state.confirmError,
            onDone = viewModel::submit,
        )
        SubmitButton(
            text = stringResource(R.string.register_submit),
            loadingText = stringResource(R.string.register_submitting),
            loading = state.loading,
            onClick = viewModel::submit,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.register_have_account), color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onBack) { Text(stringResource(R.string.login_submit)) }
        }
    }
}

/** Shared frame of the two auth screens: logo, centred column, scrollable so the keyboard never hides the button. */
@Composable
private fun AuthLayout(content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            ) {
                Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(56.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
            }
        }
    }
}

/**
 * Error or information box above the form, announced by TalkBack.
 *
 * @param isError red error style (true) or neutral information style (false)
 */
@Composable
private fun MessageBox(message: UiText, isError: Boolean) {
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Surface(
        color = container,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = if (isError) LiveRegionMode.Assertive else LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                painterResource(if (isError) R.drawable.ic_alert else R.drawable.ic_info),
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Text(message.asString(), color = content)
        }
    }
}

/**
 * Password input with a show / hide button. `internal` so the "Delete account" dialog can reuse it.
 *
 * @param error shown under the field instead of [hint] when present
 * @param imeAction what the keyboard's action key does (Next to move on, Done to submit)
 * @param onDone runs when the keyboard's Done key is pressed
 */
@Composable
internal fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: UiText?,
    hint: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onDone: () -> Unit = {},
) {
    // rememberSaveable: the show/hide choice survives rotation
    var visible by rememberSaveable { mutableStateOf(false) }
    val supporting = error?.asString() ?: hint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = if (supporting != null) {
            { Text(supporting) }
        } else {
            null
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                AppIcon(
                    if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                    contentDescription = stringResource(if (visible) R.string.password_hide else R.string.password_show),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Full-width button that shows a spinner and [loadingText] while the request runs, and can't be pressed twice. */
@Composable
private fun SubmitButton(text: String, loadingText: String, loading: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !loading,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(loadingText, modifier = Modifier.padding(start = 8.dp))
        } else {
            Text(text)
        }
    }
}
