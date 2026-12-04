package com.tasktioner.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Text that ViewModels hand to the UI without needing a Context:
 * either a string resource (translatable) or a message that came from the server.
 */
sealed interface UiText {
    /**
     * A string resource, with optional format arguments.
     *
     * @property id the R.string id
     * @property args values for %1$s, %1$d... placeholders
     */
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    /** Text that is already final, such as an error message written by the backend. */
    data class Raw(val text: String) : UiText
}

/** Turns the text into a String inside a composable (where resources are available). */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Res -> stringResource(id, *args.toTypedArray())
    is UiText.Raw -> text
}
