package com.nuru.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nuru.app.data.preferences.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    background = Color(0xFFFFFBF5),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFBF5),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFF5F0E8),
    onSurfaceVariant = Color(0xFF57534E),
    outline = Color(0xFFA8A29E),
    surfaceContainer = Color(0xFFF7F2EA),
    surfaceContainerHigh = Color(0xFFF1ECE3),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF422006),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF12100E),
    onBackground = Color(0xFFF5F0E8),
    surface = Color(0xFF12100E),
    onSurface = Color(0xFFF5F0E8),
    surfaceVariant = Color(0xFF292524),
    onSurfaceVariant = Color(0xFFD6D3D1),
    outline = Color(0xFF78716C),
    surfaceContainer = Color(0xFF1B1815),
    surfaceContainerHigh = Color(0xFF25211D),
)

@Composable
fun NuruTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
