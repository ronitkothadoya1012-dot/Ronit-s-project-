package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

private val VoxDarkColorScheme = darkColorScheme(
    primary = VoxDarkPrimary,
    onPrimary = VoxDarkOnPrimary,
    primaryContainer = VoxDarkPrimaryContainer,
    onPrimaryContainer = VoxDarkOnPrimaryContainer,
    secondary = VoxDarkSecondary,
    onSecondary = VoxDarkOnSecondary,
    secondaryContainer = VoxDarkSecondaryContainer,
    onSecondaryContainer = VoxDarkOnSecondaryContainer,
    tertiary = VoxDarkTertiary,
    onTertiary = VoxDarkOnTertiary,
    tertiaryContainer = VoxDarkTertiaryContainer,
    onTertiaryContainer = VoxDarkOnTertiaryContainer,
    background = VoxDarkBackground,
    onBackground = VoxDarkOnBackground,
    surface = VoxDarkSurface,
    onSurface = VoxDarkOnSurface,
    surfaceVariant = VoxDarkSurfaceVariant,
    onSurfaceVariant = VoxDarkOnSurfaceVariant,
    surfaceContainerLow = VoxDarkSurface,
    surfaceContainer = VoxDarkSurfaceVariant,
    surfaceContainerHigh = ColorTokens.DarkElevatedCard,
    outline = VoxDarkOutline,
    outlineVariant = VoxDarkOutlineVariant,
    error = VoxDarkError,
    onError = VoxDarkOnError,
    errorContainer = VoxDarkErrorContainer,
    onErrorContainer = VoxDarkOnErrorContainer
)

private val VoxLightColorScheme = lightColorScheme(
    primary = VoxLightPrimary,
    onPrimary = VoxLightOnPrimary,
    primaryContainer = VoxLightPrimaryContainer,
    onPrimaryContainer = VoxLightOnPrimaryContainer,
    secondary = VoxLightSecondary,
    onSecondary = VoxLightOnSecondary,
    secondaryContainer = VoxLightSecondaryContainer,
    onSecondaryContainer = VoxLightOnSecondaryContainer,
    tertiary = VoxLightTertiary,
    onTertiary = VoxLightOnTertiary,
    tertiaryContainer = VoxLightTertiaryContainer,
    onTertiaryContainer = VoxLightOnTertiaryContainer,
    background = VoxLightBackground,
    onBackground = VoxLightOnBackground,
    surface = VoxLightSurface,
    onSurface = VoxLightOnSurface,
    surfaceVariant = VoxLightSurfaceVariant,
    onSurfaceVariant = VoxLightOnSurfaceVariant,
    surfaceContainerLow = VoxLightSurface,
    surfaceContainer = VoxLightSurfaceVariant,
    surfaceContainerHigh = ColorTokens.LightElevatedCard,
    outline = VoxLightOutline,
    outlineVariant = VoxLightOutlineVariant,
    error = VoxLightError,
    onError = VoxLightOnError,
    errorContainer = VoxLightErrorContainer,
    onErrorContainer = VoxLightOnErrorContainer
)

private object ColorTokens {
    val DarkElevatedCard = androidx.compose.ui.graphics.Color(0xFF282E3A)
    val LightElevatedCard = androidx.compose.ui.graphics.Color(0xFFE5E9F3)
}

val VoxShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoxTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDarkTheme) VoxDarkColorScheme else VoxLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDarkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VoxTypography,
        shapes = VoxShapes,
        content = content
    )
}
