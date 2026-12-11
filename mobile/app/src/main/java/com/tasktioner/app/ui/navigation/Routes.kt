package com.tasktioner.app.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe destinations for Navigation Compose.
// Each route is a @Serializable class or object: its properties become the navigation arguments,
// and the compiler checks them (no "task/{id}" strings to get wrong).

/** Logo animation shown at start-up. */
@Serializable
data object Splash

/**
 * Sign-in screen. [sessionExpired] shows "your session expired" when the server rejected the token;
 * [accountDeleted] confirms that the account was just deleted.
 */
@Serializable
data class Login(val sessionExpired: Boolean = false, val accountDeleted: Boolean = false)

/** Create-account screen. */
@Serializable
data object Register

/** Task list: the home screen once signed in. */
@Serializable
data object Tasks

/** [taskId] = [NEW_TASK] opens an empty form; any other value edits that task. */
@Serializable
data class TaskForm(val taskId: Long = NEW_TASK) {
    companion object {
        const val NEW_TASK = -1L
    }
}

/** Progress at a glance: totals, completion, tasks per category, due this week. */
@Serializable
data object Overview

/** Manage categories. */
@Serializable
data object Categories

/** Profile summary with links to preferences, categories, help and sign out. */
@Serializable
data object Account

/** Avatar, theme and text size. */
@Serializable
data object Preferences

/** In-app help (the same topics as the web app's help pages). */
@Serializable
data object Help
