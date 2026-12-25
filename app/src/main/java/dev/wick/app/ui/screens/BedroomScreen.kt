package dev.wick.app.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import dev.wick.app.R
import dev.wick.app.domain.SceneCategory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.CustomMood
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.ScenePreset
import dev.wick.app.protocol.ProtocolCodec
import dev.wick.app.ui.components.BrightnessArcDial
import dev.wick.app.ui.components.DeviceDimmerCard
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.SaveCustomMoodSheet
import dev.wick.app.ui.components.WickBottomSheet
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.WickSegmentedBar
import dev.wick.app.ui.components.WickSegmentedStyle
import dev.wick.app.ui.components.WickSheetButton
import dev.wick.app.ui.components.WickTextField
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.kelvinOrbColors
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlin.math.abs
import kotlin.math.roundToInt

private data class RgbSwatch(
    val name: String,
    val r: Int,
    val g: Int,
    val b: Int,
) {
    val color: Color get() = Color(r, g, b)
    val triple: Triple<Int, Int, Int> get() = Triple(r, g, b)
}

private val CuratedRgbSwatches = listOf(
    RgbSwatch("Coral", 0xFF, 0x6B, 0x4A),
    RgbSwatch("Amber", 0xF5, 0x9E, 0x0B),
    RgbSwatch("Rose", 0xF4, 0x72, 0xB6),
    RgbSwatch("Lavender", 0xA7, 0x8B, 0xFA),
    RgbSwatch("Sky", 0x38, 0xBD, 0xF8),
    RgbSwatch("Ocean", 0x25, 0x63, 0xEB),
    RgbSwatch("Mint", 0x34, 0xD3, 0x99),
    RgbSwatch("Warm Peach", 0xFD, 0xBA, 0x74),
)

private val HueRainbowStops = listOf(
    Color(0xFFFF3B30),
    Color(0xFFFFCC00),
    Color(0xFF34C759),
    Color(0xFF00C7BE),
    Color(0xFF007AFF),
    Color(0xFFAF52DE),
    Color(0xFFFF3B30),
)

@Composable
fun BedroomScreen(
    state: RoomState,
    onBack: () -> Unit,
    onTogglePower: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onKelvinChange: (Int) -> Unit,
    onToggleDevice: (String) -> Unit,
    onScrubDeviceBrightness: (String, Int) -> Unit = { _, _ -> },
    onSelectDeviceScope: (String?) -> Unit = {},
    onRgbChange: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onSelectScene: (ScenePreset) -> Unit = {},
    onSpeedChange: (Int) -> Unit = {},
    onStartSleepTimer: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onSaveCustomMood: (String, Int, Int, Triple<Int, Int, Int>?, String?, String?) -> Unit = { _, _, _, _, _, _ -> },
    onApplyCustomMood: (CustomMood) -> Unit = {},
    onToggleWarmGlow: () -> Unit = {},
    onToggleBrighterColors: () -> Unit = {},
) {
    val c = wickColors
    val feel = rememberFeel()
    val (orbWarm, _) = kelvinOrbColors(state.displayKelvin)
    val scopedDevices = state.scopedRoomDevices

    var modeTab by remember {
        mutableIntStateOf(
            if (state.displayRgb != null && state.activeScene == null) 1 else 0,
        )
    }

    val initialRgb = state.displayRgb ?: Triple(0xFF, 0x6B, 0x4A)
    var hue by remember {
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(initialRgb.first, initialRgb.second, initialRgb.third, hsv)
        mutableFloatStateOf(hsv[0])
    }
    var showSaveMoodDialog by remember { mutableStateOf(false) }
    var showHexSheet by remember { mutableStateOf(false) }
    val lightTargets = state.targetDevices.filter { it.isLight }
    val canUseColor = lightTargets.isEmpty() || lightTargets.any { it.supportsColor }
    val kelvinTargets = lightTargets.filter { it.supportsKelvin }
    val canUseKelvin = lightTargets.isEmpty() || kelvinTargets.isNotEmpty()
    val rawMinK = kelvinTargets.minOfOrNull { it.minKelvin } ?: 2000
    val rawMaxK = kelvinTargets.maxOfOrNull { it.maxKelvin } ?: 6500
    val minKelvinBound = rawMinK.coerceIn(2000, 6000)
    val maxKelvinBound = rawMaxK.coerceIn(minKelvinBound + 200, 6500)
    LaunchedEffect(canUseColor) {
        if (!canUseColor && modeTab != 0) modeTab = 0
    }
    val effectiveModeTab = if (canUseColor) modeTab else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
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
                    containerColor = if (state.displayPower) c.powerOnBg else c.powerOffBg,
                    iconTint = if (state.displayPower) c.powerOnInk else c.powerOffInk,
                    onClick = onTogglePower,
                )
            }
        }

        // Per-Device Scope Pills (only when 2+ devices in room)
        if (scopedDevices.size >= 2) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "scope_all") {
                        val selected = state.selectedDeviceId == null
                        ScopePill(
                            label = "All (${scopedDevices.size})",
                            selected = selected,
                            dotColor = null,
                            onClick = {
                                feel(Feel.TICK)
                                onSelectDeviceScope(null)
                            },
                        )
                    }
                    items(scopedDevices, key = { it.id }) { device ->
                        val selected = state.selectedDeviceId == device.id
                        ScopePill(
                            label = device.name,
                            selected = selected,
                            dotColor = if (device.isOn) c.mint else Color(0xFF64748B),
                            onClick = {
                                feel(Feel.TICK)
                                onSelectDeviceScope(device.id)
                            },
                        )
                    }
                }
            }
        }

        // Main Tuning Card: White / Color
        item {
            val shape = RoundedCornerShape(28.dp)
            val activeAccent = state.displayRgb?.let { (r, g, b) -> Color(r, g, b) } ?: orbWarm
            val cardBorder by animateColorAsState(
                targetValue = if (state.displayPower) activeAccent.copy(alpha = 0.40f) else c.cardBorder,
                label = "dialCardBorder",
            )
            val cardGlow by animateColorAsState(
                targetValue = if (state.displayPower) activeAccent.copy(alpha = if (c.isDark) 0.10f else 0.07f) else Color.Transparent,
                label = "dialCardGlow",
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
                                cardGlow,
                                Color.Transparent,
                            ),
                        ),
                    )
                    .border(1.dp, cardBorder, shape)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Direct-drag segmented pill track: White | Color (auto-hidden for white-only bulbs)
                if (canUseColor) {
                    WickSegmentedBar(
                        options = listOf("White" to 0, "Color" to 1),
                        selected = modeTab,
                        onSelect = { modeTab = it },
                        style = WickSegmentedStyle.SOLID,
                        height = 42.dp,
                        fontSize = 13.sp,
                        trackColor = if (c.isDark) Color(0xFF0C101B) else c.chip,
                    )
                }

                AnimatedContent(
                    targetState = effectiveModeTab,
                    transitionSpec = {
                        val dir = if (targetState >= initialState) 1 else -1
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { dir * (it / 16) }) togetherWith
                            (fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -dir * (it / 22) })
                    },
                    label = "tuneModeContent",
                ) { activeTab ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (activeTab) {
                    0 -> {
                        // Tab 0 — White
                        BrightnessArcDial(
                            brightness = state.displayBrightness,
                            kelvin = state.displayKelvin,
                            power = state.displayPower,
                            rgb = state.displayRgb,
                            onBrightnessChange = onBrightnessChange,
                        )

                        BrightnessSliderRow(
                            power = state.displayPower,
                            brightness = state.displayBrightness,
                            activeTrackColor = orbWarm,
                            onBrightnessChange = onBrightnessChange,
                        )

                        // Continuous Kelvin bar + quick Kelvin swatches (only for kelvin-capable lights)
                        if (canUseKelvin) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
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
                                    value = state.displayKelvin.coerceIn(minKelvinBound, maxKelvinBound).toFloat(),
                                    onValueChange = {
                                        val stepped = ((it / 100f).roundToInt() * 100).coerceIn(minKelvinBound, maxKelvinBound)
                                        if (stepped != state.displayKelvin) feel(Feel.TICK)
                                        onKelvinChange(stepped)
                                    },
                                    valueRange = minKelvinBound.toFloat()..maxKelvinBound.toFloat(),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent,
                                    ),
                                )
                            }

                            // 4 visual Kelvin swatch pills clamped to detected hardware limits
                            val rawStops = listOf(
                                2100 to Color(0xFFEA580C),
                                2700 to Color(0xFFF59E0B),
                                3500 to Color(0xFFEAB308),
                                5000 to Color(0xFF3B82F6),
                            )
                            val stops = rawStops.map { (k, col) -> k.coerceIn(minKelvinBound, maxKelvinBound) to col }
                                .distinctBy { it.first }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                stops.forEach { (k, dotColor) ->
                                    val active = state.displayPower &&
                                        state.displayRgb == null &&
                                        abs(state.displayKelvin - k) <= 150
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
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

                    else -> {
                        // Tab 1 — Color (WiZ Local RGB)
                        val activeRgb = state.displayRgb ?: Triple(0xFF, 0x6B, 0x4A)
                        val previewColor = Color(activeRgb.first, activeRgb.second, activeRgb.third)
                        val matchedSwatch = CuratedRgbSwatches.firstOrNull { it.triple == activeRgb }
                        val hexLabel = "#%02X%02X%02X".format(activeRgb.first, activeRgb.second, activeRgb.third)

                        // Live color orb preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Canvas(modifier = Modifier.size(68.dp)) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val r = size.minDimension / 2f
                                if (state.displayPower) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(previewColor.copy(alpha = 0.42f), Color.Transparent),
                                            center = center,
                                            radius = r * 1.4f,
                                        ),
                                        radius = r * 1.4f,
                                        center = center,
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.85f), previewColor),
                                            center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                                            radius = r * 1.15f,
                                        ),
                                        radius = r,
                                        center = center,
                                    )
                                } else {
                                    drawCircle(
                                        color = previewColor.copy(alpha = 0.28f),
                                        radius = r,
                                        center = center,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = matchedSwatch?.name ?: "Custom Color",
                                    color = c.ink,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$hexLabel, ${if (state.displayPower) state.displayBrightness else 0}%",
                                    color = c.inkSoft,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(CircleShape)
                                    .background(c.chip)
                                    .border(1.dp, c.chipBorder, CircleShape)
                                    .springPressable {
                                        feel(Feel.TICK)
                                        showHexSheet = true
                                    }
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "#HEX",
                                    color = c.ink,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }

                        BrightnessSliderRow(
                            power = state.displayPower,
                            brightness = state.displayBrightness,
                            activeTrackColor = previewColor,
                            onBrightnessChange = onBrightnessChange,
                        )

                        // 8 curated ambient RGB swatches in 2 rows of 4
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CuratedRgbSwatches.chunked(4).forEach { rowSwatches ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowSwatches.forEach { swatch ->
                                        val isSelected = state.displayPower && state.displayRgb == swatch.triple
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (isSelected) c.actionBg else c.chip)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) Color.Transparent else c.chipBorder,
                                                    shape = RoundedCornerShape(16.dp),
                                                )
                                                .springPressable {
                                                    feel(Feel.TICK)
                                                    val hsv = FloatArray(3)
                                                    AndroidColor.RGBToHSV(swatch.r, swatch.g, swatch.b, hsv)
                                                    hue = hsv[0]
                                                    onRgbChange(swatch.r, swatch.g, swatch.b)
                                                }
                                                .padding(horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch.color)
                                                    .border(1.dp, Color(0x400F172A), CircleShape),
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = swatch.name,
                                                color = if (isSelected) c.actionInk else c.inkSoft,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Smooth Hue rainbow slider (0f..360f), inset cleanly from screen edge
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(HueRainbowStops)),
                            )
                            Slider(
                                value = hue,
                                onValueChange = { nextHue ->
                                    val clamped = nextHue.coerceIn(0f, 360f)
                                    if ((clamped / 15f).roundToInt() != (hue / 15f).roundToInt()) {
                                        feel(Feel.TICK)
                                    }
                                    hue = clamped
                                    val argb = AndroidColor.HSVToColor(floatArrayOf(clamped, 0.85f, 1f))
                                    onRgbChange(
                                        AndroidColor.red(argb),
                                        AndroidColor.green(argb),
                                        AndroidColor.blue(argb),
                                    )
                                },
                                valueRange = 0f..360f,
                                modifier = Modifier.fillMaxWidth(),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.Transparent,
                                    inactiveTrackColor = Color.Transparent,
                                ),
                            )
                        }
                    }
                }
                    }
                }

                // Subtle Save as mood action + saved custom mood pills
                HorizontalDivider(color = c.cardBorder)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "save_as_mood") {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(CircleShape)
                                .background(c.chip)
                                .border(1.dp, c.chipBorder, CircleShape)
                                .springPressable {
                                    feel(Feel.TICK)
                                    showSaveMoodDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            WickIcon(glyph = WickGlyph.PLUS, tint = c.inkSoft, size = 12.dp)
                            Text(
                                text = "Save as mood",
                                color = c.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    if (effectiveModeTab == 0 && canUseKelvin) {
                        item(key = "warm_glow_pill") {
                            val active = state.settings.warmGlowEnabled
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(CircleShape)
                                    .background(if (active) c.amber.container else c.chip)
                                    .border(1.dp, if (active) c.amber.accent else c.chipBorder, CircleShape)
                                    .springPressable {
                                        feel(Feel.TICK)
                                        onToggleWarmGlow()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = if (active) "Warm Glow on" else "Warm Glow",
                                    color = if (active) c.amber.accent else c.inkSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else if (effectiveModeTab == 1 && canUseColor) {
                        item(key = "brighter_colors_pill") {
                            val active = state.settings.brighterColors
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(CircleShape)
                                    .background(if (active) c.amber.container else c.chip)
                                    .border(1.dp, if (active) c.amber.accent else c.chipBorder, CircleShape)
                                    .springPressable {
                                        feel(Feel.TICK)
                                        onToggleBrighterColors()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = if (active) "Brighter on" else "Brighter",
                                    color = if (active) c.amber.accent else c.inkSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (state.customMoods.isNotEmpty()) {
                        items(state.customMoods, key = { "tuning_mood_${it.id}" }) { mood ->
                            val dotColor = mood.rgb?.let { (r, g, b) -> Color(r, g, b) }
                                ?: kelvinOrbColors(mood.kelvin).first
                            val isActive = state.displayPower &&
                                state.activeScene == null &&
                                state.displayBrightness == mood.brightness &&
                                state.displayRgb == mood.rgb &&
                                (mood.rgb != null || state.displayKelvin == mood.kelvin)
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) c.actionBg else c.chip)
                                    .border(
                                        width = 1.dp,
                                        color = if (isActive) Color.Transparent else c.chipBorder,
                                        shape = CircleShape,
                                    )
                                    .springPressable {
                                        feel(Feel.TICK)
                                        onApplyCustomMood(mood)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Text(
                                    text = mood.name,
                                    color = if (isActive) c.actionInk else c.inkSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Sleep Fade Timer Card (unified smoked-glass + frosted icon badge)
        item {
            val shape = RoundedCornerShape(22.dp)
            val endMs = state.sleepTimerEndEpochMs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, if (endMs != null) c.plum.border else c.cardBorder, shape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.plum.accent.copy(alpha = 0.16f))
                        .border(1.dp, c.plum.accent.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    WickIcon(WickGlyph.MOON, c.plum.accent, size = 18.dp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "Sleep fade",
                        color = c.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                    if (endMs != null) {
                        val remainingMs = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
                        val remainingMin = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
                        Text(
                            text = "${remainingMin}m left",
                            color = c.inkSoft,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (endMs != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.tomatoTone.container)
                            .border(1.dp, c.tomatoTone.border, CircleShape)
                            .springPressable {
                                feel(Feel.TICK)
                                onCancelSleepTimer()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Cancel",
                            color = c.tomatoTone.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 60).forEach { mins ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.chip)
                                    .border(1.dp, c.chipBorder, CircleShape)
                                    .springPressable {
                                        feel(Feel.TICK)
                                        onStartSleepTimer(mins)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${mins}m",
                                    color = c.ink,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Adaptive Lamp Cards: full-width hero for 1 lamp (or trailing odd lamp), 2-col bento for pairs
        item {
            if (scopedDevices.isEmpty()) {
                val shape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card)
                        .border(1.dp, c.cardBorder, shape)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WickIcon(WickGlyph.LAMP, c.inkMuted, size = 24.dp)
                    Text("No lights connected yet", color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Scan your Wi-Fi in the Devices tab to add your lamp.",
                        color = c.inkSoft,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    scopedDevices.forEach { device ->
                        DeviceDimmerCard(
                            device = device,
                            showRoomInSubtitle = false,
                            onTogglePower = { onToggleDevice(device.id) },
                            onScrubBrightness = { pct -> onScrubDeviceBrightness(device.id, pct) },
                        )
                    }
                }
            }
        }
    }

    if (showSaveMoodDialog) {
        SaveCustomMoodSheet(
            brightness = state.displayBrightness,
            kelvin = state.displayKelvin,
            rgb = state.displayRgb,
            onSave = { name, moodBrightness, moodKelvin, moodRgb, coverPresetId, coverImageFile ->
                onSaveCustomMood(name, moodBrightness, moodKelvin, moodRgb, coverPresetId, coverImageFile)
                showSaveMoodDialog = false
            },
            onDismiss = { showSaveMoodDialog = false },
        )
    }

    if (showHexSheet) {
        val currentRgb = state.displayRgb ?: Triple(0xFF, 0x6B, 0x4A)
        var hexDraft by remember { mutableStateOf("#%02X%02X%02X".format(currentRgb.first, currentRgb.second, currentRgb.third)) }
        val parsedRgb = ProtocolCodec.parseHexRgb(hexDraft)
        WickBottomSheet(
            title = "Enter hex color",
            subtitle = "Use any 6-digit RGB hex code (for example #FF6B4A)",
            onDismiss = { showHexSheet = false },
            footer = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WickSheetButton(
                        label = "Cancel",
                        primary = false,
                        onClick = { showHexSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                    WickSheetButton(
                        label = "Apply color",
                        enabled = parsedRgb != null,
                        onClick = {
                            if (parsedRgb != null) {
                                val hsv = FloatArray(3)
                                AndroidColor.RGBToHSV(parsedRgb.first, parsedRgb.second, parsedRgb.third, hsv)
                                hue = hsv[0]
                                onRgbChange(parsedRgb.first, parsedRgb.second, parsedRgb.third)
                                showHexSheet = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            parsedRgb?.let { Color(it.first, it.second, it.third) } ?: c.chip,
                        )
                        .border(1.5.dp, c.chipBorder, CircleShape),
                )
                WickTextField(
                    value = hexDraft,
                    onValueChange = { if (it.length <= 7) hexDraft = it.uppercase() },
                    label = "Hex code",
                    placeholder = "#FF6B4A",
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) c.actionBg else c.chip)
            .border(1.dp, if (selected) Color.Transparent else c.chipBorder, CircleShape)
            .springPressable(onClick = onClick)
            .padding(horizontal = 14.dp),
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
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun BrightnessSliderRow(
    power: Boolean,
    brightness: Int,
    activeTrackColor: Color,
    onBrightnessChange: (Int) -> Unit,
) {
    val c = wickColors
    val feel = rememberFeel()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WickIcon(WickGlyph.MINUS, c.inkMuted, size = 16.dp)
        Slider(
            value = (if (power) brightness else 0).toFloat(),
            onValueChange = {
                val v = it.roundToInt().coerceIn(1, 100)
                if (v % 10 == 0) feel(Feel.TICK)
                onBrightnessChange(v)
            },
            valueRange = 1f..100f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = activeTrackColor,
                inactiveTrackColor = c.track,
            ),
        )
        WickIcon(WickGlyph.SUN, c.amber.accent, size = 18.dp)
    }
}

