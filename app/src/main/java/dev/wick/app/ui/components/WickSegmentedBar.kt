package dev.wick.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.LocalMotionPreset
import dev.wick.app.ui.theme.WickMotion
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class WickSegmentedStyle {
    /** Warm translucent amber indicator pill (filters, modal choice rows). */
    AMBER,

    /** High-contrast solid action indicator pill (White | Color, Spring physics). */
    SOLID,
}

/**
 * Direct-drag segmented control sharing the same 1:1 thumb-tracking physics,
 * edge rubber-banding, liquid stretch, and live haptic detent switching as [GlassTabs].
 */
@Composable
fun <T> WickSegmentedBar(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    style: WickSegmentedStyle = WickSegmentedStyle.AMBER,
    height: Dp = 42.dp,
    fontSize: TextUnit = 12.5.sp,
    trackColor: Color? = null,
) {
    if (options.isEmpty()) return

    val c = wickColors
    val motion = LocalMotionPreset.current
    val feel = rememberFeel()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val selectedIndex = options.indexOfFirst { it.second == selected }.coerceAtLeast(0)
    val blobPos = remember { Animatable(selectedIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var targetStretch by remember { mutableFloatStateOf(0f) }
    var dragHighlightedIndex by remember { mutableIntStateOf(selectedIndex) }

    val latestOptions by rememberUpdatedState(options)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestMotion by rememberUpdatedState(motion)

    LaunchedEffect(selectedIndex, motion) {
        if (!isDragging) {
            dragHighlightedIndex = selectedIndex
            blobPos.animateTo(selectedIndex.toFloat(), WickMotion.morph(motion))
        }
    }

    val barScale by animateFloatAsState(
        targetValue = if (isDragging) 1.014f else 1f,
        animationSpec = WickMotion.pop(motion),
        label = "segBarScale",
    )
    val smoothStretch by animateFloatAsState(
        targetValue = if (isDragging) targetStretch else 0f,
        animationSpec = WickMotion.pop(motion),
        label = "segBlobStretch",
    )

    val resolvedTrack = trackColor ?: c.chip
    val pillBg = when (style) {
        WickSegmentedStyle.AMBER -> c.amber.container
        WickSegmentedStyle.SOLID -> c.actionBg
    }
    val pillBorderBrush = when (style) {
        WickSegmentedStyle.AMBER -> Brush.verticalGradient(
            listOf(c.amber.accent, c.amber.accent.copy(alpha = 0.72f)),
        )
        WickSegmentedStyle.SOLID -> Brush.verticalGradient(
            if (c.isDark) listOf(Color(0x55FFFFFF), Color(0x14FFFFFF))
            else listOf(Color(0x40FFFFFF), Color(0x0A0F172A)),
        )
    }
    val activeInkColor = when (style) {
        WickSegmentedStyle.AMBER -> c.amber.accent
        WickSegmentedStyle.SOLID -> c.actionInk
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                scaleX = barScale
                scaleY = barScale
            }
            .clip(CircleShape)
            .background(resolvedTrack)
            .border(1.dp, c.chipBorder, CircleShape)
            .padding(3.dp),
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val count = options.size.coerceAtLeast(1)
        val segWidthDp = maxWidth / count
        val segWidthPx = (innerWidthPx / count).coerceAtLeast(1f)
        val latestSegWidthPx by rememberUpdatedState(segWidthPx)

        val blobScaleX = 1f + smoothStretch
        val blobScaleY = 1f - smoothStretch * 0.28f

        // Sliding indicator pill
        Box(
            modifier = Modifier
                .offset { IntOffset((blobPos.value * segWidthPx).roundToInt(), 0) }
                .width(segWidthDp)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = blobScaleX
                    scaleY = blobScaleY
                }
                .clip(CircleShape)
                .background(if (isDragging) pillBg.copy(alpha = 0.94f) else pillBg)
                .border(1.dp, pillBorderBrush, CircleShape),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(count) {
                    var dragPos = 0f
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            velocityTracker.resetTracking()
                            isDragging = true
                            targetStretch = 0f
                            val sw = latestSegWidthPx
                            val rawPos = offset.x / sw - 0.5f
                            dragPos = rubberbandSegment(rawPos, (count - 1).toFloat())
                            val snapped = rawPos.roundToInt().coerceIn(0, count - 1)
                            if (snapped != dragHighlightedIndex) {
                                dragHighlightedIndex = snapped
                                feel(Feel.TICK)
                            }
                            if (snapped != latestSelectedIndex) {
                                latestOptions.getOrNull(snapped)?.let { latestOnSelect(it.second) }
                            }
                            scope.launch { blobPos.snapTo(dragPos) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val sw = latestSegWidthPx
                            targetStretch = (abs(dragAmount) / 36f).coerceIn(0f, 0.10f)
                            val rawPos = change.position.x / sw - 0.5f
                            dragPos = rubberbandSegment(rawPos, (count - 1).toFloat())
                            val hovered = rawPos.roundToInt().coerceIn(0, count - 1)
                            if (hovered != dragHighlightedIndex) {
                                dragHighlightedIndex = hovered
                                feel(Feel.TICK)
                                if (hovered != latestSelectedIndex) {
                                    latestOptions.getOrNull(hovered)?.let { latestOnSelect(it.second) }
                                }
                            }
                            scope.launch { blobPos.snapTo(dragPos) }
                        },
                        onDragEnd = {
                            isDragging = false
                            targetStretch = 0f
                            val sw = latestSegWidthPx
                            val vxSlotsPerSec = (velocityTracker.calculateVelocity().x / sw).coerceIn(-8f, 8f)
                            val target = dragPos.roundToInt().coerceIn(0, count - 1)
                            dragHighlightedIndex = target
                            if (target != latestSelectedIndex) {
                                latestOptions.getOrNull(target)?.let { latestOnSelect(it.second) }
                            }
                            scope.launch {
                                blobPos.animateTo(
                                    targetValue = target.toFloat(),
                                    animationSpec = WickMotion.morph(latestMotion),
                                    initialVelocity = vxSlotsPerSec,
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            targetStretch = 0f
                            val current = latestSelectedIndex
                            dragHighlightedIndex = current
                            scope.launch {
                                blobPos.animateTo(current.toFloat(), WickMotion.morph(latestMotion))
                            }
                        },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val activeVisualIndex = if (isDragging) dragHighlightedIndex else selectedIndex
            options.forEachIndexed { index, (label, value) ->
                val isSelected = index == selectedIndex
                val isHighlighted = index == activeVisualIndex
                val textColor by animateColorAsState(
                    targetValue = if (isHighlighted) activeInkColor else c.inkSoft,
                    animationSpec = tween(140),
                    label = "segInk_$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .semantics { semSelected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (index != selectedIndex) {
                                feel(Feel.TICK)
                                onSelect(value)
                            }
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = fontSize,
                        fontWeight = if (style == WickSegmentedStyle.SOLID) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun rubberbandSegment(value: Float, max: Float): Float {
    if (value < 0f) return value * 0.24f
    if (value > max) return max + (value - max) * 0.24f
    return value
}
