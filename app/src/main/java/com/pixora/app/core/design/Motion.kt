package com.pixora.app.core.design

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.cos

/**
 * Centralized high-refresh-rate (120Hz-240Hz) motion tokens for PIXORA.
 * All easing curves and spring physics are tuned for instantaneous response,
 * zero layout jitter, and smooth deceleration on flagship displays.
 */
object PixoraMotion {
    /** Quintic ease-out curve for smooth, immediate entrances. */
    val EnterEasing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** Fast-out deceleration curve for clean, unobtrusive exits. */
    val ExitEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Calm sinusoidal easing for organic ambient gradient waves. */
    val SineEasing: Easing = Easing { fraction ->
        (0.5f - 0.5f * cos(fraction * PI)).toFloat()
    }

    /** Fluid gliding indicator spring for the 4-tab Bottom Navigation Bar. */
    val NavBarPillSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f,
    )

    /** Tactile spring for the active Bottom Navigation icon scale pop. */
    val NavBarIconSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = 440f,
    )

    /** Smooth sliding spring for the 3-option Settings Theme gradient capsule. */
    val ThemeCapsuleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = 420f,
    )
}

fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
}.getOrDefault(false)

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReducedMotionEnabled(context) }
}
