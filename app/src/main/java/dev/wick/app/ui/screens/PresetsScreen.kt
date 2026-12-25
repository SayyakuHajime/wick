package dev.wick.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.R
import dev.wick.app.domain.CustomMood
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.SceneCategory
import dev.wick.app.domain.ScenePreset
import dev.wick.app.ui.components.CustomMoodPhotoCard
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.SaveCustomMoodSheet
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.LocalMotionPreset
import dev.wick.app.ui.theme.WickMotion
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlin.math.roundToInt

@Composable
fun PresetsScreen(
    state: RoomState,
    onTogglePower: () -> Unit,
    onSelectScene: (ScenePreset) -> Unit,
    onSpeedChange: (Int) -> Unit,
    onSaveCustomMood: (String, String?, String?) -> Unit,
    onApplyCustomMood: (CustomMood) -> Unit,
    onRemoveCustomMood: (String) -> Unit,
) {
    val c = wickColors
    val feel = rememberFeel()
    var selectedFilter by remember { mutableStateOf<SceneCategory?>(null) } // null = All
    var showSaveDialog by remember { mutableStateOf(false) }

    val activeLabel = when {
        !state.displayPower -> "${state.roomName} · Off"
        state.activeScene != null -> "${state.roomName} · ${state.activeScene.label}"
        state.displayRgb != null -> "${state.roomName} · Color · ${state.displayBrightness}%"
        else -> "${state.roomName} · ${state.displayKelvin} K · ${state.displayBrightness}%"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Presets",
                        color = c.ink,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = activeLabel,
                        color = c.inkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                GlassCircleButton(
                    glyph = WickGlyph.POWER,
                    contentDescription = "Toggle power",
                    size = 46.dp,
                    containerColor = if (state.displayPower) c.powerOnBg else c.powerOffBg,
                    iconTint = if (state.displayPower) c.powerOnInk else c.powerOffInk,
                    onClick = onTogglePower,
                )
            }
        }

        // Smooth Segmented Category Filter Track: All · Daily · Relax · Vibe
        item {
            val motion = LocalMotionPreset.current
            val filters: List<Pair<SceneCategory?, String>> = listOf(
                null to "All",
                SceneCategory.DAILY to "Daily",
                SceneCategory.RELAX to "Relax",
                SceneCategory.VIBE to "Vibe",
            )
            val selectedIdx = filters.indexOfFirst { it.first == selectedFilter }.coerceAtLeast(0)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(c.chip)
                    .border(1.dp, c.chipBorder, CircleShape)
                    .padding(3.dp),
            ) {
                val segWidth = maxWidth / filters.size
                val animatedIdx by animateFloatAsState(
                    targetValue = selectedIdx.toFloat(),
                    animationSpec = WickMotion.morph(motion),
                    label = "presetSegIdx",
                )
                Box(
                    modifier = Modifier
                        .offset(x = segWidth * animatedIdx)
                        .width(segWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(c.amber.container)
                        .border(1.dp, c.amber.accent, CircleShape),
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    filters.forEach { (cat, label) ->
                        val active = selectedFilter == cat
                        val textColor by animateColorAsState(
                            targetValue = if (active) c.amber.accent else c.inkSoft,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "presetCatInk_$label",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .springPressable {
                                    if (selectedFilter != cat) {
                                        feel(Feel.TICK)
                                        selectedFilter = cat
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = textColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Speed Card (shown when a dynamic preset like Fireplace or Party is active)
        item {
            AnimatedVisibility(visible = state.displayPower && state.activeScene?.isDynamic == true) {
                val shape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card)
                        .border(1.dp, c.amber.border, shape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Animation speed · ${state.activeScene?.label.orEmpty()}",
                            color = c.inkSoft,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${state.dynamicSpeed}%",
                            color = c.ink,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Slider(
                        value = state.dynamicSpeed.toFloat(),
                        onValueChange = {
                            val stepped = it.roundToInt().coerceIn(10, 200)
                            if (stepped % 10 == 0 && stepped != state.dynamicSpeed) {
                                feel(Feel.TICK)
                            }
                            onSpeedChange(stepped)
                        },
                        valueRange = 10f..200f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = c.amber.accent,
                            inactiveTrackColor = c.track,
                        ),
                    )
                }
            }
        }

        // Photographic Preset Cards (direction-aware slide + crossfade + critically-damped size glide)
        item {
            val filterOrder: (SceneCategory?) -> Int = { cat ->
                when (cat) {
                    null -> 0
                    SceneCategory.DAILY -> 1
                    SceneCategory.RELAX -> 2
                    SceneCategory.VIBE -> 3
                }
            }
            AnimatedContent(
                targetState = selectedFilter,
                transitionSpec = {
                    val dir = if (filterOrder(targetState) >= filterOrder(initialState)) 1 else -1
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * (it / 16) }) togetherWith
                        (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -dir * (it / 22) }) using
                        SizeTransform(clip = false) { _, _ ->
                            spring(dampingRatio = 1f, stiffness = 420f)
                        }
                },
                label = "presetGalleryFilter",
            ) { filter ->
                val categories = if (filter == null) SceneCategory.entries else listOf(filter)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    categories.forEach { cat ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (filter == null) {
                                Text(
                                    text = cat.label,
                                    color = c.inkSoft,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 2.dp),
                                )
                            }
                            ScenePreset.forCategory(cat).chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { preset ->
                                        PresetPhotoCard(
                                            preset = preset,
                                            isActive = state.displayPower && state.activeScene == preset,
                                            onClick = {
                                                feel(Feel.TICK)
                                                onSelectScene(preset)
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Saved Moods
        item {
            val shape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, c.cardBorder, shape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Saved Moods",
                        color = c.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.chip)
                            .border(1.dp, c.chipBorder, CircleShape)
                            .springPressable {
                                feel(Feel.TICK)
                                showSaveDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        WickIcon(WickGlyph.PLUS, c.ink, size = 12.dp)
                        Text(
                            text = "Save current",
                            color = c.ink,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (state.customMoods.isEmpty()) {
                    Text(
                        text = "Tune your light and tap Save current to keep a personal photo mood card here.",
                        color = c.inkMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        state.customMoods.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { mood ->
                                    val active = state.displayPower &&
                                        state.activeScene == null &&
                                        state.displayBrightness == mood.brightness &&
                                        state.displayRgb == mood.rgb &&
                                        (mood.rgb != null || state.displayKelvin == mood.kelvin)
                                    CustomMoodPhotoCard(
                                        mood = mood,
                                        isActive = active,
                                        onClick = {
                                            feel(Feel.TICK)
                                            onApplyCustomMood(mood)
                                        },
                                        onRemove = { onRemoveCustomMood(mood.id) },
                                        height = 104.dp,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveCustomMoodSheet(
            brightness = state.displayBrightness,
            kelvin = state.displayKelvin,
            rgb = state.displayRgb,
            onSave = { name, coverPresetId, coverImageFile ->
                onSaveCustomMood(name, coverPresetId, coverImageFile)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false },
        )
    }
}

@Composable
internal fun PresetPhotoCard(
    preset: ScenePreset,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val tileShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(112.dp)
            .clip(tileShape)
            .springPressable(isCard = true, onClick = onClick),
    ) {
        Image(
            painter = painterResource(id = presetPhotoRes(preset)),
            contentDescription = preset.label,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(1.12f) },
            ),
            modifier = Modifier.fillMaxSize(),
        )
        // Crystal-clear top half; feathered dark scrim strictly behind bottom text
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.48f to Color.Transparent,
                            0.74f to Color(0x52080A12),
                            1.0f to Color(0xCC080A12),
                        ),
                    ),
                ),
        )
        // Subtle top specular glass rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = if (isActive) 2.dp else 1.dp,
                    brush = if (isActive) {
                        Brush.linearGradient(listOf(c.powerOnBg, Color(0xFFFDE68A)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0x38FFFFFF), Color(0x0AFFFFFF)))
                    },
                    shape = tileShape,
                ),
        )
        if (isActive || preset.isDynamic) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(if (isActive) c.powerOnBg else Color(0x880B0E17))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (isActive) "ON" else "LIVE",
                    color = if (isActive) Color(0xFF0B0E17) else Color(0xFFFDE68A),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = preset.label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                color = Color(0xFFD6DFEE),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun presetPhotoRes(preset: ScenePreset): Int = when (preset) {
    ScenePreset.WAKE_UP -> R.drawable.bg_preset_wakeup
    ScenePreset.FOCUS -> R.drawable.bg_preset_focus
    ScenePreset.READING -> R.drawable.bg_preset_reading
    ScenePreset.BRIGHT, ScenePreset.DAY -> R.drawable.bg_preset_bright
    ScenePreset.RELAX, ScenePreset.EVENING -> R.drawable.bg_preset_relax
    ScenePreset.COZY -> R.drawable.bg_preset_cozy
    ScenePreset.WIND_DOWN, ScenePreset.SUNSET -> R.drawable.bg_preset_winddown
    ScenePreset.BEDTIME, ScenePreset.NIGHT -> R.drawable.bg_preset_bedtime
    ScenePreset.DEEP_RED -> R.drawable.bg_preset_deepred
    ScenePreset.MOVIE -> R.drawable.bg_preset_movie
    ScenePreset.GAMING -> R.drawable.bg_preset_gaming
    ScenePreset.SPA, ScenePreset.OCEAN -> R.drawable.bg_preset_spa
    ScenePreset.TOKYO -> R.drawable.bg_preset_tokyo
    ScenePreset.CANDLELIGHT -> R.drawable.bg_preset_candlelight
    ScenePreset.FIREPLACE -> R.drawable.bg_preset_fireplace
    ScenePreset.PARTY -> R.drawable.bg_preset_party
}
