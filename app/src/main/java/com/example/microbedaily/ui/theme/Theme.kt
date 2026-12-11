package com.example.microbedaily.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MicrobeDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF00141A),
    secondary = BioBlue,
    onSecondary = Color(0xFF00141A),
    tertiary = BioEmerald,
    onTertiary = Color(0xFF001A12),
    background = DeepSpaceBg,
    onBackground = TextPrimary,
    surface = CyberNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = CyberSlateSurface,
    onSurfaceVariant = SoftIceBlue,
    error = BioCoralRed,
    onError = Color.White,
    outline = CyberCardBorder
)

@Composable
fun MicrobeDailyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MicrobeDarkColorScheme,
        typography = Typography,
        content = content
    )
}
