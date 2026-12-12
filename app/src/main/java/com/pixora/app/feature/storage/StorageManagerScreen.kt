package com.pixora.app.feature.storage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixora.app.R
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSubScreenTopBar
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraMonoSmall
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private const val PIE_SWEEP_DURATION_MS = 1000

private data class ArcSegment(
    val slice: StorageSliceUi,
    val startAngle: Float,
    val sweepAngle: Float,
)

@Composable
fun StorageManagerScreen(
    viewModel: StorageManagerViewModel,
    onNavigateBack: () -> Unit,
    onManageCategoriesClick: () -> Unit,
    onBackupRestoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()

    // Fill-in sweep animation (0f -> 1f over 1000ms with quintic ease-out)
    val sweepProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(uiState.isLoading, uiState.totalBytes, reducedMotion) {
        if (!uiState.isLoading) {
            if (reducedMotion) {
                sweepProgress.snapTo(1f)
            } else {
                sweepProgress.snapTo(0f)
                sweepProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = PIE_SWEEP_DURATION_MS,
                        easing = PixoraMotion.EnterEasing,
                    ),
                )
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("storage_manager_screen"),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PixoraSubScreenTopBar(
                title = stringResource(R.string.storage_manager_title),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("storage_manager_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // 1. Animated Fill-In Donut / Pie Chart Hero Card
                    item(key = "storage_donut_chart_card") {
                        StorageDonutChartCard(
                            uiState = uiState,
                            sweepProgress = sweepProgress.value,
                            reducedMotion = reducedMotion,
                            onSelectSlice = viewModel::selectSlice,
                        )
                    }

                    // 2. Breakdown Section Header
                    item(key = "storage_breakdown_header") {
                        Text(
                            text = stringResource(R.string.storage_manager_breakdown_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    if (uiState.slices.isEmpty() || uiState.totalBytes == 0L) {
                        item(key = "storage_empty_card") {
                            StorageEmptyCard()
                        }
                    } else {
                        items(
                            items = uiState.slices,
                            key = { it.id },
                        ) { slice ->
                            StorageCategoryRowCard(
                                slice = slice,
                                isSelected = uiState.selectedSliceId == slice.id,
                                sweepProgress = sweepProgress.value,
                                onClick = { viewModel.selectSlice(slice.id) },
                            )
                        }
                    }

                    // 3. Shortcut Action Buttons ("Manage Categories" & "Backup & Restore")
                    item(key = "storage_shortcuts") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixoraGradientButton(
                                text = stringResource(R.string.settings_manage_categories),
                                leadingIcon = Icons.Outlined.Category,
                                onClick = onManageCategoriesClick,
                                testTag = "storage_manage_categories_button",
                            )
                            OutlinedButton(
                                onClick = onBackupRestoreClick,
                                shape = PixoraRadii.Full,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("storage_backup_restore_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Backup,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_backup_restore),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageDonutChartCard(
    uiState: StorageManagerUiState,
    sweepProgress: Float,
    reducedMotion: Boolean,
    onSelectSlice: (String?) -> Unit,
) {
    val activeSlices = remember(uiState.slices) {
        uiState.slices.filter { it.bytes > 0L }
    }
    val segments = remember(activeSlices, uiState.totalBytes) {
        buildArcSegments(activeSlices, uiState.totalBytes)
    }

    // Smooth radial expansion scale per selected slice (1.0f -> 1.05f)
    val selectedScale by animateFloatAsState(
        targetValue = if (uiState.selectedSliceId != null) 1.05f else 1.0f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.76f, stiffness = 420f),
        label = "storage_slice_expand",
    )

    val emptyTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_donut_chart_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .testTag("storage_donut_chart"),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(segments) {
                            detectTapGestures { tapOffset ->
                                if (segments.isEmpty()) return@detectTapGestures
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                val dx = tapOffset.x - centerX
                                val dy = tapOffset.y - centerY
                                val dist = hypot(dx, dy)
                                val outerRadius = (minOf(size.width, size.height) / 2f) * 0.94f
                                val innerRadius = outerRadius * 0.44f

                                if (dist < innerRadius) {
                                    // Tap center clears active slice back to total readout
                                    onSelectSlice(null)
                                    return@detectTapGestures
                                }
                                if (dist <= outerRadius) {
                                    var angle = (atan2(dy, dx) * 180.0 / PI).toFloat()
                                    // Normalize relative to -90deg top start
                                    angle = (angle + 90f + 360f) % 360f
                                    val matched = segments.firstOrNull { seg ->
                                        val start = (seg.startAngle + 90f + 360f) % 360f
                                        val end = start + seg.sweepAngle
                                        angle in start..end
                                    }
                                    if (matched != null) {
                                        onSelectSlice(matched.slice.id)
                                    }
                                }
                            }
                        },
                ) {
                    val strokePx = 28.dp.toPx()
                    val baseDiameter = minOf(size.width, size.height) - strokePx - 18.dp.toPx()
                    val baseRadius = (baseDiameter / 2f).coerceAtLeast(1f)
                    val baseTopLeft = Offset(
                        x = (size.width - baseDiameter) / 2f,
                        y = (size.height - baseDiameter) / 2f,
                    )

                    // Background track ring
                    drawArc(
                        color = emptyTrackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = baseTopLeft,
                        size = Size(baseDiameter, baseDiameter),
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                    )

                    if (segments.isNotEmpty() && sweepProgress > 0f) {
                        val totalRevealedAngle = 360f * sweepProgress
                        val gapDegrees = if (segments.size > 1) 2.6f else 0f

                        segments.forEach { segment ->
                            val segOffsetFromTop = (segment.startAngle + 90f + 360f) % 360f
                            val visibleSweep = (totalRevealedAngle - segOffsetFromTop)
                                .coerceIn(0f, segment.sweepAngle)

                            if (visibleSweep > 0.2f) {
                                val effectiveSweep = (visibleSweep - gapDegrees).coerceAtLeast(0.5f)
                                val isSelected = uiState.selectedSliceId == segment.slice.id
                                val isDimmed = uiState.selectedSliceId != null && !isSelected

                                val scaleFactor = if (isSelected) selectedScale else 1f
                                val scaledRadius = baseRadius * scaleFactor
                                val scaledDiameter = scaledRadius * 2f
                                val scaledTopLeft = Offset(
                                    x = (size.width - scaledDiameter) / 2f,
                                    y = (size.height - scaledDiameter) / 2f,
                                )
                                val arcStroke = if (isSelected) strokePx + 4.dp.toPx() else strokePx

                                // Soft outer highlight glow when slice is actively selected
                                if (isSelected) {
                                    drawArc(
                                        color = segment.slice.color.copy(alpha = 0.24f),
                                        startAngle = segment.startAngle,
                                        sweepAngle = effectiveSweep,
                                        useCenter = false,
                                        topLeft = scaledTopLeft,
                                        size = Size(scaledDiameter, scaledDiameter),
                                        style = Stroke(
                                            width = arcStroke + 8.dp.toPx(),
                                            cap = StrokeCap.Butt,
                                        ),
                                    )
                                }

                                drawArc(
                                    color = segment.slice.color.copy(
                                        alpha = if (isDimmed) 0.35f else 1f,
                                    ),
                                    startAngle = segment.startAngle,
                                    sweepAngle = effectiveSweep,
                                    useCenter = false,
                                    topLeft = scaledTopLeft,
                                    size = Size(scaledDiameter, scaledDiameter),
                                    style = Stroke(width = arcStroke, cap = StrokeCap.Butt),
                                )
                            }
                        }
                    }
                }

                // Center Readout (Total Offline Storage or Selected Category Detail)
                AnimatedContent(
                    targetState = uiState.selectedSlice,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                        }
                    },
                    label = "storage_center_readout",
                    modifier = Modifier.padding(horizontal = 36.dp),
                ) { selected ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (selected == null) {
                            Text(
                                text = uiState.totalFormattedSize,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("storage_total_readout"),
                            )
                            Text(
                                text = stringResource(R.string.storage_manager_total_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                            Text(
                                text = if (uiState.totalProductCount == 1) {
                                    stringResource(R.string.categories_product_count_one)
                                } else {
                                    stringResource(
                                        R.string.categories_product_count_many,
                                        uiState.totalProductCount,
                                    )
                                },
                                style = PixoraMonoSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        } else {
                            Text(
                                text = selected.formattedSize,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = selected.color,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = selected.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            val subText = if (selected.isAppData) {
                                String.format(Locale.US, "%.1f%%", selected.percentage)
                            } else {
                                val countStr = if (selected.productCount == 1) {
                                    stringResource(R.string.categories_product_count_one)
                                } else {
                                    stringResource(
                                        R.string.categories_product_count_many,
                                        selected.productCount,
                                    )
                                }
                                "$countStr • ${String.format(Locale.US, "%.1f%%", selected.percentage)}"
                            }
                            Text(
                                text = subText,
                                style = PixoraMonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.storage_manager_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StorageCategoryRowCard(
    slice: StorageSliceUi,
    isSelected: Boolean,
    sweepProgress: Float,
    onClick: () -> Unit,
) {
    val barTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val fraction = (slice.percentage / 100f).coerceIn(0f, 1f)

    Surface(
        shape = PixoraRadii.Xl,
        color = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                slice.color.copy(alpha = 0.75f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(PixoraRadii.Xl)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("storage_category_row_${slice.id}"),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(PixoraRadii.Full)
                            .background(slice.color),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val countSubtitle = if (slice.isAppData) {
                            stringResource(R.string.storage_manager_app_data_subtitle)
                        } else if (slice.productCount == 1) {
                            stringResource(R.string.categories_product_count_one)
                        } else {
                            stringResource(R.string.categories_product_count_many, slice.productCount)
                        }
                        Text(
                            text = countSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = slice.formattedSize,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", slice.percentage),
                        style = PixoraMonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Animated horizontal fill bar synced with chart sweep
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(PixoraRadii.Full)
                    .drawBehind {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(color = barTrackColor, cornerRadius = radius)
                        val fillWidth = (size.width * fraction * sweepProgress)
                            .coerceIn(0f, size.width)
                        if (fillWidth > 0f) {
                            drawRoundRect(
                                color = slice.color,
                                size = Size(fillWidth, size.height),
                                cornerRadius = radius,
                            )
                        }
                    },
            )
        }
    }
}

@Composable
private fun StorageEmptyCard() {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_empty_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(PixoraRadii.Full)
                    .background(PixoraGradients.tonalAccentButton)
                    .border(
                        width = 1.dp,
                        color = PixoraTheme.extendedColors.cardAccentBorder,
                        shape = PixoraRadii.Full,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = stringResource(R.string.storage_manager_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.storage_manager_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun buildArcSegments(
    slices: List<StorageSliceUi>,
    totalBytes: Long,
): List<ArcSegment> {
    if (slices.isEmpty() || totalBytes <= 0L) return emptyList()
    var currentStart = -90f
    return slices.map { slice ->
        val sweep = (slice.bytes.toFloat() / totalBytes.toFloat()) * 360f
        val segment = ArcSegment(
            slice = slice,
            startAngle = currentStart,
            sweepAngle = sweep,
        )
        currentStart += sweep
        segment
    }
}
