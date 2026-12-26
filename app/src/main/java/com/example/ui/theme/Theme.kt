package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = DocsIndigoLight,
    onPrimary = Slate950,
    primaryContainer = DocsIndigoContainerDark,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = SheetsEmeraldLight,
    onSecondary = Slate950,
    secondaryContainer = SheetsEmeraldContainerDark,
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = SlidesAmberLight,
    onTertiary = Slate950,
    tertiaryContainer = SlidesAmberContainerDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate900,
    surfaceContainer = Slate850,
    surfaceContainerHigh = Slate800,
    surfaceContainerHighest = Slate700,
    outline = Slate600,
    outlineVariant = Slate700,
    error = ErrorDark,
    onError = Slate950,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFEE2E2),
)

private val LightColorScheme = lightColorScheme(
    primary = DocsIndigo,
    onPrimary = Color.White,
    primaryContainer = DocsIndigoContainerLight,
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = SheetsEmerald,
    onSecondary = Color.White,
    secondaryContainer = SheetsEmeraldContainerLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = SlidesAmber,
    onTertiary = Color.White,
    tertiaryContainer = SlidesAmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Slate50,
    surfaceContainer = Color(0xFFF3F6FA),
    surfaceContainerHigh = Slate100,
    surfaceContainerHighest = Slate200,
    outline = Slate400,
    outlineVariant = Slate200,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DeskShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}

@Composable
fun DeskTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (useDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = DeskShapes,
        content = content,
    )
}
