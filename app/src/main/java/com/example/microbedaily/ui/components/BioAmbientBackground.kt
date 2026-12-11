package com.example.microbedaily.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.microbedaily.ui.theme.BioBlue
import com.example.microbedaily.ui.theme.BioEmerald
import com.example.microbedaily.ui.theme.NeonCyan

@Composable
fun BioAmbientBackground(
    modifier: Modifier = Modifier,
    isAuthScreen: Boolean = false,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    val topColor = if (isAuthScreen) Color(0xFF061638) else Color(0xFF030917)
    val midColor = if (isAuthScreen) Color(0xFF0B2352) else Color(0xFF0A1931)
    val bottomColor = Color(0xFF020612)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, midColor, bottomColor))),
        contentAlignment = contentAlignment
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle top-right cyan/blue aurora orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = if (isAuthScreen) 0.16f else 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.12f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.88f, h * 0.12f)
            )

            // Subtle mid-left cobalt glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BioBlue.copy(alpha = if (isAuthScreen) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.1f, h * 0.48f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.1f, h * 0.48f)
            )

            // Subtle bottom-right emerald glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BioEmerald.copy(alpha = if (isAuthScreen) 0.11f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.78f, h * 0.88f),
                    radius = w * 0.6f
                ),
                radius = w * 0.6f,
                center = Offset(w * 0.78f, h * 0.88f)
            )

            // Faint bio-lab precision grid lines for depth without clutter
            val stepPx = 44.dp.toPx()
            val gridColor = Color(0xFF38BDF8).copy(alpha = 0.035f)
            var x = stepPx
            while (x < w) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += stepPx
            }
            var y = stepPx
            while (y < h) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += stepPx
            }
        }

        content()
    }
}
