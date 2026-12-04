package com.tasktioner.app.data.remote

import com.tasktioner.app.BuildConfig
import com.tasktioner.app.data.SessionStore
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Adds "Authorization: Bearer <token>" to every call except sign in / register,
 * and signs the user out when the server says the token is no longer valid (401).
 */
class AuthInterceptor(private val sessionStore: SessionStore) : Interceptor {

    /**
     * Runs for every HTTP request made through the OkHttp client.
     *
     * @param chain gives access to the request and lets it continue to the server
     * @return the server's response, unchanged
     */
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val isAuthCall = request.url.encodedPath.contains("/auth/")
        val token = if (isAuthCall) null else sessionStore.token
        val authorised = if (token != null) {
            request.newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            request
        }
        val response = chain.proceed(authorised)
        if (response.code == 401 && !isAuthCall) {
            sessionStore.expire()
        }
        return response
    }
}

/** Builds the HTTP client and the Retrofit implementation of [TasktionerApi]. */
object NetworkModule {

    /**
     * @param sessionStore gives the token to [AuthInterceptor]
     * @param json the app's JSON configuration, used to read and write request bodies
     * @return a ready-to-use API; Retrofit generates the implementation of the interface at runtime
     */
    fun createApi(sessionStore: SessionStore, json: Json): TasktionerApi {
        val logging = HttpLoggingInterceptor().apply {
            // Logs method, URL and status in Logcat for debug builds only (never tokens or bodies)
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionStore))
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            // Set in app/build.gradle.kts: 10.0.2.2 is the PC's localhost as seen from the emulator
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TasktionerApi::class.java)
    }
}
