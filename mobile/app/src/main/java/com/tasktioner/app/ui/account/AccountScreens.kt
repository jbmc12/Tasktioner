package com.tasktioner.app.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.R
import com.tasktioner.app.data.remote.FontSize
import com.tasktioner.app.data.remote.Profile
import com.tasktioner.app.data.remote.Theme
import com.tasktioner.app.ui.Avatars
import com.tasktioner.app.ui.appViewModel
import com.tasktioner.app.ui.asString
import com.tasktioner.app.ui.avatarImage
import com.tasktioner.app.ui.components.AppIcon
import com.tasktioner.app.ui.components.ConfirmDialog

/**
 * Account menu, as in the prototype: big avatar, username and the account options.
 *
 * @param profile the signed-in user's profile (null only for a moment while signing out)
 * @param onSignOut called after the user confirms; navigation clears the session and goes to sign in
 * @param onAccountDeleted called after the account was deleted (the session is already gone)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    profile: Profile?,
    onBack: () -> Unit,
    onOverview: () -> Unit,
    onPreferences: () -> Unit,
    onCategories: () -> Unit,
    onHelp: () -> Unit,
    onSignOut: () -> Unit,
    onAccountDeleted: () -> Unit,
) {
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var showDeleteAccount by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.account_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { AppIcon(R.drawable.ic_back, contentDescription = stringResource(R.string.action_back)) }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painterResource(avatarImage(profile?.avatar)),
                contentDescription = null,
                modifier = Modifier
                    .size(140.dp)
                    .clip(CircleShape)
                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
            )
            Text(profile?.username.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(profile?.email.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            MenuButton(R.drawable.ic_chart, stringResource(R.string.overview_title), onOverview)
            MenuButton(R.drawable.ic_palette, stringResource(R.string.account_preferences), onPreferences)
            MenuButton(R.drawable.ic_tag, stringResource(R.string.categories_title), onCategories)
            MenuButton(R.drawable.ic_help, stringResource(R.string.account_help_about), onHelp)
            MenuButton(R.drawable.ic_logout, stringResource(R.string.account_sign_out)) { confirmSignOut = true }
            // Set apart and in the error color, so it isn't tapped by mistake
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showDeleteAccount = true },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                AppIcon(R.drawable.ic_delete)
                Text(stringResource(R.string.account_delete), modifier = Modifier.padding(start = 12.dp))
            }
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    if (confirmSignOut) {
        ConfirmDialog(
            title = stringResource(R.string.account_sign_out_title),
            message = stringResource(R.string.account_sign_out_message),
            confirmLabel = stringResource(R.string.account_sign_out),
            destructive = false,
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
    if (showDeleteAccount) {
        DeleteAccountDialog(
            onDismiss = { showDeleteAccount = false },
            onDeleted = {
                showDeleteAccount = false
                onAccountDeleted()
            },
        )
    }
}

/** One 56 dp tall option of the account menu (big enough to tap easily). */
@Composable
private fun MenuButton(icon: Int, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(icon)
            Text(label, modifier = Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * Avatar, theme and text size — saved to the account through PUT /api/profile/preferences.
 * The same account on the web app gets the same preferences.
 *
 * @param onBack closes the screen
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreferencesScreen(onBack: () -> Unit) {
    val viewModel = appViewModel { PreferencesViewModel(it.repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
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
                title = { Text(stringResource(R.string.account_preferences)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { AppIcon(R.drawable.ic_back, contentDescription = stringResource(R.string.action_back)) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.prefs_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)

            Section(stringResource(R.string.prefs_avatar)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatars.forEach { option ->
                        val selected = option.key == state.avatar
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (selected) 3.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.selectable(selected = selected, role = Role.RadioButton) { viewModel.onAvatarChange(option.key) },
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(painterResource(option.drawable), contentDescription = null, modifier = Modifier.size(52.dp))
                                Text(stringResource(option.label), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Section(stringResource(R.string.prefs_theme)) {
                val themes = listOf(Theme.SYSTEM to R.string.prefs_theme_system, Theme.LIGHT to R.string.prefs_theme_light, Theme.DARK to R.string.prefs_theme_dark)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    themes.forEachIndexed { index, (theme, label) ->
                        SegmentedButton(
                            selected = state.theme == theme,
                            onClick = { viewModel.onThemeChange(theme) },
                            shape = SegmentedButtonDefaults.itemShape(index, themes.size),
                        ) { Text(stringResource(label)) }
                    }
                }
            }

            Section(stringResource(R.string.prefs_text_size)) {
                val sizes = listOf(FontSize.SMALL to R.string.prefs_size_small, FontSize.MEDIUM to R.string.prefs_size_medium, FontSize.LARGE to R.string.prefs_size_large)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    sizes.forEachIndexed { index, (size, label) ->
                        SegmentedButton(
                            selected = state.fontSize == size,
                            onClick = { viewModel.onFontSizeChange(size) },
                            shape = SegmentedButtonDefaults.itemShape(index, sizes.size),
                        ) { Text(stringResource(label)) }
                    }
                }
            }

            Button(
                onClick = viewModel::save,
                enabled = !state.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.form_saving), modifier = Modifier.padding(start = 8.dp))
                } else {
                    Text(stringResource(R.string.prefs_save))
                }
            }
        }
    }
}

/** A titled group of options on the preferences screen. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        content()
    }
}
