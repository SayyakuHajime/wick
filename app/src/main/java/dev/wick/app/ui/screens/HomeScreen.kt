package dev.wick.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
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
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.GlowingOrb
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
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

        // Adaptive Multi-Room Pill Strip (only when >= 2 rooms exist in this place)
        if (state.availableRooms.size >= 2) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "room_all") {
                        SelectorPill(
                            label = "All",
                            selected = state.selectedRoom == null,
                            onClick = { onSelectRoom(null) },
                        )
                    }
                    items(state.availableRooms, key = { "room_$it" }) { room ->
                        SelectorPill(
                            label = room,
                            selected = state.selectedRoom.equals(room, ignoreCase = true),
                            onClick = { onSelectRoom(room) },
                        )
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (c.isDark) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.65f),
                                heroGlow,
                                Color.Transparent,
                            ),
                        ),
                    )
                    .border(1.dp, heroBorder, shape)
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
                            "${state.roomName} · $modeLabel"
                        } else {
                            "${state.roomName} · Off"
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
                            text = "Sleep · ${remainingMin}m ×",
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
                            state.scopedRoomDevices.isEmpty() -> "No lights saved · scan in Devices"
                            scoped != null && !displayPower -> "${scoped.name} · Off · tap any mood to wake"
                            scoped != null -> "${scoped.name} · ${displayKelvin} K"
                            !displayPower -> "Off · tap any mood to wake"
                            state.scopedRoomDevices.size == 1 -> "${state.scopedRoomDevices.first().name} · ${displayKelvin} K"
                            else -> "${state.onDeviceCount} of ${state.scopedRoomDevices.size} lamps · ${displayKelvin} K"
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

        // 2x2 Expressive Bento Mood Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoodCard(
                        preset = ScenePreset.EVENING,
                        tone = c.amber,
                        glyph = WickGlyph.EVENING,
                        isActive = displayPower && state.activeScene == ScenePreset.EVENING,
                        onClick = { onSelectScene(ScenePreset.EVENING) },
                        modifier = Modifier.weight(1f),
                    )
                    MoodCard(
                        preset = ScenePreset.COZY,
                        tone = c.peach,
                        glyph = WickGlyph.LAMP,
                        isActive = displayPower && state.activeScene == ScenePreset.COZY,
                        onClick = { onSelectScene(ScenePreset.COZY) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoodCard(
                        preset = ScenePreset.NIGHT,
                        tone = c.plum,
                        glyph = WickGlyph.MOON,
                        isActive = displayPower && state.activeScene == ScenePreset.NIGHT,
                        onClick = { onSelectScene(ScenePreset.NIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    MoodCard(
                        preset = ScenePreset.DAY,
                        tone = c.jade,
                        glyph = WickGlyph.SUN,
                        isActive = displayPower && state.activeScene == ScenePreset.DAY,
                        onClick = { onSelectScene(ScenePreset.DAY) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Saved Custom Mood Pills (only when user has saved custom moods)
        if (state.customMoods.isNotEmpty()) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.customMoods, key = { "custom_mood_${it.id}" }) { mood ->
                        CustomMoodPill(
                            mood = mood,
                            isActive = displayPower &&
                                state.activeScene == null &&
                                displayBrightness == mood.brightness &&
                                displayRgb == mood.rgb &&
                                (mood.rgb != null || displayKelvin == mood.kelvin),
                            onClick = { onApplyCustomMood(mood) },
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
                        if (displayRgb != null) "Color · $displayBrightness%" else "${displayKelvin} K · $warmthLabel"
                    } else {
                        "Off · tap to tune"
                    },
                    trailing = { WickIcon(WickGlyph.CHEVRON, c.sky.accent, size = 16.dp) },
                    onClick = onOpenBedroom,
                    modifier = Modifier.weight(1f),
                )
                val next = state.nextRoutine
                MiniShortcutTile(
                    tone = c.plum,
                    title = next?.name ?: "Routines",
                    subtitle = next?.let { "${it.timeLabel} · ${it.scene.label}" } ?: "No schedule",
                    trailing = { WickIcon(WickGlyph.ROUTINES, c.plum.accent, size = 16.dp) },
                    onClick = onOpenRoutines,
                    modifier = Modifier.weight(1f),
                )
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
private fun CustomMoodPill(
    mood: CustomMood,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val c = wickColors
    val dotColor = mood.rgb?.let { (r, g, b) -> Color(r, g, b) } ?: kelvinOrbColors(mood.kelvin).first
    Row(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(c.chip)
            .border(
                width = 1.dp,
                color = if (isActive) dotColor.copy(alpha = 0.7f) else c.chipBorder,
                shape = CircleShape,
            )
            .springPressable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = mood.name,
            color = c.ink,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${mood.brightness}%",
            color = c.inkMuted,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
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
    var newPlaceName by remember { mutableStateOf("") }
    var renameText by remember(activePlace.id, activePlace.name) { mutableStateOf(activePlace.name) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.ink,
        unfocusedTextColor = c.ink,
        focusedBorderColor = c.amber.accent,
        unfocusedBorderColor = c.cardBorder,
        focusedLabelColor = c.inkSoft,
        unfocusedLabelColor = c.inkMuted,
        cursorColor = c.ink,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        titleContentColor = c.ink,
        textContentColor = c.inkSoft,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Places",
                color = c.ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Existing places list
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    places.forEach { place ->
                        val isActive = place.id == activePlace.id
                        val count = lightCountForPlace(place.id)
                        val countLabel = if (count == 1) "1 light" else "$count lights"
                        val rowShape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(if (isActive) c.actionBg else c.chip)
                                .then(
                                    if (isActive) Modifier else Modifier.border(1.dp, c.chipBorder, rowShape),
                                )
                                .springPressable(onClick = { onSelectPlace(place.id) })
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = place.name,
                                color = if (isActive) c.actionInk else c.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = countLabel,
                                color = if (isActive) c.actionInk.copy(alpha = 0.72f) else c.inkSoft,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                HorizontalDivider(color = c.cardBorder)

                // Rename current place
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Rename current") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    val trimmedRename = renameText.trim()
                    val canRename = trimmedRename.isNotEmpty() && trimmedRename != activePlace.name
                    TextButton(
                        enabled = canRename,
                        onClick = { onRenamePlace(activePlace.id, trimmedRename) },
                    ) {
                        Text(
                            text = "Save",
                            color = if (canRename) c.ink else c.inkMuted,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Add new place
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newPlaceName,
                        onValueChange = { newPlaceName = it },
                        label = { Text("Add place") },
                        placeholder = { Text("Home, Studio…", color = c.inkMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    val trimmedNew = newPlaceName.trim()
                    val canAdd = trimmedNew.isNotEmpty()
                    TextButton(
                        enabled = canAdd,
                        onClick = {
                            onAddPlace(trimmedNew)
                            newPlaceName = ""
                        },
                    ) {
                        Text(
                            text = "Add",
                            color = if (canAdd) c.ink else c.inkMuted,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = c.ink, fontWeight = FontWeight.Bold)
            }
        },
    )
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
