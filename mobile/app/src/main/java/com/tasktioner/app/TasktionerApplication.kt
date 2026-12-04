package com.tasktioner.app

import android.app.Application
import android.content.Context
import com.tasktioner.app.data.SessionStore
import com.tasktioner.app.data.TasktionerRepository
import com.tasktioner.app.data.remote.NetworkModule
import kotlinx.serialization.json.Json

/**
 * Creates the app's shared objects once (simple manual dependency injection, no Hilt/Koin needed).
 *
 * Order matters: the [SessionStore] is needed by the network layer (to add the token),
 * and both are needed by the [TasktionerRepository].
 *
 * @param context the application context, used for SharedPreferences
 */
class AppContainer(context: Context) {
    /**
     * One JSON configuration for the whole app. `ignoreUnknownKeys` keeps the app working if the backend
     * adds new fields; `explicitNulls = false` lets missing JSON keys fall back to the Kotlin default values.
     */
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
    val sessionStore = SessionStore(context, json)
    private val api = NetworkModule.createApi(sessionStore, json)
    val repository = TasktionerRepository(api, sessionStore, json)
}

/**
 * Android creates this before any Activity (it is named in AndroidManifest.xml).
 * It owns the [AppContainer], so the shared objects live as long as the app process.
 */
class TasktionerApplication : Application() {
    /** The shared objects. Set in [onCreate], read-only from outside. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
