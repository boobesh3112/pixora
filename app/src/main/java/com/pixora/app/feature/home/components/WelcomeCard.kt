package com.pixora.app.feature.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pixora.app.R
import com.pixora.app.core.design.PixoraBrandNavy
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.WelcomeAfternoonEnd
import com.pixora.app.core.design.WelcomeAfternoonMid
import com.pixora.app.core.design.WelcomeAfternoonStart
import com.pixora.app.core.design.WelcomeEveningEnd
import com.pixora.app.core.design.WelcomeEveningMid
import com.pixora.app.core.design.WelcomeEveningStart
import com.pixora.app.core.design.WelcomeMorningEnd
import com.pixora.app.core.design.WelcomeMorningMid
import com.pixora.app.core.design.WelcomeMorningStart
import com.pixora.app.core.design.WelcomeNightEnd
import com.pixora.app.core.design.WelcomeNightMid
import com.pixora.app.core.design.WelcomeNightStart
import com.pixora.app.core.design.rememberReducedMotionEnabled
import com.pixora.app.domain.model.BusinessProfile
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalTime

private const val LIVING_WAVE_DURATION_MS = 7000
private const val PALETTE_CROSSFADE_DURATION_MS = 900
private const val HOUR_REFRESH_INTERVAL_MS = 60_000L

@Immutable
private data class TimeOfDayTheme(
    val greetingRes: Int,
    val startColor: Color,
    val midColor: Color,
    val endColor: Color,
)

private fun resolveTimeOfDayTheme(hour: Int): TimeOfDayTheme = when (hour) {
    in 5..11 -> TimeOfDayTheme(
        greetingRes = R.string.home_greeting_morning,
        startColor = WelcomeMorningStart,
        midColor = WelcomeMorningMid,
        endColor = WelcomeMorningEnd,
    )
    in 12..16 -> TimeOfDayTheme(
        greetingRes = R.string.home_greeting_afternoon,
        startColor = WelcomeAfternoonStart,
        midColor = WelcomeAfternoonMid,
        endColor = WelcomeAfternoonEnd,
    )
    in 17..20 -> TimeOfDayTheme(
        greetingRes = R.string.home_greeting_evening,
        startColor = WelcomeEveningStart,
        midColor = WelcomeEveningMid,
        endColor = WelcomeEveningEnd,
    )
    else -> TimeOfDayTheme(
        greetingRes = R.string.home_greeting_night,
        startColor = WelcomeNightStart,
        midColor = WelcomeNightMid,
        endColor = WelcomeNightEnd,
    )
}

/**
 * Dynamic Home Welcome Card with exact Stitch layout, automatic Time-of-Day multi-stop
 * gradient palettes, GPU-accelerated minimal living diagonal wave (`drawBehind`), and
 * a synchronized floating translucent glass orb.
 */
@Composable
fun DynamicWelcomeCard(
    profile: BusinessProfile,
    productCount: Int,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = PixoraTheme.extendedColors
    val reducedMotion = rememberReducedMotionEnabled()

    // Observe current local hour so time-of-day transitions crossfade smoothly while app stays open
    var currentHour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(HOUR_REFRESH_INTERVAL_MS)
            val updatedHour = LocalTime.now().hour
            if (updatedHour != currentHour) {
                currentHour = updatedHour
            }
        }
    }

    val timeTheme = remember(currentHour) { resolveTimeOfDayTheme(currentHour) }
    val colorSpec = if (reducedMotion) snap<Color>() else tween(durationMillis = PALETTE_CROSSFADE_DURATION_MS)

    val startColor by animateColorAsState(
        targetValue = timeTheme.startColor,
        animationSpec = colorSpec,
        label = "welcome_gradient_start",
    )
    val midColor by animateColorAsState(
        targetValue = timeTheme.midColor,
        animationSpec = colorSpec,
        label = "welcome_gradient_mid",
    )
    val endColor by animateColorAsState(
        targetValue = timeTheme.endColor,
        animationSpec = colorSpec,
        label = "welcome_gradient_end",
    )

    // Calm 7000ms sinusoidal wave phase (-1f <-> +1f) for diagonal focal shift and floating glass orb
    val wavePhase = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "welcome_living_wave")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = LIVING_WAVE_DURATION_MS,
                    easing = PixoraMotion.SineEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "welcome_wave_phase",
        )
        animatedPhase
    }

    val greetingPrefix = stringResource(timeTheme.greetingRes)
    val greetingText = if (profile.firstName.isNotBlank()) {
        "$greetingPrefix, ${profile.firstName}"
    } else {
        greetingPrefix
    }
    val businessLabel = profile.businessName
        .takeIf { it.isNotBlank() }
        ?: stringResource(R.string.profile_default_business)

    val productCountLabel = if (productCount == 1) "1 Product" else "$productCount Products"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_welcome_card")
            .shadow(
                elevation = 14.dp,
                shape = PixoraRadii.Xl,
                ambientColor = endColor.copy(alpha = 0.24f),
                spotColor = endColor.copy(alpha = 0.30f),
            )
            .clip(PixoraRadii.Xl)
            .drawBehind {
                // 1. Minimal living diagonal gradient wave (±12% focal coordinate shift)
                val shiftX = size.width * 0.12f * wavePhase
                val shiftY = size.height * 0.12f * wavePhase
                val gradientBrush = Brush.linearGradient(
                    colors = listOf(startColor, midColor, endColor),
                    start = Offset(-shiftX, -shiftY),
                    end = Offset(size.width + shiftX, size.height + shiftY),
                )
                drawRect(brush = gradientBrush)

                // 2. Top-right translucent circular glass orb synced with the wave
                //    scale: 0.96f <-> 1.05f, offsetX/Y: ±6dp
                val orbScale = 1.005f + (0.045f * wavePhase)
                val orbOffsetX = 6.dp.toPx() * wavePhase
                val orbOffsetY = -6.dp.toPx() * wavePhase
                val topOrbCenter = Offset(
                    x = size.width - 16.dp.toPx() + orbOffsetX,
                    y = -18.dp.toPx() + orbOffsetY,
                )
                val topOrbRadius = 96.dp.toPx() * orbScale

                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.20f),
                            0.72f to Color.White.copy(alpha = 0.11f),
                            1.0f to Color.White.copy(alpha = 0.04f),
                        ),
                        center = topOrbCenter,
                        radius = topOrbRadius.coerceAtLeast(1f),
                    ),
                    radius = topOrbRadius,
                    center = topOrbCenter,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = topOrbRadius,
                    center = topOrbCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // 3. Soft counter-drifting bottom-left ambient orb for balanced depth
                val bottomOrbCenter = Offset(
                    x = 12.dp.toPx() - (orbOffsetX * 0.55f),
                    y = size.height + 16.dp.toPx() - (orbOffsetY * 0.55f),
                )
                drawCircle(
                    color = startColor.copy(alpha = 0.34f),
                    radius = 88.dp.toPx() * (2.01f - orbScale),
                    center = bottomOrbCenter,
                )
            }
            .border(
                width = 1.dp,
                color = extended.onBrandGradient.copy(alpha = 0.20f),
                shape = PixoraRadii.Xl,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val logoFile = profile.businessLogoPath?.let(::File)?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(PixoraRadii.Default)
                            .background(PixoraBrandNavy.copy(alpha = 0.30f))
                            .border(
                                width = 1.dp,
                                color = extended.onBrandGradient.copy(alpha = 0.28f),
                                shape = PixoraRadii.Default,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = businessLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = extended.onBrandGradient,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Text(
                        text = businessLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                        color = extended.onBrandGradient.copy(alpha = 0.95f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val photoFile = profile.profilePhotoPath?.let(::File)?.takeIf { it.exists() }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("home_welcome_avatar")
                        .clip(PixoraRadii.Full)
                        .background(PixoraBrandNavy.copy(alpha = 0.35f))
                        .border(
                            width = 1.dp,
                            color = extended.onBrandGradient.copy(alpha = 0.50f),
                            shape = PixoraRadii.Full,
                        )
                        .clickable(onClick = onProfileClick),
                    contentAlignment = Alignment.Center,
                ) {
                    if (photoFile != null) {
                        AsyncImage(
                            model = photoFile,
                            contentDescription = stringResource(R.string.cd_edit_profile),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = stringResource(R.string.cd_edit_profile),
                            tint = extended.onBrandGradient,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = greetingText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = extended.onBrandGradient,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.home_welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = extended.onBrandGradient.copy(alpha = 0.90f),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WelcomeFrostedPill(
                    icon = Icons.Outlined.Inventory2,
                    text = productCountLabel,
                )
                WelcomeFrostedPill(
                    icon = Icons.Outlined.VerifiedUser,
                    text = stringResource(R.string.home_badge_offline),
                )
            }
        }
    }
}

@Composable
private fun WelcomeFrostedPill(
    icon: ImageVector,
    text: String,
) {
    val onBrand = PixoraTheme.extendedColors.onBrandGradient
    Row(
        modifier = Modifier
            .clip(PixoraRadii.Full)
            .background(PixoraBrandNavy.copy(alpha = 0.35f))
            .border(
                width = 1.dp,
                color = onBrand.copy(alpha = 0.25f),
                shape = PixoraRadii.Full,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = onBrand,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = onBrand,
        )
    }
}
