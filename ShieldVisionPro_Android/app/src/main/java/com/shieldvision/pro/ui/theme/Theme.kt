package com.shieldvision.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary          = AccentCyan,
    onPrimary        = Background,
    secondary        = AccentLime,
    onSecondary      = Background,
    error            = AccentRed,
    background       = Background,
    onBackground     = TextPrimary,
    surface          = SurfaceCard,
    onSurface        = TextPrimary,
    surfaceVariant   = SurfaceBorder,
    onSurfaceVariant = TextSecondary,
    outline          = SurfaceBorder
)

@Composable
fun ShieldVisionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content     = content
    )
}
