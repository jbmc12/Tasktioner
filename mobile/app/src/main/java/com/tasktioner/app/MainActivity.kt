package com.tasktioner.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasktioner.app.data.remote.FontSize
import com.tasktioner.app.data.remote.Theme
import com.tasktioner.app.ui.LocalAppContainer
import com.tasktioner.app.ui.navigation.AppNavHost
import com.tasktioner.app.ui.theme.TasktionerTheme

/**
 * The app's only Activity. Every screen is a Compose destination inside [AppNavHost],
 * so navigation never starts another Activity.
 */
class MainActivity : ComponentActivity() {

    /**
     * Draws edge to edge (behind the status and navigation bars) and sets the Compose content.
     * The session is collected here so a change of theme or text size in the profile restyles the whole app at once.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TasktionerApplication).container
        setContent {
            val session by container.sessionStore.session.collectAsStateWithLifecycle()
            // The signed-in user's saved preferences decide theme and text size
            TasktionerTheme(
                theme = session?.profile?.theme ?: Theme.SYSTEM,
                fontSize = session?.profile?.fontSize ?: FontSize.MEDIUM,
            ) {
                // Lets any screen reach the shared objects (repository, session) without passing them down by hand
                CompositionLocalProvider(LocalAppContainer provides container) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        AppNavHost(session = session, sessionStore = container.sessionStore)
                    }
                }
            }
        }
    }
}
