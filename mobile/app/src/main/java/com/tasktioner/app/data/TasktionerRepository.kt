package com.tasktioner.app.data

import com.tasktioner.app.R
import com.tasktioner.app.data.remote.Category
import com.tasktioner.app.data.remote.CategoryRequest
import com.tasktioner.app.data.remote.DeleteAccountRequest
import com.tasktioner.app.data.remote.DoneRequest
import com.tasktioner.app.data.remote.LoginRequest
import com.tasktioner.app.data.remote.PreferencesRequest
import com.tasktioner.app.data.remote.ProblemDetail
import com.tasktioner.app.data.remote.Profile
import com.tasktioner.app.data.remote.RegisterRequest
import com.tasktioner.app.data.remote.Task
import com.tasktioner.app.data.remote.TaskRequest
import com.tasktioner.app.data.remote.TaskStatus
import com.tasktioner.app.data.remote.TasktionerApi
import com.tasktioner.app.ui.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * A failed request, ready to show.
 *
 * @property status the HTTP status, or 0 when the server couldn't be reached
 * @property message a message the user can act on
 * @property fieldErrors per-field messages from a 400 response (field name -> message), shown under form inputs
 */
data class AppError(
    val status: Int,
    val message: UiText,
    val fieldErrors: Map<String, String> = emptyMap(),
)

/**
 * The result of an API call: either [Success] with a value or [Failure] with an [AppError].
 * ViewModels use `when` on it instead of try/catch, and the compiler checks that both cases are handled.
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: AppError) : ApiResult<Nothing>
}

/**
 * The only way the UI talks to the backend. Every call goes through [call], so network failures and HTTP
 * errors are turned into user-facing messages in one place, and sign in / profile changes update the [SessionStore].
 *
 * @param api the Retrofit interface
 * @param sessionStore where the session is saved
 * @param json used to read error bodies
 */
class TasktionerRepository(
    private val api: TasktionerApi,
    private val sessionStore: SessionStore,
    private val json: Json,
) {
    /** The current session (see [SessionStore.session]). */
    val session get() = sessionStore.session

    /**
     * Signs in and saves the session.
     *
     * @return the user's profile, or a failure (wrong credentials give the backend's message)
     */
    suspend fun login(username: String, password: String): ApiResult<Profile> =
        call(isAuthCall = true) { api.login(LoginRequest(username.trim(), password)) }
            .onSuccess { sessionStore.start(it) }
            .map { it.user }

    /**
     * Creates an account, then signs in with it straight away.
     *
     * @return the new user's profile, or a failure (for example 409 when the username is taken)
     */
    suspend fun register(username: String, email: String, password: String): ApiResult<Profile> =
        call(isAuthCall = true) { api.register(RegisterRequest(username.trim(), email.trim(), password)) }
            .onSuccess { sessionStore.start(it) }
            .map { it.user }

    /** Reloads the profile from the server and stores it. */
    suspend fun refreshProfile(): ApiResult<Profile> =
        call { api.profile() }.onSuccess { sessionStore.updateProfile(it) }

    /** Saves avatar, theme and text size; the stored profile is updated so the app restyles immediately. */
    suspend fun savePreferences(request: PreferencesRequest): ApiResult<Profile> =
        call { api.updatePreferences(request) }.onSuccess { sessionStore.updateProfile(it) }

    /**
     * Deletes the account with all its tasks and categories, then removes the session from the device.
     *
     * @param password the account's password, typed again to confirm
     * @return success, or a failure whose `fieldErrors["password"]` says the password is wrong (400)
     */
    suspend fun deleteAccount(password: String): ApiResult<Unit> =
        call { api.deleteAccount(DeleteAccountRequest(password)).orThrow() }.onSuccess { sessionStore.clear() }

    /**
     * Searches the user's tasks. The filtering happens on the backend.
     *
     * @param text part of the title; blank means no text filter (the parameter is left out of the URL)
     * @param status ALL, PENDING, OVERDUE or DONE
     * @param categoryId only tasks in this category, or null for any
     */
    suspend fun searchTasks(text: String, status: TaskStatus, categoryId: Long?): ApiResult<List<Task>> =
        call { api.tasks(text.trim().ifBlank { null }, status, categoryId) }

    /** Loads one task (used by the edit form). */
    suspend fun task(id: Long): ApiResult<Task> = call { api.task(id) }

    /** Creates a task. */
    suspend fun createTask(request: TaskRequest): ApiResult<Task> = call { api.createTask(request) }

    /** Replaces every editable field of a task. */
    suspend fun updateTask(id: Long, request: TaskRequest): ApiResult<Task> = call { api.updateTask(id, request) }

    /** Ticks or unticks a task (PATCH, only the done state changes). */
    suspend fun setDone(id: Long, done: Boolean): ApiResult<Task> = call { api.setDone(id, DoneRequest(done)) }

    /** Deletes a task. The backend answers 204 with no body, so the Response is checked by hand. */
    suspend fun deleteTask(id: Long): ApiResult<Unit> = call { api.deleteTask(id).orThrow() }

    /** Loads the user's categories, each with its number of tasks. */
    suspend fun categories(): ApiResult<List<Category>> = call { api.categories() }

    /** Creates a category (409 if the name is already used). */
    suspend fun createCategory(name: String, image: String): ApiResult<Category> =
        call { api.createCategory(CategoryRequest(name.trim(), image)) }

    /** Renames a category or changes its picture. */
    suspend fun updateCategory(id: Long, name: String, image: String): ApiResult<Category> =
        call { api.updateCategory(id, CategoryRequest(name.trim(), image)) }

    /** Deletes a category. Its tasks are kept, they just lose that category. */
    suspend fun deleteCategory(id: Long): ApiResult<Unit> = call { api.deleteCategory(id).orThrow() }

    /**
     * Runs one API call and turns any failure into [ApiResult.Failure].
     *
     * [CancellationException] is re-thrown on purpose: it means the screen was closed (its coroutine scope was
     * canceled), which is not an error and must not be reported to the user.
     *
     * @param isAuthCall true for sign in / register, where 401 means "wrong credentials" instead of "session expired"
     * @param block the Retrofit call
     */
    private suspend fun <T> call(isAuthCall: Boolean = false, block: suspend () -> T): ApiResult<T> =
        try {
            ApiResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            ApiResult.Failure(fromHttp(e, isAuthCall))
        } catch (e: IOException) {
            ApiResult.Failure(AppError(0, UiText.Res(R.string.error_no_connection)))
        } catch (e: SerializationException) {
            ApiResult.Failure(AppError(0, UiText.Res(R.string.error_unexpected)))
        }

    /**
     * Reads the backend's problem-detail body (if any) and picks the message for the status code.
     * The server's own `detail` text is preferred because it is the most specific.
     */
    private fun fromHttp(e: HttpException, isAuthCall: Boolean): AppError {
        val problem = e.response()?.errorBody()?.string()?.let { body ->
            runCatching { json.decodeFromString(ProblemDetail.serializer(), body) }.getOrNull()
        }
        val detail = problem?.detail?.let { UiText.Raw(it) }
        val fields = problem?.errors.orEmpty()
        val message = when (val code = e.code()) {
            400 -> detail ?: UiText.Res(R.string.error_fix_fields)
            401 -> if (isAuthCall) detail ?: UiText.Res(R.string.error_wrong_credentials) else UiText.Res(R.string.error_session_expired)
            403 -> UiText.Res(R.string.error_forbidden)
            404 -> detail ?: UiText.Res(R.string.error_not_found)
            409 -> detail ?: UiText.Res(R.string.error_conflict)
            in 500..599 -> UiText.Res(R.string.error_server)
            else -> detail ?: UiText.Res(R.string.error_request_failed, listOf(code))
        }
        return AppError(e.code(), message, fields)
    }

    /** Calls returning `Response<Unit>` don't throw on errors by themselves; this makes them behave like the others. */
    private fun Response<Unit>.orThrow() {
        if (!isSuccessful) throw HttpException(this)
    }
}

/** Runs [action] only when the call succeeded, and returns the same result so calls can be chained. */
inline fun <T> ApiResult<T>.onSuccess(action: (T) -> Unit): ApiResult<T> {
    if (this is ApiResult.Success) action(value)
    return this
}

/** Transforms the success value and leaves a failure untouched. */
inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(value))
    is ApiResult.Failure -> this
}
