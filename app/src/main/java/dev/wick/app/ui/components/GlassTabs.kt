package dev.wick.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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

/**
 * Artefact-inspired floating liquid-glass capsule dock (GlassTabs):
 * - 4 equal-width slots with persistent semibold labels (zero mystery-meat icons)
 * - Tap OR drag the jelly-lens blob across tabs with velocity-driven squash & stretch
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
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex, motion) {
        if (!isDragging) {
            blobPos.animateTo(selectedIndex.toFloat(), WickMotion.morph(motion))
        }
    }

    val barScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = WickMotion.pop(motion),
        label = "barScale",
    )

    val barColor = if (solidGlass) c.card else c.glassBar
    val barBorder = if (solidGlass) c.inkMuted else c.glassBorder

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = barScale
                scaleY = barScale
            }
            .shadow(elevation = 16.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(barColor)
            .border(1.dp, barBorder, CircleShape)
            .padding(4.dp),
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val count = items.size.coerceAtLeast(1)
        val tabWidthDp = maxWidth / count
        val tabWidthPx = innerWidthPx / count

        // Draggable / sliding jelly-lens pill
        val stretchFactor = (abs(dragVelocity) / 28f).coerceIn(0f, 0.22f)
        val blobScaleX = 1f + stretchFactor
        val blobScaleY = 1f - stretchFactor * 0.45f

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
                .background(c.glassBlob),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(count, motion) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            dragVelocity = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragVelocity = dragAmount
                            val next = (blobPos.value + dragAmount / tabWidthPx).coerceIn(0f, (count - 1).toFloat())
                            scope.launch { blobPos.snapTo(next) }
                        },
                        onDragEnd = {
                            isDragging = false
                            dragVelocity = 0f
                            val target = blobPos.value.roundToInt().coerceIn(0, count - 1)
                            if (target != selectedIndex) {
                                feel(Feel.TICK)
                                onSelect(target)
                            }
                            scope.launch { blobPos.animateTo(target.toFloat(), WickMotion.morph(motion)) }
                        },
                        onDragCancel = {
                            isDragging = false
                            dragVelocity = 0f
                            scope.launch { blobPos.animateTo(selectedIndex.toFloat(), WickMotion.morph(motion)) }
                        },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val activeSwell by animateFloatAsState(
                    targetValue = if (isSelected && isDragging) WickMotion.blobSwell(motion) else 1f,
                    animationSpec = WickMotion.pop(motion),
                    label = "tabSwell",
                )
                val ink = if (isSelected) c.glassBlobInk else c.glassRestInk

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
