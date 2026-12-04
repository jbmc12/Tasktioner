package com.tasktioner.app.data

import android.content.Context
import com.tasktioner.app.data.remote.AuthResponse
import com.tasktioner.app.data.remote.Profile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

/**
 * What is saved on the device after signing in.
 *
 * @property token the JWT sent as "Authorization: Bearer ..." on every API call
 * @property expiresAt when the token stops working (ISO-8601 instant from the backend)
 * @property profile the user's profile, including the theme and text size the app is drawn with
 */
@Serializable
data class Session(val token: String, val expiresAt: String, val profile: Profile) {
    /**
     * @param now the current time (a parameter so it can be fixed in tests)
     * @return true if the token has expired, or if [expiresAt] can't be read (safer to treat it as expired)
     */
    fun isExpired(now: Instant = Instant.now()): Boolean =
        runCatching { !Instant.parse(expiresAt).isAfter(now) }.getOrDefault(true)
}

/**
 * Keeps the signed-in user's token (a JWT from the backend) and profile on the device.
 * The UI observes [session]; [expiredEvents] fires when the server rejects the token.
 */
class SessionStore(context: Context, private val json: Json) {

    private val prefs = context.getSharedPreferences("tasktioner_session", Context.MODE_PRIVATE)

    // Private mutable state, public read-only StateFlow: only this class can change the session
    private val _session = MutableStateFlow(load())
    /** The current session, or null when signed out. Screens collect this to react to sign in / sign out. */
    val session: StateFlow<Session?> = _session.asStateFlow()

    // extraBufferCapacity = 1 lets tryEmit() succeed even when nobody is collecting at that moment
    private val _expiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** One-off event: the server rejected the token. Navigation listens to it and returns to sign in with a message. */
    val expiredEvents: SharedFlow<Unit> = _expiredEvents

    /** The token, or null when there is none, or it has expired. */
    val token: String?
        get() {
            val current = _session.value ?: return null
            if (current.isExpired()) {
                clear()
                return null
            }
            return current.token
        }

    /**
     * Saves a new session after a successful sign in or registration.
     *
     * @param response the backend's answer, with the token and the profile
     */
    fun start(response: AuthResponse) = save(Session(response.token, response.expiresAt, response.user))

    /**
     * Replaces the stored profile (for example after saving preferences), keeping the same token.
     *
     * @param profile the profile returned by the backend
     */
    fun updateProfile(profile: Profile) {
        _session.value?.let { save(it.copy(profile = profile)) }
    }

    /** Called by the network layer when the API answers 401 to a signed-in request. */
    fun expire() {
        if (_session.value != null) {
            clear()
            _expiredEvents.tryEmit(Unit)
        }
    }

    /** Signs out: deletes the saved session from the device and from memory. */
    fun clear() {
        prefs.edit().remove(KEY).apply()
        _session.value = null
    }

    /** Writes the session as JSON to SharedPreferences and publishes it to observers. */
    private fun save(session: Session) {
        prefs.edit().putString(KEY, json.encodeToString(Session.serializer(), session)).apply()
        _session.value = session
    }

    /** Reads the saved session at start-up. A damaged or expired one counts as signed out. */
    private fun load(): Session? {
        val raw = prefs.getString(KEY, null) ?: return null
        val stored = runCatching { json.decodeFromString(Session.serializer(), raw) }.getOrNull()
        return stored?.takeUnless { it.isExpired() }
    }

    private companion object {
        const val KEY = "session"
    }
}
