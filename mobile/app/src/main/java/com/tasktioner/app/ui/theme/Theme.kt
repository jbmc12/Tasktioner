package com.tasktioner.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.tasktioner.app.data.remote.FontSize
import com.tasktioner.app.data.remote.Theme

// Same palette as the web app and the Figma prototype: dark first, purple accent.
private val DarkColors = darkColorScheme(
    primary = Color(0xFFB4A8F5),
    onPrimary = Color(0xFF1A1433),
    primaryContainer = Color(0xFF3A2E6E),
    onPrimaryContainer = Color(0xFFE6E0FF),
    secondary = Color(0xFFC9BDF7),
    onSecondary = Color(0xFF1A1433),
    secondaryContainer = Color(0xFF2E2A45),
    onSecondaryContainer = Color(0xFFE6E0FF),
    background = Color(0xFF111113),
    onBackground = Color(0xFFF2F2F5),
    surface = Color(0xFF111113),
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF26262D),
    onSurfaceVariant = Color(0xFFB0B0BD),
    surfaceContainerLowest = Color(0xFF0C0C0E),
    surfaceContainerLow = Color(0xFF18181C),
    surfaceContainer = Color(0xFF1C1C21),
    surfaceContainerHigh = Color(0xFF26262D),
    surfaceContainerHighest = Color(0xFF303039),
    outline = Color(0xFF55556A),
    outlineVariant = Color(0xFF3A3A44),
    error = Color(0xFFFF9B9B),
    onError = Color(0xFF3A1F23),
    errorContainer = Color(0xFF3A1F23),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B3FD1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E0FF),
    onPrimaryContainer = Color(0xFF1A1433),
    secondary = Color(0xFF5B2A86),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEFEDF7),
    onSecondaryContainer = Color(0xFF18171F),
    background = Color(0xFFF6F5FA),
    onBackground = Color(0xFF18171F),
    surface = Color(0xFFF6F5FA),
    onSurface = Color(0xFF18171F),
    surfaceVariant = Color(0xFFEFEDF7),
    onSurfaceVariant = Color(0xFF55536A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFAFD),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEFEDF7),
    surfaceContainerHighest = Color(0xFFE4E1F0),
    outline = Color(0xFFA9A3C4),
    outlineVariant = Color(0xFFD9D5E8),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEB),
    onErrorContainer = Color(0xFF410E0B),
)

/**
 * Colors Material 3 has no role for. Overdue is always shown with an icon and text too,
 * so the color is never the only signal (color-blind users).
 *
 * @property overdue warning color for overdue tasks
 * @property success color for confirmations
 */
@Immutable
data class ExtraColors(val overdue: Color, val success: Color)

// Both pairs were checked for at least 4.5:1 contrast against their background (WCAG AA)
private val DarkExtra = ExtraColors(overdue = Color(0xFFFFAD75), success = Color(0xFF86E0A3))
private val LightExtra = ExtraColors(overdue = Color(0xFFA8400B), success = Color(0xFF1E7A3C))

/** Read with `LocalExtraColors.current.overdue` inside any composable. */
val LocalExtraColors = staticCompositionLocalOf { DarkExtra }

/**
 * Applies the user's theme and text size to everything inside [content].
 *
 * @param theme SYSTEM follows the phone's dark mode; LIGHT and DARK force one
 * @param fontSize scales all text (0.875x, 1x or 1.125x) on top of the phone's own font size setting
 * @param content the screens to draw
 */
@Composable
fun TasktionerTheme(
    theme: Theme = Theme.SYSTEM,
    fontSize: FontSize = FontSize.MEDIUM,
    content: @Composable () -> Unit,
) {
    val dark = when (theme) {
        Theme.SYSTEM -> isSystemInDarkTheme()
        Theme.LIGHT -> false
        Theme.DARK -> true
    }
    val scale = when (fontSize) {
        FontSize.SMALL -> 0.875f
        FontSize.MEDIUM -> 1f
        FontSize.LARGE -> 1.125f
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalExtraColors provides if (dark) DarkExtra else LightExtra,
        // The user's text size preference multiplies the phone's own font scale
        LocalDensity provides Density(density.density, density.fontScale * scale),
    ) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}
