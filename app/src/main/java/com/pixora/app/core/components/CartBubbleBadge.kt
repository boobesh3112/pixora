package com.pixora.app.core.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled

/**
 * High-contrast animated Blue-to-Violet Cart Count Bubble displaying live cart counts
 * (`1`, `2`, `99+`) with a tactile spring pop bounce (`1.0f -> 1.28f -> 1.0f`,
 * `stiffness = 500f`, `dampingRatio = 0.6f`) and vertical digit roll animation.
 */
@Composable
fun CartBubbleBadge(
    cartCount: Int,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val bounceScale = remember { Animatable(1f) }
    var previousCount by remember { mutableIntStateOf(cartCount) }

    LaunchedEffect(cartCount, reducedMotion) {
        if (cartCount > 0 && cartCount != previousCount && !reducedMotion) {
            bounceScale.snapTo(1f)
            bounceScale.animateTo(
                targetValue = 1.28f,
                animationSpec = tween(durationMillis = 85, easing = PixoraMotion.EnterEasing),
            )
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.6f,
                    stiffness = 500f,
                ),
            )
        } else {
            bounceScale.snapTo(1f)
        }
        previousCount = cartCount
    }

    AnimatedVisibility(
        visible = cartCount > 0,
        enter = if (reducedMotion) {
            fadeIn(tween(0))
        } else {
            scaleIn(
                initialScale = 0.5f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
            ) + fadeIn(tween(150))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(0))
        } else {
            scaleOut(
                targetScale = 0.5f,
                animationSpec = tween(140),
            ) + fadeOut(tween(140))
        },
        modifier = modifier.testTag("cart_bubble_badge"),
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = bounceScale.value
                    scaleY = bounceScale.value
                }
                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = PixoraRadii.Full,
                    spotColor = PixoraBrandViolet.copy(alpha = 0.48f),
                )
                .clip(PixoraRadii.Full)
                .background(PixoraGradients.primaryHorizontal)
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = cartCount.coerceAtLeast(1),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (targetState > initialState) {
                        (slideInVertically(tween(180, easing = PixoraMotion.EnterEasing)) { it } +
                            fadeIn(tween(160))) togetherWith
                            (slideOutVertically(tween(160, easing = PixoraMotion.ExitEasing)) { -it } +
                                fadeOut(tween(140)))
                    } else {
                        (slideInVertically(tween(180, easing = PixoraMotion.EnterEasing)) { -it } +
                            fadeIn(tween(160))) togetherWith
                            (slideOutVertically(tween(160, easing = PixoraMotion.ExitEasing)) { it } +
                                fadeOut(tween(140)))
                    }
                },
                label = "cart_bubble_digit_roll",
            ) { displayCount ->
                Text(
                    text = if (displayCount > 99) "99+" else displayCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PixoraTheme.extendedColors.onBrandGradient,
                    maxLines = 1,
                )
            }
        }
    }
}
