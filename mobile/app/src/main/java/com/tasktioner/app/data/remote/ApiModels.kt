package com.tasktioner.app.data.remote

import kotlinx.serialization.Serializable

// JSON exchanged with the Spring Boot API. Field names match the backend's DTO records exactly.

/** Color theme saved in the profile. SYSTEM follows the phone's dark mode setting. */
@Serializable
enum class Theme { SYSTEM, LIGHT, DARK }

/** Text size saved in the profile. Applied by scaling the typography in [com.tasktioner.app.ui.theme.TasktionerTheme]. */
@Serializable
enum class FontSize { SMALL, MEDIUM, LARGE }

/** Values of the "status" filter in GET /api/tasks. */
@Serializable
enum class TaskStatus { ALL, PENDING, OVERDUE, DONE }

/** Body of POST /api/auth/login. */
@Serializable
data class LoginRequest(val username: String, val password: String)

/** Body of POST /api/auth/register. */
@Serializable
data class RegisterRequest(val username: String, val email: String, val password: String)

/** Answer to sign in / register: the JWT, when it expires (ISO-8601) and the user's profile. */
@Serializable
data class AuthResponse(val token: String, val expiresAt: String, val user: Profile)

/** The signed-in user's profile. [avatar] is a key from [com.tasktioner.app.ui.Catalog], not an image URL. */
@Serializable
data class Profile(
    val id: Long,
    val username: String,
    val email: String,
    val avatar: String,
    val theme: Theme,
    val fontSize: FontSize,
    val createdAt: String,
)

/** Body of PUT /api/profile/preferences. */
@Serializable
data class PreferencesRequest(val avatar: String, val theme: Theme, val fontSize: FontSize)

/** Body of DELETE /api/profile: the password, typed again to confirm. */
@Serializable
data class DeleteAccountRequest(val password: String)

/** The short form of a category shown on a task. */
@Serializable
data class CategorySummary(val id: Long, val name: String, val image: String)

/** A category with the number of tasks linked to it (the many-to-many seen from the category side). */
@Serializable
data class Category(val id: Long, val name: String, val image: String, val taskCount: Long)

/** Body of POST and PUT /api/categories. [image] is a picture key from the catalog. */
@Serializable
data class CategoryRequest(val name: String, val image: String)

/**
 * A task as returned by the API. Dates stay as strings and are parsed only where they are shown (see Dates.kt).
 * [overdue] is calculated by the server, so web and mobile always agree.
 */
@Serializable
data class Task(
    val id: Long,
    val title: String,
    val description: String? = null,
    val dueDate: String? = null, // yyyy-MM-dd
    val done: Boolean,
    val overdue: Boolean,
    val createdAt: String,
    val categories: List<CategorySummary> = emptyList(),
)

/** Body of POST /api/tasks and PUT /api/tasks/{id}. [dueDate] is yyyy-MM-dd or null. */
@Serializable
data class TaskRequest(
    val title: String,
    val description: String?,
    val dueDate: String?,
    val done: Boolean,
    val categoryIds: List<Long>,
)

/** Body of PATCH /api/tasks/{id}/done. */
@Serializable
data class DoneRequest(val done: Boolean)

/** Error body sent by the backend for every failure (RFC 9457 problem detail). */
@Serializable
data class ProblemDetail(
    val status: Int? = null,
    val detail: String? = null,
    val errors: Map<String, String> = emptyMap(),
)
