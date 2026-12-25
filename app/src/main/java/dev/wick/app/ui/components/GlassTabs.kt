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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.LocalMotionPreset
import dev.wick.app.ui.theme.LocalSolidGlass
import dev.wick.app.ui.theme.WickMotion
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class GlassTabItem(
    val id: String,
    val label: String,
    val glyph: WickGlyph,
)

/** Soft edge resistance inspired by Apple Fluid Interfaces rubber-banding. */
private fun rubberbandIndex(raw: Float, maxIndex: Float): Float {
    val limit = 0.22f
    return when {
        raw < 0f -> {
            val over = -raw
            -(over * limit) / (limit + over)
        }
        raw > maxIndex -> {
            val over = raw - maxIndex
            maxIndex + (over * limit) / (limit + over)
        }
        else -> raw
    }
}

/**
 * Floating Liquid Glass capsule dock (GlassTabs):
 * - Real Android 13+ AGSL backdrop blur, convex bezel refraction, subtle chromatic edge & Fresnel rim
 * - Tap OR drag the liquid lens pill across tabs with 1:1 tracking, rubber-banding, and velocity handoff
 * - Honors Calm/Bouncy/Jelly spring presets, haptic Tick detents, and SolidGlass accessibility mode
 */
@Composable
fun GlassTabs(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val motion = LocalMotionPreset.current
    val solidGlass = LocalSolidGlass.current
    val feel = rememberFeel()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val blobPos = remember { Animatable(selectedIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var targetStretch by remember { mutableFloatStateOf(0f) }
    var dragHighlightedIndex by remember { mutableIntStateOf(selectedIndex) }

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
        targetValue = if (isDragging) 1.022f else 1f,
        animationSpec = WickMotion.pop(motion),
        label = "barScale",
    )
    val smoothStretch by animateFloatAsState(
        targetValue = if (isDragging) targetStretch else 0f,
        animationSpec = WickMotion.pop(motion),
        label = "blobStretch",
    )

    val glassTint = if (c.isDark) Color(0x8C0E1320) else Color(0x96F7FAFF)
    val fallbackBarColor = if (solidGlass) c.card else c.glassBar
    val barBorder = if (solidGlass) c.inkMuted else c.glassBorder

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = barScale
                scaleY = barScale
            }
            .shadow(elevation = 18.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .liquidGlassSurface(
                cornerRadius = 29.dp,
                tint = glassTint,
                isDark = c.isDark,
                blurRadius = 20.dp,
                refractionAmount = 14.dp,
                bezelWidth = 22.dp,
                chromaticDispersion = 1.6.dp,
                vibrancy = if (c.isDark) 1.28f else 1.18f,
                fallbackColor = fallbackBarColor,
            )
            .border(1.dp, barBorder, CircleShape)
            .padding(4.dp),
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val count = items.size.coerceAtLeast(1)
        val tabWidthDp = maxWidth / count
        val tabWidthPx = (innerWidthPx / count).coerceAtLeast(1f)
        val latestTabWidthPx by rememberUpdatedState(tabWidthPx)

        // Smooth liquid-glass stretch while dragging
        val blobScaleX = 1f + smoothStretch
        val blobScaleY = 1f - smoothStretch * 0.36f
        val blobRimBrush = Brush.verticalGradient(
            colors = if (c.isDark) {
                listOf(Color(0x66FFFFFF), Color(0x14FFFFFF))
            } else {
                listOf(Color(0x40FFFFFF), Color(0x0A0F172A))
            },
        )

        Box(
            modifier = Modifier
                .offset { IntOffset((blobPos.value * tabWidthPx).roundToInt(), 0) }
                .width(tabWidthDp)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = blobScaleX
                    scaleY = blobScaleY
                }
                .clip(CircleShape)
                .background(
                    if (isDragging && !solidGlass) c.glassBlob.copy(alpha = 0.92f) else c.glassBlob,
                )
                .border(0.8.dp, blobRimBrush, CircleShape),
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
                            val tw = latestTabWidthPx
                            val rawPos = offset.x / tw - 0.5f
                            dragPos = rubberbandIndex(rawPos, (count - 1).toFloat())
                            val snapped = rawPos.roundToInt().coerceIn(0, count - 1)
                            if (snapped != dragHighlightedIndex) {
                                dragHighlightedIndex = snapped
                                feel(Feel.TICK)
                            }
                            if (snapped != latestSelectedIndex) {
                                latestOnSelect(snapped)
                            }
                            scope.launch { blobPos.snapTo(dragPos) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val tw = latestTabWidthPx
                            targetStretch = (abs(dragAmount) / 34f).coerceIn(0f, 0.12f)
                            val rawPos = change.position.x / tw - 0.5f
                            dragPos = rubberbandIndex(rawPos, (count - 1).toFloat())
                            val hovered = rawPos.roundToInt().coerceIn(0, count - 1)
                            if (hovered != dragHighlightedIndex) {
                                dragHighlightedIndex = hovered
                                feel(Feel.TICK)
                                if (hovered != latestSelectedIndex) {
                                    latestOnSelect(hovered)
                                }
                            }
                            scope.launch { blobPos.snapTo(dragPos) }
                        },
                        onDragEnd = {
                            isDragging = false
                            targetStretch = 0f
                            val tw = latestTabWidthPx
                            val vxSlotsPerSec = (velocityTracker.calculateVelocity().x / tw).coerceIn(-8f, 8f)
                            val target = dragPos.roundToInt().coerceIn(0, count - 1)
                            dragHighlightedIndex = target
                            if (target != latestSelectedIndex) {
                                latestOnSelect(target)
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
                            scope.launch { blobPos.animateTo(current.toFloat(), WickMotion.morph(latestMotion)) }
                        },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val activeVisualIndex = if (isDragging) dragHighlightedIndex else selectedIndex
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val isHighlighted = index == activeVisualIndex
                val activeSwell by animateFloatAsState(
                    targetValue = if (isHighlighted && isDragging) WickMotion.blobSwell(motion) else 1f,
                    animationSpec = WickMotion.pop(motion),
                    label = "tabSwell",
                )
                val ink by animateColorAsState(
                    targetValue = if (isHighlighted) c.glassBlobInk else c.glassRestInk,
                    animationSpec = tween(140),
                    label = "tabInk_$index",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (index != selectedIndex) {
                                feel(Feel.TICK)
                                onSelect(index)
                            }
                        }
                        .graphicsLayer {
                            scaleX = activeSwell
                            scaleY = activeSwell
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                ) {
                    WickIcon(glyph = item.glyph, tint = ink, size = 19.dp)
                    Text(
                        text = item.label,
                        color = ink,
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
