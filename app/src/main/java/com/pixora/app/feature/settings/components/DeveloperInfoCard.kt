package com.pixora.app.feature.settings.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.design.DeveloperGitHubEnd
import com.pixora.app.core.design.DeveloperGitHubMid
import com.pixora.app.core.design.DeveloperGitHubStart
import com.pixora.app.core.design.DeveloperLinkTreeEnd
import com.pixora.app.core.design.DeveloperLinkTreeMid
import com.pixora.app.core.design.DeveloperLinkTreeStart
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraOnBrandGradient
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled

private const val GITHUB_PROFILE_URL = "https://github.com/boobesh3112"
private const val LINKTREE_PROFILE_URL = "https://linktr.ee/boobesh"
private const val GRADIENT_SHIFT_DURATION_MS = 5000

private val DeveloperCardShape = RoundedCornerShape(20.dp)
private val DeveloperButtonShape = RoundedCornerShape(14.dp)

@Composable
fun DeveloperInfoCard(
    onShowErrorToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val soundEffects = LocalSoundEffectManager.current
    val reducedMotion = rememberReducedMotionEnabled()
    val isDark = PixoraTheme.extendedColors.isDark
    val noBrowserMessage = stringResource(R.string.error_no_browser_found)

    val gradientShiftState: State<Float> = if (reducedMotion) {
        rememberUpdatedState(0.5f)
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "developer_buttons_gradient")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = GRADIENT_SHIFT_DURATION_MS,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "developer_gradient_shift",
        )
    }

    val cardBorderColor = if (isDark) {
        PixoraOnBrandGradient.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val cardElevation = if (isDark) 0.dp else 3.dp

    fun launchDeveloperUrl(url: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        soundEffects?.playCartAdd()
        openExternalBrowserLink(
            context = context,
            url = url,
            onBrowserNotFound = { onShowErrorToast(noBrowserMessage) },
        )
    }

    Surface(
        shape = DeveloperCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = cardBorderColor),
        shadowElevation = cardElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_developer_info_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Compact uppercase pill badge: "DEVELOPER" + thin code outline icon
                Row(
                    modifier = Modifier
                        .clip(PixoraRadii.Full)
                        .background(PixoraGradients.tonalAccentButton)
                        .border(
                            width = 1.dp,
                            color = PixoraTheme.extendedColors.cardAccentBorder,
                            shape = PixoraRadii.Full,
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.developer_badge_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }

                // Developer Name & Role
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.developer_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(PixoraRadii.Full)
                                .background(PixoraGradients.primaryHorizontal),
                        )
                        Text(
                            text = stringResource(R.string.developer_role),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Equal-weight Dynamic Gradient Social Buttons (GitHub & LinkTree)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DynamicSocialLinkButton(
                    label = stringResource(R.string.developer_github_label),
                    accessibilityLabel = stringResource(R.string.cd_developer_github),
                    icon = GitHubVectorIcon,
                    gradientColors = listOf(
                        DeveloperGitHubStart,
                        DeveloperGitHubMid,
                        DeveloperGitHubEnd,
                    ),
                    borderColor = PixoraOnBrandGradient.copy(alpha = 0.14f),
                    glowColor = DeveloperGitHubMid.copy(alpha = if (isDark) 0.30f else 0.20f),
                    gradientShiftState = gradientShiftState,
                    reducedMotion = reducedMotion,
                    onClick = { launchDeveloperUrl(GITHUB_PROFILE_URL) },
                    testTag = "developer_github_button",
                    modifier = Modifier.weight(1f),
                )

                DynamicSocialLinkButton(
                    label = stringResource(R.string.developer_linktree_label),
                    accessibilityLabel = stringResource(R.string.cd_developer_linktree),
                    icon = LinkTreeVectorIcon,
                    gradientColors = listOf(
                        DeveloperLinkTreeStart,
                        DeveloperLinkTreeMid,
                        DeveloperLinkTreeEnd,
                    ),
                    borderColor = PixoraOnBrandGradient.copy(alpha = 0.18f),
                    glowColor = DeveloperLinkTreeMid.copy(alpha = if (isDark) 0.42f else 0.30f),
                    gradientShiftState = gradientShiftState,
                    reducedMotion = reducedMotion,
                    onClick = { launchDeveloperUrl(LINKTREE_PROFILE_URL) },
                    testTag = "developer_linktree_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DynamicSocialLinkButton(
    label: String,
    accessibilityLabel: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    borderColor: Color,
    glowColor: Color,
    gradientShiftState: State<Float>,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 520f,
        ),
        label = "social_button_press_scale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 8.dp,
                shape = DeveloperButtonShape,
                ambientColor = glowColor,
                spotColor = glowColor,
            )
            .clip(DeveloperButtonShape)
            .drawBehind {
                // Smooth living gradient sweep computed directly on the GPU draw pass
                val shift = gradientShiftState.value
                val startX = -size.width * 0.35f + (size.width * 0.70f * shift)
                val endX = startX + size.width * 1.15f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = gradientColors,
                        start = Offset(startX, 0f),
                        end = Offset(endX, size.height),
                    ),
                )
            }
            .border(
                width = 1.dp,
                color = borderColor,
                shape = DeveloperButtonShape,
            )
            .semantics { contentDescription = accessibilityLabel }
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = PixoraOnBrandGradient),
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PixoraOnBrandGradient,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = PixoraOnBrandGradient,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun openExternalBrowserLink(
    context: Context,
    url: String,
    onBrowserNotFound: () -> Unit,
) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onBrowserNotFound()
    }
}

/**
 * Crisp 24x24 vector mark for GitHub (Octocat silhouette).
 */
private val GitHubVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PixoraGitHubMark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.EvenOdd,
        ) {
            moveTo(12f, 2f)
            curveTo(6.477f, 2f, 2f, 6.484f, 2f, 12.017f)
            curveTo(2f, 16.442f, 4.865f, 20.197f, 8.839f, 21.522f)
            curveTo(9.339f, 21.613f, 9.521f, 21.305f, 9.521f, 21.039f)
            curveTo(9.521f, 20.802f, 9.513f, 20.172f, 9.508f, 19.338f)
            curveTo(6.726f, 19.943f, 6.139f, 17.995f, 6.139f, 17.995f)
            curveTo(5.684f, 16.838f, 5.029f, 16.53f, 5.029f, 16.53f)
            curveTo(4.121f, 15.909f, 5.098f, 15.922f, 5.098f, 15.922f)
            curveTo(6.101f, 15.993f, 6.629f, 16.954f, 6.629f, 16.954f)
            curveTo(7.521f, 18.485f, 8.97f, 18.043f, 9.541f, 17.787f)
            curveTo(9.631f, 17.14f, 9.889f, 16.698f, 10.175f, 16.448f)
            curveTo(7.954f, 16.195f, 5.62f, 15.335f, 5.62f, 11.498f)
            curveTo(5.62f, 10.405f, 6.01f, 9.512f, 6.649f, 8.812f)
            curveTo(6.546f, 8.559f, 6.203f, 7.54f, 6.747f, 6.161f)
            curveTo(6.747f, 6.161f, 7.587f, 5.892f, 9.497f, 7.188f)
            curveTo(10.295f, 6.966f, 11.15f, 6.855f, 12f, 6.851f)
            curveTo(12.85f, 6.855f, 13.705f, 6.966f, 14.505f, 7.188f)
            curveTo(16.413f, 5.892f, 17.251f, 6.161f, 17.251f, 6.161f)
            curveTo(17.797f, 7.54f, 17.454f, 8.559f, 17.351f, 8.812f)
            curveTo(17.991f, 9.512f, 18.379f, 10.405f, 18.379f, 11.498f)
            curveTo(18.379f, 15.345f, 16.041f, 16.192f, 13.813f, 16.44f)
            curveTo(14.172f, 16.75f, 14.491f, 17.362f, 14.491f, 18.298f)
            curveTo(14.491f, 19.639f, 14.479f, 20.721f, 14.479f, 21.039f)
            curveTo(14.479f, 21.307f, 14.659f, 21.618f, 15.167f, 21.521f)
            curveTo(19.138f, 20.194f, 22f, 16.44f, 22f, 12.017f)
            curveTo(22f, 6.484f, 17.523f, 2f, 12f, 2f)
            close()
        }
    }.build()
}

/**
 * Crisp 24x24 vector mark for LinkTree (geometric branched tree & trunk mark).
 */
private val LinkTreeVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PixoraLinkTreeMark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Upper asterisk-tree canopy
        path(fill = SolidColor(Color.White)) {
            moveTo(13.52f, 8.21f)
            lineTo(17.16f, 4.46f)
            lineTo(19.32f, 6.68f)
            lineTo(15.50f, 10.33f)
            horizontalLineTo(20.78f)
            verticalLineTo(13.39f)
            horizontalLineTo(15.48f)
            lineTo(19.32f, 17.13f)
            lineTo(17.16f, 19.30f)
            lineTo(12.00f, 14.11f)
            lineTo(6.84f, 19.30f)
            lineTo(4.68f, 17.13f)
            lineTo(8.52f, 13.39f)
            horizontalLineTo(3.22f)
            verticalLineTo(10.33f)
            horizontalLineTo(8.50f)
            lineTo(4.68f, 6.68f)
            lineTo(6.84f, 4.46f)
            lineTo(10.48f, 8.21f)
            verticalLineTo(2.50f)
            horizontalLineTo(13.52f)
            close()
        }
        // Lower vertical trunk
        path(fill = SolidColor(Color.White)) {
            moveTo(10.48f, 15.95f)
            horizontalLineTo(13.52f)
            verticalLineTo(21.50f)
            horizontalLineTo(10.48f)
            close()
        }
    }.build()
}
