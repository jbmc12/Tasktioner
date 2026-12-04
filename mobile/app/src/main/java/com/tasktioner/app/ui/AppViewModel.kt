package com.tasktioner.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tasktioner.app.AppContainer

/**
 * Gives every composable access to the [AppContainer] without passing it through each function.
 * Provided once in MainActivity; "static" because the container never changes while the app runs.
 */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

/**
 * Creates (or reuses) a ViewModel that needs objects from the [AppContainer].
 *
 * The ViewModel survives screen rotation: `viewModel { }` only calls [create] the first time for each
 * navigation destination, and returns the same instance afterward.
 *
 * @param create builds the ViewModel from the container, for example `{ TasksViewModel(it.repository) }`
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = LocalAppContainer.current
    return viewModel { create(container) }
}
