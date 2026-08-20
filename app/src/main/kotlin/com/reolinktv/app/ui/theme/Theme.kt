package com.reolinktv.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueDeep,
    onPrimaryContainer = BrandBlueTint,
    secondary = InfoCyan,
    onSecondary = Color(0xFF06202E),
    secondaryContainer = Color(0xFF0E2A3A),
    onSecondaryContainer = Color(0xFFB7E4F7),
    background = InkBackground,
    onBackground = TextOnDark,
    surface = InkSurface,
    onSurface = TextOnDark,
    surfaceVariant = InkSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = InkBackground,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkSurface,
    surfaceContainerHigh = InkSurfaceHigh,
    surfaceContainerHighest = InkSurfaceHighest,
    outline = InkOutline,
    outlineVariant = InkOutlineBright,
    error = ErrRed,
    onError = Color(0xFF2B0509),
    errorContainer = Color(0xFF43141A),
    onErrorContainer = Color(0xFFFFD9DC),
)

@Composable
fun ReolinkTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = TvTypography,
        shapes = TvShapes,
        content = content,
    )
}
