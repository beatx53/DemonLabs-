package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CosmicJarvisColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = SpaceNavyDark,
    primaryContainer = CyberMutedBlue,
    onPrimaryContainer = CyberCyan,
    secondary = CyberBlue,
    onSecondary = SpaceNavyDark,
    background = SpaceNavyDark,
    onBackground = White,
    surface = SpaceCardNavy,
    onSurface = White,
    error = CyberRed,
    onError = SpaceNavyDark,
    surfaceVariant = SpaceCardNavy,
    onSurfaceVariant = CyberAccentText
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force futuristic deep dark space theme
    dynamicColor: Boolean = false, // Enforce unified premium sci-fi design
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicJarvisColorScheme,
        typography = Typography,
        content = content
    )
}
