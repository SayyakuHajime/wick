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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.RoomState
import dev.wick.app.ui.components.BrightnessArcDial
import dev.wick.app.ui.components.ExpressiveBentoTile
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.kelvinOrbColors
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BedroomScreen(
    state: RoomState,
    onBack: () -> Unit,
    onTogglePower: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onKelvinChange: (Int) -> Unit,
    onToggleDevice: (String) -> Unit,
) {
    val c = wickColors
    val feel = rememberFeel()
    val (orbWarm, _) = kelvinOrbColors(state.kelvin)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(glyph = WickGlyph.BACK, contentDescription = "Back", onClick = onBack)
                Text(
                    text = state.roomName,
                    color = c.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                GlassCircleButton(
                    glyph = WickGlyph.POWER,
                    contentDescription = "Toggle power",
                    containerColor = if (state.power) c.powerOnBg else c.powerOffBg,
                    iconTint = if (state.power) c.powerOnInk else c.powerOffInk,
                    onClick = onTogglePower,
                )
            }
        }

        // Tactile Arc Dial + Brightness & Continuous Kelvin Sliders
        item {
            val shape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, c.cardBorder, shape)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BrightnessArcDial(
                    brightness = state.brightness,
                    kelvin = state.kelvin,
                    power = state.power,
                )

                // Brightness slider flanked by - / sun icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WickIcon(WickGlyph.MINUS, c.inkMuted, size = 16.dp)
                    Slider(
                        value = (if (state.power) state.brightness else 0).toFloat(),
                        onValueChange = {
                            val v = it.roundToInt().coerceIn(1, 100)
                            if (v % 10 == 0) feel(Feel.TICK)
                            onBrightnessChange(v)
                        },
                        valueRange = 1f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = orbWarm,
                            inactiveTrackColor = c.track,
                        ),
                    )
                    WickIcon(WickGlyph.SUN, c.amber.accent, size = 18.dp)
                }

                // Continuous Kelvin bar (2000K..6500K)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFEA580C),
                                        Color(0xFFFDE68A),
                                        Color(0xFFF8FAFC),
                                        Color(0xFF93C5FD),
                                    ),
                                ),
                            ),
                    )
                    Slider(
                        value = state.kelvin.toFloat(),
                        onValueChange = {
                            val stepped = ((it / 100f).roundToInt() * 100).coerceIn(2000, 6500)
                            if (stepped != state.kelvin) feel(Feel.TICK)
                            onKelvinChange(stepped)
                        },
                        valueRange = 2000f..6500f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                    )
                }

                // 4 visual Kelvin swatch pills
                val stops = listOf(
                    2100 to Color(0xFFEA580C),
                    2700 to Color(0xFFF59E0B),
                    3500 to Color(0xFFEAB308),
                    5000 to Color(0xFF3B82F6),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stops.forEach { (k, dotColor) ->
                        val active = state.power && abs(state.kelvin - k) <= 150
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(if (active) c.actionBg else c.chip)
                                .border(1.dp, if (active) Color.Transparent else c.chipBorder, CircleShape)
                                .springPressable {
                                    feel(Feel.TICK)
                                    onKelvinChange(k)
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.dp, Color(0x400F172A), CircleShape),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "$k",
                                color = if (active) c.actionInk else c.ink,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Side-by-side Lamp Bento Cards (Ceiling WiZ + Bedside Bardi)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                state.devices.take(2).forEach { device ->
                    val isCeiling = device.form == LampForm.CEILING_DOWNLIGHT
                    ExpressiveBentoTile(
                        tone = if (isCeiling) c.jade else c.peach,
                        glyph = if (isCeiling) WickGlyph.DOWNLIGHT else WickGlyph.LAMP,
                        title = device.name,
                        subtitle = if (device.isOn) "${device.brand} · ${device.brightness}%" else "${device.brand} · Off",
                        isActive = device.isOn,
                        dimWhenInactive = true,
                        minHeight = 104.dp,
                        onClick = { onToggleDevice(device.id) },
                        modifier = Modifier.weight(1f),
                        trailingIndicator = {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (device.isOn) c.mint else Color(0xFF64748B)),
                            )
                        },
                    )
                }
            }
        }
    }
}
