package com.pixora.app.core.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Reusable PIXORA multi-stop Blue-to-Violet brand gradients matching the exact Stitch specs.
 */
object PixoraGradients {

    /** Horizontal primary CTA, active filter chip, FAB, and cart badge gradient (#2563EB -> #7C3AED). */
    val primaryHorizontal: Brush = Brush.horizontalGradient(
        colors = listOf(PixoraBrandBlue, PixoraBrandViolet)
    )

    /** Diagonal gradient for badges and icon pills (#2563EB -> #7C3AED). */
    val primaryDiagonal: Brush = Brush.linearGradient(
        colors = listOf(PixoraBrandBlue, PixoraBrandViolet),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    /** Dynamic Welcome Card 3-stop diagonal gradient (Dark: #2563EB -> #7C3AED -> #8B5CF6, Light: -> #8B4EF7). */
    fun welcomeCard(isDark: Boolean): Brush = Brush.linearGradient(
        colors = listOf(
            PixoraBrandBlue,
            PixoraBrandViolet,
            if (isDark) DarkSecondaryContainer else LightSecondaryContainer,
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    /** Soft gradient tint for the active Bottom Navigation pill (25% alpha blue -> violet). */
    val activeNavPill: Brush = Brush.horizontalGradient(
        colors = listOf(
            PixoraBrandBlue.copy(alpha = 0.25f),
            PixoraBrandViolet.copy(alpha = 0.25f),
        )
    )

    /** Tonal gradient fill for circular Edit buttons (20% alpha blue -> violet). */
    val tonalAccentButton: Brush = Brush.linearGradient(
        colors = listOf(
            PixoraBrandBlue.copy(alpha = 0.20f),
            PixoraBrandViolet.copy(alpha = 0.20f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )

    /** Ambient radial brand glow behind the Splash screen icon. */
    fun splashAmbientGlow(center: Offset, radius: Float): Brush = Brush.radialGradient(
        colorStops = arrayOf(
            0.0f to PixoraBrandBlue.copy(alpha = 0.26f),
            0.48f to PixoraBrandViolet.copy(alpha = 0.20f),
            1.0f to Color.Transparent,
        ),
        center = center,
        radius = radius.coerceAtLeast(1f),
    )
}
