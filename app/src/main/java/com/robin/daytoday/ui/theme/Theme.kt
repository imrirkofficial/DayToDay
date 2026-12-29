package com.robin.daytoday.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B5E45),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB5F0D5),
    onPrimaryContainer = Color(0xFF002014),
    secondary = Color(0xFF4C6357),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEE9D8),
    onSecondaryContainer = Color(0xFF0A1F15),
    tertiary = Color(0xFF3B6470),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFBF8),
    onBackground = Color(0xFF191C19),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF191C19),
    surfaceVariant = Color(0xFFDCE5DD),
    onSurfaceVariant = Color(0xFF404943),
    outline = Color(0xFF707974),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF99D4B9),
    onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF00513A),
    onPrimaryContainer = Color(0xFFB5F0D5),
    secondary = Color(0xFFB3CCBC),
    onSecondary = Color(0xFF1F3529),
    secondaryContainer = Color(0xFF364B3F),
    onSecondaryContainer = Color(0xFFCEE9D8),
    tertiary = Color(0xFFA2CDDA),
    onTertiary = Color(0xFF02363F),
    background = Color(0xFF12140F),
    onBackground = Color(0xFFE1E3DD),
    surface = Color(0xFF12140F),
    onSurface = Color(0xFFE1E3DD),
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Color(0xFFBFC9C1),
    outline = Color(0xFF8A938C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun DayToDayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
