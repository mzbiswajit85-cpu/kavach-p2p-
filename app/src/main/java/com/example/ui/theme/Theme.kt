package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = EmeraldGreen,
    onPrimary = Color.White,
    primaryContainer = AccentTint,
    onPrimaryContainer = EmeraldGreen,
    secondary = AccentPurple,
    onSecondary = Color.White,
    secondaryContainer = AccentTint,
    onSecondaryContainer = EmeraldGreen,
    background = BlackBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = SoftGrey,
    onSurfaceVariant = TextSecondary,
    outline = DarkSurfaceBorder,
    error = NeonRed,
    onError = Color.White
)

@Composable
fun KavachTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
