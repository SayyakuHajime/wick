package dev.wick.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.CustomMood
import dev.wick.app.domain.PlaceItem
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.ScenePreset
import dev.wick.app.ui.components.AnimatedNumberText
import dev.wick.app.ui.components.ExpressiveBentoTile
import dev.wick.app.ui.components.CustomMoodPhotoCard
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.GlowingOrb
import dev.wick.app.ui.components.HouseSummaryBar
import dev.wick.app.ui.components.RoomDimmerPhotoCard
import dev.wick.app.ui.components.WickBottomSheet
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.WickSheetButton
import dev.wick.app.ui.components.WickTextField
import dev.wick.app.ui.components.roomVisualFor
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.kelvinOrbColors
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: RoomState,
    onOpenSettings: () -> Unit,
    onOpenBedroom: () -> Unit,
    onOpenPresets: () -> Unit = {},
    onOpenRoutines: () -> Unit,
    onTogglePower: () -> Unit,
    onSelectScene: (ScenePreset) -> Unit,
    onNudgeBrightness: (Int) -> Unit,
    onScrubBrightness: (Int) -> Unit,
    onSelectPlace: (String) -> Unit = {},
    onAddPlace: (String) -> Unit = {},
    onRenamePlace: (String, String) -> Unit = { _, _ -> },
    onSelectRoom: (String?) -> Unit = {},
    onSelectDeviceScope: (String?) -> Unit = {},
    onToggleRoomPower: (String) -> Unit = {},
    onScrubRoomBrightness: (String, Int) -> Unit = { _, _ -> },
    onSetAllRoomsPower: (Boolean) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onApplyCustomMood: (CustomMood) -> Unit = {},
    onRemoveCustomMood: (String) -> Unit = {},
) {
    val c = wickColors
    val feel = rememberFeel()
    val displayPower = state.displayPower
    val displayBrightness = state.displayBrightness
    val displayKelvin = state.displayKelvin
    val displayRgb = state.displayRgb
    val (orbWarm, _) = kelvinOrbColors(displayKelvin)
    val accentColor = displayRgb?.let { (r, g, b) -> Color(r, g, b) } ?: orbWarm

    var showPlaceDialog by remember { mutableStateOf(false) }

    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.sleepTimerEndEpochMs) {
        if (state.sleepTimerEndEpochMs != null) {
            while (true) {
                nowEpochMs = System.currentTimeMillis()
                delay(15_000L)
            }
        }
    }

    val greeting = RoomState.greetingForHour(
        hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        userName = state.settings.userName,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: Calm Universal Greeting + Place Switcher + Settings entry
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = greeting,
                        color = c.inkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .springPressable(onClick = { showPlaceDialog = true })
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = state.homeName,
                            color = c.ink,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        WickIcon(
                            glyph = WickGlyph.CHEVRON,
                            tint = c.inkMuted,
                            size = 16.dp,
                            modifier = Modifier.graphicsLayer { rotationZ = 90f },
                        )
                    }
                }
                GlassCircleButton(
                    glyph = WickGlyph.SETTINGS,
                    contentDescription = "Open Settings",
                    onClick = onOpenSettings,
                )
            }
        }

        val rooms = state.roomSummaries
        val showMultiRoomOverview = state.isMultiRoom && state.selectedRoom == null

        if (showMultiRoomOverview) {
            // Multi-Room Overview: House Summary Bar + Distinct Photo Room Dimmer Stack
            item(key = "house_summary") {
                HouseSummaryBar(
                    onRoomsCount = state.onRoomCount,
                    totalRoomsCount = rooms.size,
                    totalLightsCount = state.placeDevices.size,
                    onSetAllPower = onSetAllRoomsPower,
                )
            }

            item(key = "rooms_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ROOMS",
                        color = c.inkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                    )
                    Text(
                        text = "SLIDE BAR TO DIM",
                        color = c.inkMuted.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    )
                }
            }

            items(
                items = rooms.withIndex().toList(),
                key = { (_, room) -> "room_bar_${room.name.lowercase()}" },
            ) { (idx, room) ->
                RoomDimmerPhotoCard(
                    room = room,
                    roomIndex = idx,
                    onOpenRoom = { onSelectRoom(room.name) },
                    onTogglePower = { onToggleRoomPower(room.name) },
                    onScrubBrightness = { pct -> onScrubRoomBrightness(room.name, pct) },
                )
            }

            // Quiet quick-access row for Routines & All Presets below the room stack
            item(key = "multiroom_footer_shortcuts") {
                val next = state.nextRoutine
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniShortcutTile(
                        tone = c.amber,
                        title = "All Presets",
                        subtitle = "16 moods for whole home",
                        trailing = { WickIcon(WickGlyph.SPARK, c.amber.accent, size = 16.dp) },
                        onClick = onOpenPresets,
                        modifier = Modifier.weight(1f),
                    )
                    MiniShortcutTile(
                        tone = c.plum,
                        title = next?.name ?: "Routines",
                        subtitle = next?.let { "${it.timeLabel} ${it.scene.label}" } ?: "No schedule",
                        trailing = { WickIcon(WickGlyph.ROUTINES, c.plum.accent, size = 16.dp) },
                        onClick = onOpenRoutines,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
        // Focused Room Navigation Strip (shown when drilling into 1 room of a multi-room home)
        if (state.isMultiRoom && state.selectedRoom != null) {
            item(key = "room_focus_nav") {
                val curIdx = rooms.indexOfFirst { it.name.equals(state.selectedRoom, ignoreCase = true) }
                    .coerceAtLeast(0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.chip)
                            .border(1.dp, c.chipBorder, CircleShape)
                            .springPressable {
                                feel(Feel.TICK)
                                onSelectRoom(null)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        WickIcon(WickGlyph.BACK, c.inkSoft, size = 13.dp)
                        Text(
                            text = "All rooms",
                            color = c.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    // Compact page dots showing active room position
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rooms.forEachIndexed { idx, r ->
                            val isActive = idx == curIdx
                            Box(
                                modifier = Modifier
                                    .size(width = if (isActive) 18.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActive -> c.powerOnBg
                                            r.isOn -> c.inkSoft.copy(alpha = 0.45f)
                                            else -> c.chipBorder
                                        },
                                    ),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c.chip)
                                .border(1.dp, c.chipBorder, CircleShape)
                                .springPressable {
                                    feel(Feel.TICK)
                                    val prev = rooms[(curIdx - 1 + rooms.size) % rooms.size]
                                    onSelectRoom(prev.name)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            WickIcon(WickGlyph.BACK, c.inkSoft, size = 14.dp)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c.chip)
                                .border(1.dp, c.chipBorder, CircleShape)
                                .springPressable {
                                    feel(Feel.TICK)
                                    val nextRoom = rooms[(curIdx + 1) % rooms.size]
                                    onSelectRoom(nextRoom.name)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            WickIcon(WickGlyph.CHEVRON, c.inkSoft, size = 14.dp)
                        }
                    }
                }
            }
        }

        // Hero Card: Power, Orb, Scope Selector, Sleep Timer & Brightness Scrubber
        item {
            val shape = RoundedCornerShape(28.dp)
            val targetHeroBorder = when {
                !displayPower -> c.cardBorder
                displayRgb != null -> accentColor.copy(alpha = 0.48f)
                else -> c.amber.border
            }
            val heroBorder by animateColorAsState(targetHeroBorder, label = "heroBorder")
            val heroGlow by animateColorAsState(
                targetValue = if (displayPower) accentColor.copy(alpha = if (c.isDark) 0.11f else 0.08f) else Color.Transparent,
                label = "heroGlow",
            )
            val roomCoverIdx = rooms.indexOfFirst { it.name.equals(state.roomName, ignoreCase = true) }.coerceAtLeast(0)
            val (_, roomCoverPreset) = remember(state.roomName, roomCoverIdx) {
                roomVisualFor(state.roomName, roomCoverIdx)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, heroBorder, shape),
            ) {
                // Subtle architectural room backdrop when viewing a focused room in a multi-room home
                if (state.isMultiRoom && c.isDark) {
                    Image(
                        painter = painterResource(id = presetPhotoRes(roomCoverPreset)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(
                            ColorMatrix().apply { setToSaturation(if (displayPower) 1.0f else 0.10f) },
                        ),
                        alpha = if (displayPower) 0.20f else 0.08f,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (c.isDark) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.65f),
                                heroGlow,
                                Color.Transparent,
                            ),
                        ),
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 10.dp)
                            .clip(CircleShape)
                            .background(c.chip)
                            .border(1.dp, c.chipBorder, CircleShape)
                            .springPressable(onClick = onOpenBedroom)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (displayPower) accentColor else Color(0xFF64748B)),
                        )
                        Spacer(Modifier.width(7.dp))
                        val modeLabel = state.activeScene?.label ?: if (displayRgb != null) "Color" else "Custom"
                        val label = if (displayPower) {
                            "${state.roomName}, $modeLabel"
                        } else {
                            "${state.roomName} (Off)"
                        }
                        Text(
                            text = label,
                            color = c.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(5.dp))
                        WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 12.dp)
                    }

                    GlassCircleButton(
                        glyph = WickGlyph.POWER,
                        contentDescription = "Toggle power",
                        size = 48.dp,
                        containerColor = if (displayPower) c.powerOnBg else c.powerOffBg,
                        iconTint = if (displayPower) c.powerOnInk else c.powerOffInk,
                        onClick = onTogglePower,
                    )
                }

                // Optional quiet Sleep Timer pill
                val sleepEnd = state.sleepTimerEndEpochMs
                if (sleepEnd != null) {
                    val remainingMin = ((sleepEnd - nowEpochMs + 59_999L) / 60_000L).coerceAtLeast(1L)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.plum.container)
                            .border(1.dp, c.plum.border, CircleShape)
                            .springPressable(onClick = onCancelSleepTimer)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WickIcon(glyph = WickGlyph.MOON, tint = c.plum.accent, size = 12.dp)
                        Text(
                            text = "Sleep ${remainingMin}m ×",
                            color = c.ink,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                // Compact Device Scope Row (only when >= 2 lamps in current room scope)
                if (state.scopedRoomDevices.size >= 2) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item(key = "scope_all") {
                            ScopePill(
                                label = "All (${state.scopedRoomDevices.size})",
                                selected = state.selectedDeviceId == null,
                                dotColor = null,
                                onClick = { onSelectDeviceScope(null) },
                            )
                        }
                        items(state.scopedRoomDevices, key = { "scope_${it.id}" }) { device ->
                            ScopePill(
                                label = device.name,
                                selected = state.selectedDeviceId == device.id,
                                dotColor = if (device.isOn) c.mint else Color(0xFF64748B),
                                onClick = { onSelectDeviceScope(device.id) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .springPressable(isCard = true, onClick = onOpenBedroom),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    GlowingOrb(
                        power = displayPower,
                        kelvin = displayKelvin,
                        size = 64.dp,
                        rgb = displayRgb,
                    )
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            AnimatedNumberText(
                                value = if (displayPower) displayBrightness else 0,
                                color = c.ink,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "%",
                                color = c.inkSoft,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
                            )
                        }
                        val scoped = state.scopedDevice
                        val statusLine = when {
                            state.scopedRoomDevices.isEmpty() -> "No lights saved yet"
                            scoped != null && !displayPower -> "${scoped.name} is off"
                            scoped != null -> "${scoped.name}, ${displayKelvin} K"
                            !displayPower -> "Tap any mood to wake"
                            state.scopedRoomDevices.size == 1 -> "${state.scopedRoomDevices.first().name}, ${displayKelvin} K"
                            else -> "${state.onDeviceCount} of ${state.scopedRoomDevices.size} on, ${displayKelvin} K"
                        }
                        Text(
                            text = statusLine,
                            color = c.inkSoft,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Inline - / interactive scrubber / + (48dp buttons keep slider inset from edge back-swipe)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassCircleButton(
                        glyph = WickGlyph.MINUS,
                        contentDescription = "Dimmer",
                        size = 48.dp,
                        onClick = { onNudgeBrightness(-15) },
                    )
                    Slider(
                        value = (if (displayPower) displayBrightness else 0).toFloat(),
                        onValueChange = { v ->
                            val rounded = v.roundToInt().coerceIn(1, 100)
                            if (rounded % 10 == 0) feel(Feel.TICK)
                            onScrubBrightness(rounded)
                        },
                        valueRange = if (displayPower) 1f..100f else 0f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = if (displayPower) accentColor else c.track,
                            inactiveTrackColor = c.track,
                        ),
                    )
                    GlassCircleButton(
                        glyph = WickGlyph.PLUS,
                        contentDescription = "Brighter",
                        size = 48.dp,
                        onClick = { onNudgeBrightness(15) },
                    )
                }
            }
            }
        }

        // 2x2 Photographic Quick Presets (reuses crystal-clear PresetPhotoCard)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "QUICK PRESETS",
                        color = c.inkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .springPressable(onClick = onOpenPresets)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "All 16",
                            color = c.amber.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        WickIcon(WickGlyph.CHEVRON, c.amber.accent, size = 12.dp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PresetPhotoCard(
                        preset = ScenePreset.WAKE_UP,
                        isActive = displayPower && state.activeScene == ScenePreset.WAKE_UP,
                        onClick = {
                            feel(Feel.TICK)
                            onSelectScene(ScenePreset.WAKE_UP)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PresetPhotoCard(
                        preset = ScenePreset.COZY,
                        isActive = displayPower && state.activeScene == ScenePreset.COZY,
                        onClick = {
                            feel(Feel.TICK)
                            onSelectScene(ScenePreset.COZY)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PresetPhotoCard(
                        preset = ScenePreset.BEDTIME,
                        isActive = displayPower && (state.activeScene == ScenePreset.BEDTIME || state.activeScene == ScenePreset.NIGHT),
                        onClick = {
                            feel(Feel.TICK)
                            onSelectScene(ScenePreset.BEDTIME)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PresetPhotoCard(
                        preset = ScenePreset.BRIGHT,
                        isActive = displayPower && (state.activeScene == ScenePreset.BRIGHT || state.activeScene == ScenePreset.DAY),
                        onClick = {
                            feel(Feel.TICK)
                            onSelectScene(ScenePreset.BRIGHT)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Saved Custom Photo Mood Cards (only when user has saved custom moods)
        if (state.customMoods.isNotEmpty()) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.customMoods, key = { "custom_mood_${it.id}" }) { mood ->
                        CustomMoodPhotoCard(
                            mood = mood,
                            isActive = displayPower &&
                                state.activeScene == null &&
                                displayBrightness == mood.brightness &&
                                displayRgb == mood.rgb &&
                                (mood.rgb != null || displayKelvin == mood.kelvin),
                            onClick = { onApplyCustomMood(mood) },
                            height = 96.dp,
                            modifier = Modifier.width(154.dp),
                        )
                    }
                }
            }
        }

        // Bottom 2-column quick cards: Warmth/Dial tuning + Next Routine
        item {
            val warmthLabel = when {
                displayRgb != null -> "Color"
                displayKelvin <= 2300 -> "Candle"
                displayKelvin <= 3200 -> "Warm"
                displayKelvin <= 4200 -> "Neutral"
                else -> "Daylight"
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniShortcutTile(
                    tone = c.sky,
                    title = if (state.scopedRoomDevices.size <= 1) "Color & Dial" else state.roomName,
                    subtitle = if (displayPower) {
                        if (displayRgb != null) "Color, $displayBrightness%" else "${displayKelvin} K $warmthLabel"
                    } else {
                        "Off, tap to tune"
                    },
                    trailing = { WickIcon(WickGlyph.CHEVRON, c.sky.accent, size = 16.dp) },
                    onClick = onOpenBedroom,
                    modifier = Modifier.weight(1f),
                )
                val next = state.nextRoutine
                MiniShortcutTile(
                    tone = c.plum,
                    title = next?.name ?: "Routines",
                    subtitle = next?.let { "${it.timeLabel} ${it.scene.label}" } ?: "No schedule",
                    trailing = { WickIcon(WickGlyph.ROUTINES, c.plum.accent, size = 16.dp) },
                    onClick = onOpenRoutines,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        }
    }

    if (showPlaceDialog) {
        PlaceSwitcherDialog(
            places = state.places,
            activePlace = state.activePlace,
            lightCountForPlace = { placeId -> state.devices.count { it.placeId == placeId } },
            onSelectPlace = { placeId ->
                onSelectPlace(placeId)
                showPlaceDialog = false
            },
            onAddPlace = { name ->
                onAddPlace(name)
                showPlaceDialog = false
            },
            onRenamePlace = { placeId, name ->
                onRenamePlace(placeId, name)
                showPlaceDialog = false
            },
            onDismiss = { showPlaceDialog = false },
        )
    }
}

@Composable
private fun SelectorPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = wickColors
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(if (selected) c.actionBg else c.chip)
            .then(
                if (selected) Modifier else Modifier.border(1.dp, c.chipBorder, CircleShape),
            )
            .springPressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) c.actionInk else c.inkSoft,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScopePill(
    label: String,
    selected: Boolean,
    dotColor: Color?,
    onClick: () -> Unit,
) {
    val c = wickColors
    Row(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(if (selected) c.actionBg else c.chip)
            .then(
                if (selected) Modifier else Modifier.border(1.dp, c.chipBorder, CircleShape),
            )
            .springPressable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = label,
            color = if (selected) c.actionInk else c.inkSoft,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlaceSwitcherDialog(
    places: List<PlaceItem>,
    activePlace: PlaceItem,
    lightCountForPlace: (String) -> Int,
    onSelectPlace: (String) -> Unit,
    onAddPlace: (String) -> Unit,
    onRenamePlace: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = wickColors
    var editMode by remember { mutableStateOf<String?>(null) } // null | "add" | "rename"
    var draft by remember { mutableStateOf("") }

    WickBottomSheet(
        title = "Switch place",
        subtitle = "Each place keeps its own rooms and lamps",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            places.forEach { place ->
                val isActive = place.id == activePlace.id
                val count = lightCountForPlace(place.id)
                val countLabel = if (count == 1) "1 light" else "$count lights"
                val rowShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(if (isActive) c.amber.container else c.chip)
                        .border(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) c.amber.accent else c.chipBorder,
                            shape = rowShape,
                        )
                        .springPressable(onClick = { onSelectPlace(place.id) })
                        .padding(horizontal = 14.dp, vertical = 13.dp),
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
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isActive) c.amber.accent else c.inkMuted.copy(alpha = 0.4f)),
                        )
                        Text(
                            text = place.name,
                            color = c.ink,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = countLabel,
                        color = if (isActive) c.amber.accent else c.inkSoft,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (editMode == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WickSheetButton(
                    label = "+ New place",
                    primary = false,
                    onClick = {
                        draft = ""
                        editMode = "add"
                    },
                    modifier = Modifier.weight(1f),
                )
                WickSheetButton(
                    label = "Rename",
                    primary = false,
                    onClick = {
                        draft = activePlace.name
                        editMode = "rename"
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            val isRename = editMode == "rename"
            val trimmed = draft.trim()
            val canConfirm = trimmed.isNotEmpty() && (!isRename || trimmed != activePlace.name)
            WickTextField(
                value = draft,
                onValueChange = { if (it.length <= 32) draft = it },
                label = if (isRename) "Rename ${activePlace.name}" else "New place name",
                placeholder = if (isRename) null else "Home, Studio, Dorm…",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WickSheetButton(
                    label = "Cancel",
                    primary = false,
                    onClick = { editMode = null },
                    modifier = Modifier.weight(1f),
                )
                WickSheetButton(
                    label = if (isRename) "Save" else "Add place",
                    enabled = canConfirm,
                    onClick = {
                        if (isRename) {
                            onRenamePlace(activePlace.id, trimmed)
                        } else {
                            onAddPlace(trimmed)
                        }
                        editMode = null
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MoodCard(
    preset: ScenePreset,
    tone: dev.wick.app.ui.theme.BentoTone,
    glyph: WickGlyph,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveBentoTile(
        tone = tone,
        glyph = glyph,
        title = preset.label,
        subtitle = preset.subtitle,
        isActive = isActive,
        onClick = onClick,
        modifier = modifier,
        minHeight = 108.dp,
        trailingIndicator = {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tone.accent),
                )
            }
        },
    )
}

@Composable
private fun MiniShortcutTile(
    tone: dev.wick.app.ui.theme.BentoTone,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(tone.container)
            .border(1.dp, tone.border, shape)
            .springPressable(isCard = true, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            trailing()
        }
        Text(
            text = subtitle,
            color = c.inkSoft,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
