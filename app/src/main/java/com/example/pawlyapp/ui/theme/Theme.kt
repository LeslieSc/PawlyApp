package com.example.pawlyapp.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val LightColorScheme = lightColorScheme(
    primary = PawlyPurple,
    onPrimary = PawlyWhite,
    primaryContainer = PawlyPurpleTint,
    onPrimaryContainer = PawlyPurple,
    secondary = PawlyTurquoise,
    onSecondary = PawlyDarkGreen,
    secondaryContainer = PawlyTint,
    onSecondaryContainer = PawlyDarkGreen,
    tertiary = PawlyMustard,
    onTertiary = PawlyDarkGreen,
    tertiaryContainer = PawlyMustardTint,
    onTertiaryContainer = PawlyDarkGreen,
    background = PawlyBackground,
    onBackground = PawlyDarkGreen,
    surface = PawlyWhite,
    onSurface = PawlyDarkGreen,
    surfaceVariant = PawlyTint,
    onSurfaceVariant = PawlyMutedText,
    outline = PawlyOutline,
    surfaceContainerLowest = PawlyWhite,
    surfaceContainerLow = PawlyBackground,
    surfaceContainer = PawlyBackground,
    surfaceContainerHigh = PawlyWhite,
    surfaceContainerHighest = PawlyTint,
    surfaceTint = PawlyPurple,
    inverseSurface = PawlyDarkGreen,
    inverseOnSurface = PawlyBackground,
    inversePrimary = PawlyPurpleTint
)

private val PawlyTextSelection = TextSelectionColors(
    handleColor = PawlyMagenta,
    backgroundColor = PawlyMagenta.copy(alpha = 0.16f)
)

@Composable
fun PawlyAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(LocalTextSelectionColors provides PawlyTextSelection, content = content)
    }
}
