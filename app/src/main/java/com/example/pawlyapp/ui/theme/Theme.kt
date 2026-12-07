package com.example.pawlyapp.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

// ==========================
// MODO CLARO
// ==========================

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
    outlineVariant = PawlyTint,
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

// ==========================
// MODO OSCURO
// ==========================

private val DarkColorScheme = darkColorScheme(
    primary = PawlyDarkPrimary,
    onPrimary = PawlyDarkBackground,
    primaryContainer = PawlyDarkPurpleTint,
    onPrimaryContainer = PawlyDarkPrimary,
    secondary = PawlyDarkSecondary,
    onSecondary = PawlyDarkBackground,
    secondaryContainer = PawlyDarkTint,
    onSecondaryContainer = PawlyDarkText,
    tertiary = PawlyDarkTertiary,
    onTertiary = PawlyDarkBackground,
    tertiaryContainer = PawlyDarkMustardTint,
    onTertiaryContainer = PawlyDarkTertiary,
    background = PawlyDarkBackground,
    onBackground = PawlyDarkText,
    surface = PawlyDarkSurface,
    onSurface = PawlyDarkText,
    surfaceVariant = PawlyDarkTint,
    onSurfaceVariant = PawlyDarkMutedText,
    outline = PawlyDarkOutline,
    outlineVariant = PawlyDarkOutline.copy(alpha = 0.7f),
    surfaceContainerLowest = PawlyDarkBackground,
    surfaceContainerLow = PawlyDarkBackground,
    surfaceContainer = PawlyDarkSurface,
    surfaceContainerHigh = PawlyDarkSurface,
    surfaceContainerHighest = PawlyDarkTint,
    surfaceTint = PawlyDarkPrimary,
    inverseSurface = PawlyDarkText,
    inverseOnSurface = PawlyDarkBackground,
    inversePrimary = PawlyPurple
)

// ==========================
// SELECCIÓN DE TEXTO
// ==========================

private val PawlyTextSelection = TextSelectionColors(
    handleColor = PawlyMagenta,
    backgroundColor = PawlyMagenta.copy(alpha = 0.16f)
)

private val PawlyDarkTextSelection = TextSelectionColors(
    handleColor = PawlyDarkPrimary,
    backgroundColor = PawlyDarkPrimary.copy(alpha = 0.30f)
)

// ==========================
// TEMA PRINCIPAL
// ==========================

@Composable
fun PawlyAppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {

    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    val textSelection = if (darkTheme) {
        PawlyDarkTextSelection
    } else {
        PawlyTextSelection
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides textSelection,
            content = content
        )
    }
}