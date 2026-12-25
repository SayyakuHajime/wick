package dev.wick.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.data.MoodCoverStore
import dev.wick.app.domain.CustomMood
import dev.wick.app.domain.ScenePreset
import dev.wick.app.ui.screens.presetPhotoRes
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Picks the most fitting built-in mood photograph for any brightness/Kelvin/RGB combination. */
fun defaultCoverPresetFor(kelvin: Int, rgb: Triple<Int, Int, Int>?): ScenePreset {
    if (rgb != null) {
        val (r, g, b) = rgb
        return when {
            r > 200 && g < 80 && b < 80 -> ScenePreset.DEEP_RED
            b > 180 && r > 120 -> ScenePreset.TOKYO
            b > 170 && g < 120 -> ScenePreset.GAMING
            g > 160 && b > 140 -> ScenePreset.SPA
            else -> ScenePreset.PARTY
        }
    }
    return when {
        kelvin <= 2200 -> ScenePreset.BEDTIME
        kelvin <= 2600 -> ScenePreset.COZY
        kelvin <= 3200 -> ScenePreset.RELAX
        kelvin <= 4300 -> ScenePreset.BRIGHT
        else -> ScenePreset.FOCUS
    }
}

@Composable
fun rememberMoodCoverBitmap(coverFileName: String?): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = coverFileName) {
        value = if (coverFileName != null && MoodCoverStore.isValidCoverFileName(coverFileName)) {
            withContext(Dispatchers.IO) {
                MoodCoverStore.decodeSavedCover(context, coverFileName)?.asImageBitmap()
            }
        } else {
            null
        }
    }
    return bitmap
}

/**
 * Photographic card for a user-saved CustomMood — renders either a sanitized gallery WebP cover
 * or a curated built-in preset photograph, matching PresetPhotoCard's exact visual hierarchy.
 */
@Composable
fun CustomMoodPhotoCard(
    mood: CustomMood,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 104.dp,
    onRemove: (() -> Unit)? = null,
) {
    val c = wickColors
    val feel = rememberFeel()
    val customBitmap = rememberMoodCoverBitmap(mood.coverImageFile)
    val fallbackPreset = remember(mood.coverPresetId, mood.kelvin, mood.rgb) {
        ScenePreset.byId(mood.coverPresetId) ?: defaultCoverPresetFor(mood.kelvin, mood.rgb)
    }
    val tileShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .height(height)
            .clip(tileShape)
            .springPressable(isCard = true, onClick = onClick),
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = mood.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = presetPhotoRes(fallbackPreset)),
                contentDescription = mood.name,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix().apply { setToSaturation(1.10f) },
                ),
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Calibrated 3-stop cinematic scrim keeping photography clear while anchoring typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x14080A12),
                            0.48f to Color(0x18080A12),
                            0.74f to Color(0x66080A12),
                            1.0f to Color(0xDB080A12),
                        ),
                    ),
                ),
        )

        // Specular rim (amber when active)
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

        // Top-right badge / remove control
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.powerOnBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "ON",
                        color = Color(0xFF0B0E17),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            if (onRemove != null) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0x990B0E17))
                        .border(0.8.dp, Color(0x38FFFFFF), CircleShape)
                        .springPressable {
                            feel(Feel.TICK)
                            onRemove()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "×",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Bottom-left title + subtitle
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = mood.name,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = mood.subtitle,
                color = if (isActive) Color(0xFFFDE68A) else Color(0xFFD0DAE9),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Shared Save Custom Mood bottom sheet supporting both:
 * 1) Zero-permission Android Photo Picker (sanitized, EXIF-stripped 480x320 WebP via MoodCoverStore)
 * 2) Built-in curated mood cover presets with smart Kelvin/RGB auto-selection.
 */
@Composable
fun SaveCustomMoodSheet(
    brightness: Int,
    kelvin: Int,
    rgb: Triple<Int, Int, Int>?,
    onSave: (name: String, coverPresetId: String?, coverImageFile: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = wickColors
    val feel = rememberFeel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var moodName by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(defaultCoverPresetFor(kelvin, rgb)) }
    var importedCoverFile by remember { mutableStateOf<String?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var savedCommitted by remember { mutableStateOf(false) }

    // Clean up any imported temp cover file if the user cancels/dismisses without saving
    DisposableEffect(Unit) {
        onDispose {
            if (!savedCommitted) {
                importedCoverFile?.let { MoodCoverStore.deleteCover(context, it) }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        importError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                MoodCoverStore.importCover(context, uri)
            }
            isImporting = false
            when (result) {
                is MoodCoverStore.ImportResult.Success -> {
                    importedCoverFile?.let { old -> MoodCoverStore.deleteCover(context, old) }
                    importedCoverFile = result.fileName
                }
                is MoodCoverStore.ImportResult.Failure -> {
                    importError = result.reason
                }
            }
        }
    }

    val trimmed = moodName.trim()
    val previewMood = remember(trimmed, brightness, kelvin, rgb, selectedPreset, importedCoverFile) {
        CustomMood(
            id = "preview",
            name = trimmed.ifEmpty { "My Custom Mood" },
            brightness = brightness,
            kelvin = kelvin,
            rgb = rgb,
            coverPresetId = if (importedCoverFile == null) selectedPreset.id else null,
            coverImageFile = importedCoverFile,
        )
    }

    WickBottomSheet(
        title = "Save custom mood",
        subtitle = "Pick a cover from your gallery or built-in moods (EXIF & metadata stripped)",
        onDismiss = onDismiss,
    ) {
        // Live card preview
        CustomMoodPhotoCard(
            mood = previewMood,
            isActive = true,
            onClick = {},
            height = 104.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        WickTextField(
            value = moodName,
            onValueChange = { if (it.length <= 24) moodName = it },
            label = "Mood name",
            placeholder = "Late Study",
        )

        // Cover picker strip: + Gallery photo + 16 curated covers
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "COVER IMAGE",
                    color = c.inkMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = when {
                        isImporting -> "Sanitizing photo…"
                        importedCoverFile != null -> "Gallery photo selected"
                        else -> selectedPreset.label
                    },
                    color = if (importedCoverFile != null) c.amber.accent else c.inkSoft,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (importError != null) {
                Text(
                    text = importError.orEmpty(),
                    color = c.tomato,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "gallery_pick") {
                    val gallerySelected = importedCoverFile != null
                    val thumbShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(54.dp)
                            .clip(thumbShape)
                            .background(if (gallerySelected) c.amber.container else c.chip)
                            .border(
                                width = if (gallerySelected) 2.dp else 1.dp,
                                color = if (gallerySelected) c.amber.accent else c.chipBorder,
                                shape = thumbShape,
                            )
                            .springPressable {
                                feel(Feel.TICK)
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            WickIcon(
                                glyph = WickGlyph.PLUS,
                                tint = if (gallerySelected) c.amber.accent else c.ink,
                                size = 16.dp,
                            )
                            Text(
                                text = "Gallery",
                                color = if (gallerySelected) c.amber.accent else c.inkSoft,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                items(ScenePreset.ExtendedModes, key = { "cover_${it.id}" }) { preset ->
                    val isSelected = importedCoverFile == null && selectedPreset == preset
                    val thumbShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(54.dp)
                            .clip(thumbShape)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) c.amber.accent else Color(0x28FFFFFF),
                                shape = thumbShape,
                            )
                            .springPressable {
                                feel(Feel.TICK)
                                importedCoverFile?.let { old -> MoodCoverStore.deleteCover(context, old) }
                                importedCoverFile = null
                                importError = null
                                selectedPreset = preset
                            },
                    ) {
                        Image(
                            painter = painterResource(id = presetPhotoRes(preset)),
                            contentDescription = preset.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xB8080A12)),
                                    ),
                                ),
                        )
                        Text(
                            text = preset.label,
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WickSheetButton(
                label = "Cancel",
                primary = false,
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            WickSheetButton(
                label = "Save mood",
                enabled = trimmed.isNotEmpty() && !isImporting,
                onClick = {
                    savedCommitted = true
                    onSave(
                        trimmed,
                        if (importedCoverFile == null) selectedPreset.id else null,
                        importedCoverFile,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
