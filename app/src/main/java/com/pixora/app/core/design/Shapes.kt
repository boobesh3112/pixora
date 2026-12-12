package com.pixora.app.core.design

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Exact PIXORA Stitch corner radii and spacing tokens.
 */
object PixoraRadii {
    val Sm = RoundedCornerShape(4.dp)
    val Default = RoundedCornerShape(8.dp)
    val Md = RoundedCornerShape(12.dp)
    val Lg = RoundedCornerShape(16.dp)
    val Xl = RoundedCornerShape(24.dp)
    val Xxl = RoundedCornerShape(28.dp)
    val Full = CircleShape
}

object PixoraSpacing {
    val GutterXs = 4.dp
    val GutterSm = 8.dp
    val GutterMd = 16.dp
    val GutterLg = 24.dp
    val GutterXl = 32.dp
    val Section = 48.dp
    val PageMargin = 24.dp
}

val PixoraShapes = Shapes(
    extraSmall = PixoraRadii.Sm,
    small = PixoraRadii.Default,
    medium = PixoraRadii.Md,
    large = PixoraRadii.Lg,
    extraLarge = PixoraRadii.Xl,
)
