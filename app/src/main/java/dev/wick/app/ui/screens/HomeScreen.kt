package dev.wick.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.ScenePreset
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
) {
    val c = wickColors
    val feel = rememberFeel()
    val (orbWarm, _) = kelvinOrbColors(state.kelvin)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: App-wide identity + single unambiguous Settings entry
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.homeName,
                    color = c.ink,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                GlassCircleButton(
                    glyph = WickGlyph.SETTINGS,
                    contentDescription = "Open Settings",
                    onClick = onOpenSettings,
                )
            }
        }

        // Bedroom Hero Card: Power lives directly inside the card it controls
        item {
            val shape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, if (state.power) c.amber.border else c.cardBorder, shape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (state.power) orbWarm else Color(0xFF64748B)),
                        )
                        Spacer(Modifier.width(7.dp))
                        val label = if (state.power) {
                            "${state.roomName} · ${state.activeScene?.label ?: "Custom"}"
                        } else {
                            "${state.roomName} · Off"
                        }
                        Text(
                            text = label,
                            color = c.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    GlassCircleButton(
                        glyph = WickGlyph.POWER,
                        contentDescription = "Toggle Bedroom power",
                        size = 46.dp,
                        containerColor = if (state.power) c.powerOnBg else c.powerOffBg,
                        iconTint = if (state.power) c.powerOnInk else c.powerOffInk,
                        onClick = onTogglePower,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    GlowingOrb(power = state.power, kelvin = state.kelvin, size = 66.dp)
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${if (state.power) state.brightness else 0}",
                                color = c.ink,
                                fontSize = 42.sp,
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
                        Text(
                            text = if (state.power) {
                                "${state.onDeviceCount} ${if (state.onDeviceCount == 1) "lamp" else "lamps"} on · ${state.kelvin} K"
                            } else {
                                "Lights off · tap any mood to wake"
                            },
                            color = c.inkSoft,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Inline - / interactive scrubber / +
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassCircleButton(
                        glyph = WickGlyph.MINUS,
                        contentDescription = "Dimmer",
                        size = 44.dp,
                        onClick = { onNudgeBrightness(-15) },
                    )
                    Slider(
                        value = (if (state.power) state.brightness else 0).toFloat(),
                        onValueChange = { v ->
                            val rounded = v.roundToInt().coerceIn(1, 100)
                            if (rounded % 10 == 0) feel(Feel.TICK)
                            onScrubBrightness(rounded)
                        },
                        valueRange = 1f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = if (state.power) orbWarm else c.track,
                            inactiveTrackColor = c.track,
                        ),
                    )
                    GlassCircleButton(
                        glyph = WickGlyph.PLUS,
                        contentDescription = "Brighter",
                        size = 44.dp,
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
                        isActive = state.power && state.activeScene == ScenePreset.EVENING,
                        onClick = { onSelectScene(ScenePreset.EVENING) },
                        modifier = Modifier.weight(1f),
                    )
                    MoodCard(
                        preset = ScenePreset.COZY,
                        tone = c.peach,
                        glyph = WickGlyph.LAMP,
                        isActive = state.power && state.activeScene == ScenePreset.COZY,
                        onClick = { onSelectScene(ScenePreset.COZY) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoodCard(
                        preset = ScenePreset.NIGHT,
                        tone = c.plum,
                        glyph = WickGlyph.MOON,
                        isActive = state.power && state.activeScene == ScenePreset.NIGHT,
                        onClick = { onSelectScene(ScenePreset.NIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    MoodCard(
                        preset = ScenePreset.DAY,
                        tone = c.jade,
                        glyph = WickGlyph.SUN,
                        isActive = state.power && state.activeScene == ScenePreset.DAY,
                        onClick = { onSelectScene(ScenePreset.DAY) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Bottom 2-column quick cards: Bedroom detail + Next Routine
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniShortcutTile(
                    tone = c.sky,
                    title = state.roomName,
                    subtitle = if (state.power) "${state.onDeviceCount} lamps · ${state.brightness}%" else "Off · tap to tune",
                    trailing = { WickIcon(WickGlyph.CHEVRON, c.sky.accent, size = 16.dp) },
                    onClick = onOpenBedroom,
                    modifier = Modifier.weight(1f),
                )
                val next = state.nextRoutine
                MiniShortcutTile(
                    tone = c.plum,
                    title = next?.name ?: "Routines",
                    subtitle = next?.timeLabel ?: "Paused",
                    trailing = { WickIcon(WickGlyph.ROUTINES, c.plum.accent, size = 16.dp) },
                    onClick = onOpenRoutines,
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
    val c = wickColors
    ExpressiveBentoTile(
        tone = tone,
        glyph = glyph,
        title = preset.label,
        subtitle = preset.subtitle,
        isActive = isActive,
        onClick = onClick,
        modifier = modifier,
        minHeight = 96.dp,
        trailingIndicator = {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(c.powerOnBg),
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
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .height(74.dp)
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
            Text(text = title, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            trailing()
        }
        Text(text = subtitle, color = c.inkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
