package com.tasktioner.app.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The Spring Boot REST API, described as a Kotlin interface (see backend/README.md).
 * Retrofit generates the implementation; paths are relative to API_BASE_URL (".../api/").
 * Every function is `suspend`, so calls run off the main thread without callbacks.
 * A non-2xx answer throws `HttpException`, which [com.tasktioner.app.data.TasktionerRepository] turns into a message.
 */
interface TasktionerApi {

    /** Signs in. No token needed. */
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    /** Creates an account and signs in. No token needed. */
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    /** The signed-in user's profile. */
    @GET("profile")
    suspend fun profile(): Profile

    /** Saves avatar, theme and text size. */
    @PUT("profile/preferences")
    suspend fun updatePreferences(@Body body: PreferencesRequest): Profile

    /**
     * Deletes the account with all its tasks and categories (204, no body).
     * `@HTTP(hasBody = true)` instead of `@DELETE`: Retrofit's `@DELETE` refuses a body, and this one needs the password.
     */
    @HTTP(method = "DELETE", path = "profile", hasBody = true)
    suspend fun deleteAccount(@Body body: DeleteAccountRequest): Response<Unit>

    /** The user's categories, A-Z, with task counts. */
    @GET("categories")
    suspend fun categories(): List<Category>

    /** Creates a category (201). */
    @POST("categories")
    suspend fun createCategory(@Body body: CategoryRequest): Category

    /** Renames a category or changes its picture. */
    @PUT("categories/{id}")
    suspend fun updateCategory(@Path("id") id: Long, @Body body: CategoryRequest): Category

    /** Deletes a category (204, no body, hence `Response<Unit>`). */
    @DELETE("categories/{id}")
    suspend fun deleteCategory(@Path("id") id: Long): Response<Unit>

    /** Search + filters run on the backend. Null parameters are left out of the URL. */
    @GET("tasks")
    suspend fun tasks(
        @Query("q") text: String?,
        @Query("status") status: TaskStatus,
        @Query("categoryId") categoryId: Long?,
    ): List<Task>

    /** One task. */
    @GET("tasks/{id}")
    suspend fun task(@Path("id") id: Long): Task

    /** Creates a task (201). */
    @POST("tasks")
    suspend fun createTask(@Body body: TaskRequest): Task

    /** Replaces every editable field of a task. */
    @PUT("tasks/{id}")
    suspend fun updateTask(@Path("id") id: Long, @Body body: TaskRequest): Task

    /** Ticks or unticks a task. */
    @PATCH("tasks/{id}/done")
    suspend fun setDone(@Path("id") id: Long, @Body body: DoneRequest): Task

    /** Deletes a task (204, no body). */
    @DELETE("tasks/{id}")
    suspend fun deleteTask(@Path("id") id: Long): Response<Unit>
}
