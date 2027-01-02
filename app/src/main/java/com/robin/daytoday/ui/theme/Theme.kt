package com.robin.daytoday.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF146C4E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F2DD),
    onPrimaryContainer = Color(0xFF062E20),
    secondary = Color(0xFF4E6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E8DC),
    onSecondaryContainer = Color(0xFF112017),
    tertiary = Color(0xFF3A6472),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC5E8F5),
    onTertiaryContainer = Color(0xFF0B2933),
    background = Color(0xFFF6FAF7),
    onBackground = Color(0xFF131A16),
    surface = Color(0xFFF6FAF7),
    onSurface = Color(0xFF131A16),
    surfaceVariant = Color(0xFFE9F0EA),
    onSurfaceVariant = Color(0xFF56615A),
    outline = Color(0xFF87938B),
    outlineVariant = Color(0xFFD3DDD6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F6F2),
    surfaceContainer = Color(0xFFECF2ED),
    surfaceContainerHigh = Color(0xFFE6EDE7),
    surfaceContainerHighest = Color(0xFFE0E8E1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD6B4),
    onPrimary = Color(0xFF053723),
    primaryContainer = Color(0xFF124A36),
    onPrimaryContainer = Color(0xFFC2F2DB),
    secondary = Color(0xFFB4CCBC),
    onSecondary = Color(0xFF203529),
    secondaryContainer = Color(0xFF2B4135),
    onSecondaryContainer = Color(0xFFD0E8D9),
    tertiary = Color(0xFF9CCBD8),
    onTertiary = Color(0xFF043540),
    tertiaryContainer = Color(0xFF1D4B57),
    onTertiaryContainer = Color(0xFFC2EBF8),
    background = Color(0xFF0E1310),
    onBackground = Color(0xFFE0E6E1),
    surface = Color(0xFF0E1310),
    onSurface = Color(0xFFE0E6E1),
    surfaceVariant = Color(0xFF1B241F),
    onSurfaceVariant = Color(0xFFA7B3AB),
    outline = Color(0xFF7E8B82),
    outlineVariant = Color(0xFF2D3932),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF4C1D1A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF090D0B),
    surfaceContainerLow = Color(0xFF121814),
    surfaceContainer = Color(0xFF18201B),
    surfaceContainerHigh = Color(0xFF1E2822),
    surfaceContainerHighest = Color(0xFF242F28)
)

/** Semantic colours shared by charts, amounts and status badges. */
@Immutable
data class SemanticColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

private val LightSemantic = SemanticColors(
    income = Color(0xFF1A7F5A),
    expense = Color(0xFFC0392B),
    warning = Color(0xFFB26A00),
    warningContainer = Color(0xFFFFEBC7),
    onWarningContainer = Color(0xFF3D2600)
)

private val DarkSemantic = SemanticColors(
    income = Color(0xFF7FD8AE),
    expense = Color(0xFFFF9A8F),
    warning = Color(0xFFF2C14E),
    warningContainer = Color(0xFF44330C),
    onWarningContainer = Color(0xFFFFE2A8)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemantic }

/** Spacing scale used across screens for a consistent rhythm. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp
    ),
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DayToDayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val semantic = if (darkTheme) DarkSemantic else LightSemantic
    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
