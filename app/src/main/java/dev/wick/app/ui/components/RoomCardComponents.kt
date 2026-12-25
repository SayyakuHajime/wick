package dev.wick.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.RoomSummary
import dev.wick.app.domain.ScenePreset
import dev.wick.app.ui.screens.presetPhotoRes
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.kelvinOrbColors
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlin.math.roundToInt

private val FallbackRoomVisuals: List<Pair<WickGlyph, ScenePreset>> = listOf(
    WickGlyph.ROOM_BED to ScenePreset.COZY,
    WickGlyph.ROOM_SOFA to ScenePreset.RELAX,
    WickGlyph.ROOM_DESK to ScenePreset.FOCUS,
    WickGlyph.ROOM_PENDANT to ScenePreset.BRIGHT,
    WickGlyph.ROOM_DOORWAY to ScenePreset.WAKE_UP,
    WickGlyph.LAMP to ScenePreset.READING,
    WickGlyph.DOWNLIGHT to ScenePreset.SPA,
    WickGlyph.MOVIE to ScenePreset.MOVIE,
)

/**
 * Deterministically maps a room name to a distinct icon and bundled architectural cover photo
 * so multi-room cards feel immediately recognizable with zero configuration.
 */
fun roomVisualFor(roomName: String, fallbackIndex: Int = 0): Pair<WickGlyph, ScenePreset> {
    val n = roomName.trim().lowercase()
    return when {
        n.contains("bed") || n.contains("kamar") || n.contains("sleep") || n.contains("master") ->
            WickGlyph.ROOM_BED to ScenePreset.COZY
        n.contains("living") || n.contains("lounge") || n.contains("family") || n.contains("tamu") || n.contains("sofa") ->
            WickGlyph.ROOM_SOFA to ScenePreset.RELAX
        n.contains("study") || n.contains("office") || n.contains("desk") || n.contains("work") || n.contains("kerja") ->
            WickGlyph.ROOM_DESK to ScenePreset.FOCUS
        n.contains("kitchen") || n.contains("dining") || n.contains("dapur") || n.contains("makan") ->
            WickGlyph.ROOM_PENDANT to ScenePreset.BRIGHT
        n.contains("hall") || n.contains("entry") || n.contains("corridor") || n.contains("porch") || n.contains("teras") || n.contains("balcony") ->
            WickGlyph.ROOM_DOORWAY to ScenePreset.WAKE_UP
        n.contains("bath") || n.contains("spa") || n.contains("mandi") ->
            WickGlyph.DOWNLIGHT to ScenePreset.SPA
        n.contains("movie") || n.contains("cinema") || n.contains("tv") || n.contains("media") ->
            WickGlyph.MOVIE to ScenePreset.MOVIE
        n.contains("game") || n.contains("gaming") ->
            WickGlyph.SPARK to ScenePreset.GAMING
        else -> FallbackRoomVisuals[fallbackIndex.mod(FallbackRoomVisuals.size)]
    }
}

/**
 * Compact whole-house summary strip shown in multi-room mode with a 1-tap All Off / All On master control.
 */
@Composable
fun HouseSummaryBar(
    onRoomsCount: Int,
    totalRoomsCount: Int,
    totalLightsCount: Int,
    onSetAllPower: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val feel = rememberFeel()
    val anyOn = onRoomsCount > 0
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.cardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (anyOn) c.powerOnBg else Color(0xFF475569)),
            )
            Column {
                Text(
                    text = if (anyOn) {
                        "$onRoomsCount of $totalRoomsCount rooms on"
                    } else {
                        "All $totalRoomsCount rooms off"
                    },
                    color = c.ink,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$totalLightsCount lights on local Wi-Fi",
                    color = c.inkMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }

        val pillBg by animateColorAsState(
            targetValue = if (anyOn) c.amber.container else c.chip,
            label = "masterPillBg",
        )
        val pillBorder by animateColorAsState(
            targetValue = if (anyOn) c.amber.border else c.chipBorder,
            label = "masterPillBorder",
        )
        val pillInk by animateColorAsState(
            targetValue = if (anyOn) c.amber.accent else c.ink,
            label = "masterPillInk",
        )

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .border(1.dp, pillBorder, CircleShape)
                .springPressable {
                    feel(Feel.TICK)
                    onSetAllPower(!anyOn)
                }
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (anyOn) "All Off" else "All On",
                color = pillInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

/**
 * Full-width tactile room dimmer card with distinct architectural photo backdrop,
 * room-specific vector icon badge, inline horizontal drag-to-dim progress wash, and 1-tap power toggle.
 */
@Composable
fun RoomDimmerPhotoCard(
    room: RoomSummary,
    roomIndex: Int,
    onOpenRoom: () -> Unit,
    onTogglePower: () -> Unit,
    onScrubBrightness: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val feel = rememberFeel()
    val (glyph, coverPreset) = remember(room.name, roomIndex) { roomVisualFor(room.name, roomIndex) }
    val (orbWarm, _) = kelvinOrbColors(room.kelvin)
    val accent = room.rgb?.let { (r, g, b) -> Color(r, g, b) } ?: orbWarm

    val shape = RoundedCornerShape(22.dp)
    var widthPx by remember { mutableIntStateOf(1) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    var isDragging by remember { mutableStateOf(false) }

    val latestOpenRoom by rememberUpdatedState(onOpenRoom)
    val latestScrub by rememberUpdatedState(onScrubBrightness)
    val latestFeel by rememberUpdatedState(feel)

    val fillTarget = if (room.isOn) (room.brightness / 100f).coerceIn(0.06f, 1f) else 0f
    val fillFraction by animateFloatAsState(
        targetValue = fillTarget,
        animationSpec = tween(durationMillis = if (isDragging) 30 else 220),
        label = "roomFill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (room.isOn) accent.copy(alpha = 0.48f) else c.cardBorder,
        label = "roomBorder",
    )

    val photoMatrix = remember(room.isOn, room.brightness) {
        ColorMatrix().apply {
            if (room.isOn) {
                setToSaturation(1.12f)
            } else {
                setToSaturation(0.12f)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(shape)
            .background(Color(0xFF0E1320))
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(room.name) {
                detectTapGestures(onTap = {
                    latestFeel(Feel.TICK)
                    latestOpenRoom()
                })
            }
            .pointerInput(room.name) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        lastHapticBucket = -1
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usableWidth = (widthPx - 140f).coerceAtLeast(120f)
                        val pct = ((change.position.x / usableWidth) * 100f).roundToInt().coerceIn(1, 100)
                        val bucket = pct / 10
                        if (bucket != lastHapticBucket) {
                            lastHapticBucket = bucket
                            latestFeel(Feel.TICK)
                        }
                        latestScrub(pct)
                    },
                )
            },
    ) {
        // 1. Distinct architectural room photo
        Image(
            painter = painterResource(id = presetPhotoRes(coverPreset)),
            contentDescription = room.name,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(photoMatrix),
            alpha = if (room.isOn) (0.58f + (room.brightness / 100f) * 0.34f).coerceIn(0.58f, 0.92f) else 0.30f,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Calibrated readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = if (room.isOn) {
                            arrayOf(
                                0.0f to Color(0xCC080B14),
                                0.55f to Color(0x88080B14),
                                1.0f to Color(0xBA080B14),
                            )
                        } else {
                            arrayOf(
                                0.0f to Color(0xDE0B0E17),
                                0.60f to Color(0xC80B0E17),
                                1.0f to Color(0xDE0B0E17),
                            )
                        },
                    ),
                ),
        )

        // 3. Live horizontal dimmer progress wash
        if (fillFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.16f),
                                accent.copy(alpha = 0.34f),
                            ),
                        ),
                    ),
            ) {
                if (room.isOn && room.brightness in 6..81) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(vertical = 12.dp)
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.62f)),
                    )
                }
            }
        }

        // 4. Outer glass rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.2.dp, borderColor, shape),
        )

        // 5. Foreground content: Room icon badge, title/status, and 1-tap Power button
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(42.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (room.isOn) accent.copy(alpha = 0.22f) else Color(0xB80F1420))
                        .border(
                            width = 1.dp,
                            color = if (room.isOn) accent.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    WickIcon(
                        glyph = glyph,
                        tint = if (room.isOn) accent else Color(0xFF94A3B8),
                        size = 20.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (room.isOn) accent else Color(0xFF475569))
                        .border(1.5.dp, Color(0xFF0B0E17), CircleShape),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = room.name,
                        color = if (room.isOn) Color.White else Color(0xFFCBD5E1),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (room.devices.size > 1) {
                        Text(
                            text = "${room.devices.size}",
                            color = Color(0xFFE2E8F0),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x8C0B0E17))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                val subtitle = when {
                    !room.isOn -> "Off"
                    room.rgb != null -> "${room.brightness}% Color"
                    else -> "${room.brightness}%, ${room.kelvin} K"
                }
                Text(
                    text = subtitle,
                    color = if (room.isOn) Color(0xFFE2E8F0) else Color(0xFF64748B),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }

            GlassCircleButton(
                glyph = WickGlyph.POWER,
                contentDescription = "Toggle ${room.name}",
                size = 42.dp,
                containerColor = if (room.isOn) c.powerOnBg else Color(0xCC141A26),
                iconTint = if (room.isOn) c.powerOnInk else Color(0xFF94A3B8),
                onClick = onTogglePower,
            )
        }
    }
}

/**
 * Modern smoked-glass individual device card matching the Home room dimmer language:
 * distinct hardware glyph badge with live status dot, inline horizontal slide-to-dim
 * brightness wash for lights, crisp tabular metadata, and matching circular Power toggle.
 */
@Composable
fun DeviceDimmerCard(
    device: LightDevice,
    showRoomInSubtitle: Boolean,
    onTogglePower: () -> Unit,
    onScrubBrightness: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val feel = rememberFeel()
    val glyph = when (device.form) {
        LampForm.CEILING_DOWNLIGHT -> WickGlyph.DOWNLIGHT
        LampForm.BEDSIDE_LAMP -> WickGlyph.LAMP
        LampForm.LIGHT_STRIP -> WickGlyph.SPARK
        LampForm.SMART_PLUG -> WickGlyph.POWER
    }
    val (orbWarm, _) = kelvinOrbColors(device.kelvin)
    val accent = when {
        !device.isLight -> c.mint
        device.rgb != null -> Color(device.rgb.first, device.rgb.second, device.rgb.third)
        else -> orbWarm
    }

    val shape = RoundedCornerShape(20.dp)
    var widthPx by remember { mutableIntStateOf(1) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    var isDragging by remember { mutableStateOf(false) }

    val latestToggle by rememberUpdatedState(onTogglePower)
    val latestScrub by rememberUpdatedState(onScrubBrightness)
    val latestFeel by rememberUpdatedState(feel)

    val fillTarget = when {
        !device.isOn -> 0f
        !device.isLight -> 1f
        else -> (device.brightness / 100f).coerceIn(0.06f, 1f)
    }
    val fillFraction by animateFloatAsState(
        targetValue = fillTarget,
        animationSpec = tween(durationMillis = if (isDragging) 30 else 220),
        label = "deviceFill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (device.isOn) accent.copy(alpha = 0.42f) else c.cardBorder,
        label = "deviceBorder",
    )

    val cardModifier = modifier
        .fillMaxWidth()
        .height(70.dp)
        .clip(shape)
        .background(c.card)
        .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
        .pointerInput(device.id) {
            detectTapGestures(onTap = {
                latestFeel(Feel.TICK)
                latestToggle()
            })
        }
        .let { base ->
            if (device.isLight) {
                base.pointerInput(device.id) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            lastHapticBucket = -1
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val usableWidth = (widthPx - 132f).coerceAtLeast(120f)
                            val pct = ((change.position.x / usableWidth) * 100f).roundToInt().coerceIn(1, 100)
                            val bucket = pct / 10
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                latestFeel(Feel.TICK)
                            }
                            latestScrub(pct)
                        },
                    )
                }
            } else {
                base
            }
        }

    Box(modifier = cardModifier) {
        // Subtle top glass sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (c.isDark) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // Live horizontal brightness wash
        if (fillFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = if (c.isDark) 0.10f else 0.12f),
                                accent.copy(alpha = if (c.isDark) 0.24f else 0.22f),
                            ),
                        ),
                    ),
            ) {
                if (device.isOn && device.isLight && device.brightness in 6..81) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(vertical = 12.dp)
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (c.isDark) Color.White.copy(alpha = 0.50f) else accent.copy(alpha = 0.65f)),
                    )
                }
            }
        }

        // Crisp glass rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, borderColor, shape),
        )

        // Foreground row: frosted icon badge, title/meta, circular Power button
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(40.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (device.isOn) accent.copy(alpha = 0.18f) else c.chip)
                        .border(
                            width = 1.dp,
                            color = if (device.isOn) accent.copy(alpha = 0.45f) else c.chipBorder,
                            shape = RoundedCornerShape(13.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    WickIcon(
                        glyph = glyph,
                        tint = if (device.isOn) accent else c.inkMuted,
                        size = 19.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (device.isOn) accent else Color(0xFF475569))
                        .border(1.5.dp, c.ground, CircleShape),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = device.name,
                    color = if (device.isOn) c.ink else c.inkSoft,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val prefix = if (showRoomInSubtitle) "${device.brand} ${device.room}" else device.brand
                val status = when {
                    !device.isOn -> "$prefix, Off"
                    !device.isLight -> "$prefix, On"
                    device.rgb != null -> "$prefix, ${device.brightness}% Color"
                    else -> "$prefix, ${device.brightness}% at ${device.kelvin} K"
                }
                Text(
                    text = status,
                    color = if (device.isOn) c.inkSoft else c.inkMuted,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            GlassCircleButton(
                glyph = WickGlyph.POWER,
                contentDescription = "Toggle ${device.name}",
                size = 40.dp,
                containerColor = if (device.isOn) c.powerOnBg else c.powerOffBg,
                iconTint = if (device.isOn) c.powerOnInk else c.powerOffInk,
                onClick = onTogglePower,
            )
        }
    }
}
