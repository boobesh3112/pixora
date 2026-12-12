package com.pixora.app.feature.splash

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixora.app.R
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

private const val LOGO_ENTRANCE_DURATION_MS = 350
private const val WORDMARK_START_DELAY_MS = 200L
private const val WORDMARK_CHAR_STAGGER_MS = 75L
private const val WORDMARK_CHAR_DURATION_MS = 450
private const val TAGLINE_CHAR_STAGGER_MS = 32L
private const val TAGLINE_CHAR_DURATION_MS = 180
private const val FINAL_LOCKUP_HOLD_MS = 650L

private val WORDMARK_MAX_BLUR = 14.dp
private val WORDMARK_SLIDE_OFFSET = 6.dp
private val TAGLINE_MAX_BLUR = 8.dp
private val TAGLINE_SETTLE_OFFSET = 3.dp

private data class IndexedWord(
    val word: String,
    val startIndex: Int,
)

@Composable
fun SplashScreen(
    isPrefsLoaded: Boolean,
    onboardingCompleted: Boolean,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brandWordmark = stringResource(R.string.brand_wordmark)
    val brandTagline = stringResource(R.string.brand_tagline)
    val skipActionLabel = stringResource(R.string.action_skip)

    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val initialProgress = if (reducedMotion) 1f else 0f

    val logoProgress = remember(reducedMotion) { Animatable(initialProgress) }
    val wordmarkProgressList = remember(brandWordmark, reducedMotion) {
        List(brandWordmark.length) { Animatable(initialProgress) }
    }
    val taglineProgressList = remember(brandTagline, reducedMotion) {
        List(brandTagline.length) { Animatable(initialProgress) }
    }

    val currentIsPrefsLoaded by rememberUpdatedState(isPrefsLoaded)
    val currentOnboardingCompleted by rememberUpdatedState(onboardingCompleted)
    val currentOnNavigateToOnboarding by rememberUpdatedState(onNavigateToOnboarding)
    val currentOnNavigateToHome by rememberUpdatedState(onNavigateToHome)

    var skipRequested by remember { mutableStateOf(false) }
    var hasNavigated by remember { mutableStateOf(false) }

    fun navigateOnce() {
        if (hasNavigated || !currentIsPrefsLoaded) return
        hasNavigated = true
        if (currentOnboardingCompleted) {
            currentOnNavigateToHome()
        } else {
            currentOnNavigateToOnboarding()
        }
    }

    // Immediate navigation if the user tapped to skip before preferences finished loading
    LaunchedEffect(skipRequested, isPrefsLoaded) {
        if (skipRequested && isPrefsLoaded) {
            navigateOnce()
        }
    }

    // Coordinated sequential entrance choreography (Steps 1 -> 2 -> 3 -> 4)
    LaunchedEffect(brandWordmark, brandTagline, reducedMotion) {
        if (!reducedMotion) {
            coroutineScope {
                // Step 1: Logo Mark Entrance (0ms - 350ms)
                val logoJob = launch {
                    logoProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = LOGO_ENTRANCE_DURATION_MS,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                }

                // Step 2: "PIXORA" Wordmark smooth blurred left-to-right fade-in (starts at 200ms)
                delay(WORDMARK_START_DELAY_MS)
                val wordmarkJobs = wordmarkProgressList.mapIndexed { index, animatable ->
                    launch {
                        if (index > 0) {
                            delay(index * WORDMARK_CHAR_STAGGER_MS)
                        }
                        animatable.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = WORDMARK_CHAR_DURATION_MS,
                                easing = FastOutSlowInEasing,
                            ),
                        )
                    }
                }

                // Strictly wait until the logo and every letter of "PIXORA" complete
                logoJob.join()
                wordmarkJobs.joinAll()

                // Step 3: Tagline blurred typing reveal (starts ONLY after "PIXORA" completes)
                val taglineJobs = taglineProgressList.mapIndexed { index, animatable ->
                    launch {
                        if (index > 0) {
                            delay(index * TAGLINE_CHAR_STAGGER_MS)
                        }
                        animatable.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = TAGLINE_CHAR_DURATION_MS,
                                easing = FastOutSlowInEasing,
                            ),
                        )
                    }
                }

                taglineJobs.joinAll()
            }
        }

        // Step 4: Hold completed brand lockup for 650ms, then navigate smoothly
        delay(FINAL_LOCKUP_HOLD_MS)
        if (!currentIsPrefsLoaded) {
            snapshotFlow { currentIsPrefsLoaded }.first { it }
        }
        navigateOnce()
    }

    val skipInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(
                interactionSource = skipInteractionSource,
                indication = null,
                onClickLabel = skipActionLabel,
            ) {
                skipRequested = true
                navigateOnce()
            }
            .testTag("splash_screen"),
    ) {
        // Subtle soft blue-to-violet radial ambient glow at center (Stitch exact spec)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = minOf(size.width, size.height) * 0.44f
            drawCircle(
                brush = PixoraGradients.splashAmbientGlow(center = center, radius = radius),
                radius = radius,
                center = center,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Optical top spacer matching Stitch h-12
            Spacer(modifier = Modifier.height(48.dp))

            // Center brand focal point
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Step 1: Actual PIXORA adaptive logo mark (112dp squircle with 28dp corners)
                val logoScale = 0.92f + (0.08f * logoProgress.value)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = logoProgress.value
                            scaleX = logoScale
                            scaleY = logoScale
                        }
                        .size(112.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = PixoraRadii.Xxl,
                            ambientColor = PixoraBrandBlue.copy(alpha = 0.25f),
                            spotColor = PixoraBrandBlue.copy(alpha = 0.30f),
                        )
                        .clip(PixoraRadii.Xxl)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                            shape = PixoraRadii.Xxl,
                        )
                        .testTag("splash_logo_mark"),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pixora_splash_logo),
                        contentDescription = stringResource(R.string.cd_pixora_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Step 2 & Step 3: Wordmark & Tagline
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimatedBrandWordmark(
                        wordmark = brandWordmark,
                        charProgressList = wordmarkProgressList,
                    )
                    AnimatedBrandTagline(
                        tagline = brandTagline,
                        charProgressList = taglineProgressList,
                    )
                }
            }

            // Bottom subtle indeterminate brand gradient loading bar (128dp x 4dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                PixoraIndeterminateLoadingBar(reducedMotion = reducedMotion)
            }
        }
    }
}

@Composable
private fun AnimatedBrandWordmark(
    wordmark: String,
    charProgressList: List<Animatable<Float, AnimationVector1D>>,
) {
    val density = LocalDensity.current
    val letterSpacingDp = with(density) { 2.4.sp.toDp() }
    val slideOffsetPx = with(density) { WORDMARK_SLIDE_OFFSET.toPx() }
    val letterStyle = MaterialTheme.typography.displayMedium.copy(letterSpacing = 0.sp)
    val textColor = MaterialTheme.colorScheme.onSurface

    Row(
        horizontalArrangement = Arrangement.spacedBy(letterSpacingDp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = wordmark }
            .testTag("splash_brand_wordmark"),
    ) {
        wordmark.forEachIndexed { index, ch ->
            val progress = charProgressList.getOrNull(index)?.value ?: 1f
            val blurRadius = ((1f - progress) * WORDMARK_MAX_BLUR.value).dp
            val translationX = -(1f - progress) * slideOffsetPx

            Text(
                text = ch.toString(),
                style = letterStyle,
                color = textColor,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = progress
                        this.translationX = translationX
                    }
                    .compatBlur(
                        radius = blurRadius,
                        maxRadius = WORDMARK_MAX_BLUR,
                    ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimatedBrandTagline(
    tagline: String,
    charProgressList: List<Animatable<Float, AnimationVector1D>>,
) {
    val density = LocalDensity.current
    val settleOffsetPx = with(density) { TAGLINE_SETTLE_OFFSET.toPx() }
    val wordSpacingDp = with(density) { 4.5.sp.toDp() }
    val charStyle = MaterialTheme.typography.titleMedium
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    val indexedWords = remember(tagline) { splitIntoIndexedWords(tagline) }

    // All characters are pre-composed at alpha = 0f inside word-grouped spans so
    // the tagline stays centered across all screen widths without shifting or jumping.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(wordSpacingDp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = tagline }
            .testTag("splash_brand_tagline"),
    ) {
        indexedWords.forEach { indexedWord ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                indexedWord.word.forEachIndexed { charOffset, ch ->
                    val globalIndex = indexedWord.startIndex + charOffset
                    val progress = charProgressList.getOrNull(globalIndex)?.value ?: 1f
                    val blurRadius = ((1f - progress) * TAGLINE_MAX_BLUR.value).dp
                    val translationY = (1f - progress) * settleOffsetPx

                    Text(
                        text = ch.toString(),
                        style = charStyle,
                        color = textColor,
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = progress
                                this.translationY = translationY
                            }
                            .compatBlur(
                                radius = blurRadius,
                                maxRadius = TAGLINE_MAX_BLUR,
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Applies native GPU blur on Android 12+ (API 31+) with unbounded edges so letter
 * halos never clip harshly, and gracefully falls back to smooth alpha + subtle
 * scale (0.96f -> 1f) on API 26-30.
 */
private fun Modifier.compatBlur(
    radius: Dp,
    maxRadius: Dp = WORDMARK_MAX_BLUR,
): Modifier {
    if (radius <= 0.dp) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(
            radius = radius,
            edgeTreatment = BlurredEdgeTreatment.Unbounded,
        )
    } else {
        val fraction = (radius.value / maxRadius.value.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val fallbackScale = 1f - (0.04f * fraction) // 0.96f -> 1f
        val fallbackAlpha = 1f - (0.35f * fraction) // subtle extra softness while settling
        this.graphicsLayer {
            scaleX = fallbackScale
            scaleY = fallbackScale
            alpha = fallbackAlpha
        }
    }
}

private fun splitIntoIndexedWords(text: String): List<IndexedWord> {
    val words = mutableListOf<IndexedWord>()
    var index = 0
    while (index < text.length) {
        while (index < text.length && text[index].isWhitespace()) {
            index++
        }
        val start = index
        while (index < text.length && !text[index].isWhitespace()) {
            index++
        }
        if (start < index) {
            words.add(IndexedWord(word = text.substring(start, index), startIndex = start))
        }
    }
    return words
}

private fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
}.getOrDefault(false)

@Composable
private fun PixoraIndeterminateLoadingBar(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    if (reducedMotion) {
        Canvas(
            modifier = modifier
                .width(128.dp)
                .height(4.dp)
                .clip(PixoraRadii.Full)
                .background(trackColor),
        ) {
            val barWidth = size.width * 0.48f
            val startX = (size.width - barWidth) / 2f
            drawRoundRect(
                brush = PixoraGradients.primaryHorizontal,
                topLeft = Offset(startX, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loader")
    val progress by infiniteTransition.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1400,
                easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f),
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "splash_bar_offset",
    )

    Canvas(
        modifier = modifier
            .width(128.dp)
            .height(4.dp)
            .clip(PixoraRadii.Full)
            .background(trackColor),
    ) {
        val barWidth = size.width * 0.48f
        val startX = progress * size.width
        drawRoundRect(
            brush = PixoraGradients.primaryHorizontal,
            topLeft = Offset(startX, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
    }
}
