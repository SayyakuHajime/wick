package dev.wick.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.wick.app.BuildConfig
import dev.wick.app.domain.MotionPreset
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.SkyTheme
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.SemanticSwitch
import dev.wick.app.ui.components.WickBottomSheet
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.WickSheetButton
import dev.wick.app.ui.components.WickTextField
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors

@Composable
fun SettingsScreen(
    state: RoomState,
    onBack: () -> Unit,
    onSetUserName: (String) -> Unit,
    onRenameActivePlace: (String) -> Unit,
    onToggleCircadian: () -> Unit,
    onSelectSkyTheme: (SkyTheme) -> Unit,
    onSelectMotion: (MotionPreset) -> Unit,
    onToggleSolidGlass: () -> Unit,
    onToggleHaptics: () -> Unit,
    onRetryConnection: () -> Unit,
    onToast: (String) -> Unit,
) {
    val c = wickColors
    val feel = rememberFeel()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showNameSheet by remember { mutableStateOf(false) }
    var showPlaceSheet by remember { mutableStateOf(false) }

    fun checkBatteryUnrestricted(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java)
        return pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

    var batteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryUnrestricted = checkBatteryUnrestricted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(
                    glyph = WickGlyph.BACK,
                    contentDescription = "Back to Home",
                    onClick = onBack,
                )
                Text(
                    text = "Settings",
                    color = c.ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(48.dp))
            }
        }

        // Section 1: Home & Lighting
        item {
            SettingsSection(label = "HOME & LIGHTING") {
                SettingsRow(
                    glyph = WickGlyph.SPARK,
                    iconTint = c.amber.accent,
                    title = "Greeting name",
                    trailingValue = state.settings.userName.ifBlank { "Time only" },
                    onClick = { showNameSheet = true },
                )
                SettingsHairline()
                SettingsRow(
                    glyph = WickGlyph.HOME,
                    iconTint = c.sky.accent,
                    title = "Active place",
                    trailingValue = state.homeName,
                    onClick = { showPlaceSheet = true },
                )
                SettingsHairline()
                SettingsToggleItem(
                    glyph = WickGlyph.SUN,
                    iconTint = c.peach.accent,
                    title = "Circadian warmth",
                    subtitle = "Match warmth to time of day when turning on",
                    checked = state.settings.circadianEnabled,
                    accent = c.amber.accent,
                    onToggle = onToggleCircadian,
                )
            }
        }

        // Section 2: Appearance
        item {
            SettingsSection(label = "APPEARANCE") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemePreviewCard(
                        title = "Dark Sky",
                        swatchTop = Color(0xFF0B0E17),
                        swatchBottom = Color(0xFF1A2236),
                        swatchOrb = Color(0xFFF5A524),
                        selected = state.settings.skyTheme == SkyTheme.DARK,
                        accent = c.amber.accent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            feel(Feel.TICK)
                            onSelectSkyTheme(SkyTheme.DARK)
                        },
                    )
                    ThemePreviewCard(
                        title = "Light Sky",
                        swatchTop = Color(0xFFEAF2FF),
                        swatchBottom = Color(0xFFFDF8EE),
                        swatchOrb = Color(0xFFF59E0B),
                        selected = state.settings.skyTheme == SkyTheme.LIGHT,
                        accent = c.amber.accent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            feel(Feel.TICK)
                            onSelectSkyTheme(SkyTheme.LIGHT)
                        },
                    )
                }
            }
        }

        // Section 3: Feel & Dock
        item {
            SettingsSection(label = "FEEL & DOCK") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Spring physics",
                        color = c.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(c.chip)
                            .border(1.dp, c.chipBorder, CircleShape)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MotionPreset.entries.forEach { preset ->
                            val active = state.settings.motionPreset == preset
                            val pillBg by animateColorAsState(
                                if (active) c.actionBg else Color.Transparent,
                                tween(180),
                                label = "motionBg_${preset.name}",
                            )
                            val pillFg by animateColorAsState(
                                if (active) c.actionInk else c.inkSoft,
                                tween(180),
                                label = "motionFg_${preset.name}",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .springPressable {
                                        feel(Feel.TICK)
                                        onSelectMotion(preset)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = preset.label,
                                    color = pillFg,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                SettingsHairline()
                SettingsToggleItem(
                    glyph = WickGlyph.WIDGETS,
                    iconTint = c.sky.accent,
                    title = "Solid Glass Dock",
                    subtitle = "Higher contrast for the floating bottom bar",
                    checked = state.settings.solidGlass,
                    accent = c.sky.accent,
                    onToggle = onToggleSolidGlass,
                )
                SettingsHairline()
                SettingsToggleItem(
                    glyph = WickGlyph.BELL,
                    iconTint = c.amber.accent,
                    title = "Haptic detents",
                    subtitle = "Subtle ticks on taps, drags, and dimming",
                    checked = state.settings.hapticsEnabled,
                    accent = c.amber.accent,
                    onToggle = onToggleHaptics,
                )
            }
        }

        // Section 4: System & Local Wi-Fi
        item {
            SettingsSection(label = "SYSTEM & WI-FI") {
                SettingsRow(
                    glyph = if (batteryUnrestricted) WickGlyph.SPARK else WickGlyph.BELL,
                    iconTint = if (batteryUnrestricted) c.jade.accent else c.amber.accent,
                    title = "Background reliability",
                    subtitle = if (batteryUnrestricted) {
                        "Unrestricted · widgets stay instant"
                    } else {
                        "Allow unrestricted battery so widgets never stall"
                    },
                    trailingValue = if (batteryUnrestricted) "Ready" else "Fix",
                    trailingHighlight = !batteryUnrestricted,
                    onClick = {
                        if (batteryUnrestricted) {
                            onToast("Wicklux already has unrestricted background access")
                        } else {
                            val pkgIntent = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}"),
                            )
                            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            runCatching { context.startActivity(pkgIntent) }
                                .onFailure {
                                    runCatching { context.startActivity(fallback) }
                                        .onFailure { onToast("Open Android Battery settings for Wicklux") }
                                }
                        }
                    },
                )
                SettingsHairline()
                SettingsRow(
                    glyph = WickGlyph.REFRESH,
                    iconTint = c.sky.accent,
                    title = "Sync lamps on Wi-Fi",
                    subtitle = "Last synced · ${state.lastSyncedLabel}",
                    onClick = onRetryConnection,
                )
            }
        }

        // Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "Wicklux ${BuildConfig.VERSION_NAME}",
                    color = c.inkSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Open-source · MIT License · Local Wi-Fi first",
                    color = c.inkMuted,
                    fontSize = 11.5.sp,
                )
            }
        }
    }

    if (showNameSheet) {
        var nameDraft by remember { mutableStateOf(state.settings.userName) }
        WickBottomSheet(
            title = "Greeting name",
            subtitle = "Leave blank to show a time-of-day greeting only",
            onDismiss = { showNameSheet = false },
        ) {
            WickTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 28) nameDraft = it },
                label = "Your name",
                placeholder = "e.g. Alex",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WickSheetButton(
                    label = "Cancel",
                    primary = false,
                    onClick = { showNameSheet = false },
                    modifier = Modifier.weight(1f),
                )
                WickSheetButton(
                    label = "Save",
                    onClick = {
                        onSetUserName(nameDraft.trim())
                        showNameSheet = false
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showPlaceSheet) {
        var placeDraft by remember { mutableStateOf(state.homeName) }
        val trimmed = placeDraft.trim()
        WickBottomSheet(
            title = "Rename place",
            subtitle = "Shown in your Home header and widgets",
            onDismiss = { showPlaceSheet = false },
        ) {
            WickTextField(
                value = placeDraft,
                onValueChange = { if (it.length <= 32) placeDraft = it },
                label = "Place name",
                placeholder = "My Place, Dorm, Studio…",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WickSheetButton(
                    label = "Cancel",
                    primary = false,
                    onClick = { showPlaceSheet = false },
                    modifier = Modifier.weight(1f),
                )
                WickSheetButton(
                    label = "Save",
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        onRenameActivePlace(trimmed)
                        showPlaceSheet = false
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = wickColors
    val shape = RoundedCornerShape(22.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            color = c.inkMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.9.sp,
            modifier = Modifier.padding(start = 6.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.card)
                .border(1.dp, c.cardBorder, shape),
            content = content,
        )
    }
}

@Composable
private fun SettingsHairline() {
    val c = wickColors
    HorizontalDivider(
        color = c.cardBorder.copy(alpha = 0.65f),
        thickness = 1.dp,
        modifier = Modifier.padding(start = 56.dp, end = 14.dp),
    )
}

@Composable
private fun SettingsRow(
    glyph: WickGlyph,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    trailingValue: String? = null,
    trailingHighlight: Boolean = false,
    onClick: () -> Unit,
) {
    val c = wickColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springPressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            WickIcon(glyph = glyph, tint = iconTint, size = 16.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = c.inkMuted,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                color = if (trailingHighlight) c.amber.accent else c.inkSoft,
                fontSize = 12.5.sp,
                fontWeight = if (trailingHighlight) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 14.dp)
    }
}

@Composable
private fun SettingsToggleItem(
    glyph: WickGlyph,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    val c = wickColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            WickIcon(glyph = glyph, tint = iconTint, size = 16.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = c.inkMuted, fontSize = 11.5.sp)
        }
        SemanticSwitch(
            checked = checked,
            activeColor = accent,
            onCheckedChange = { onToggle() },
        )
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    swatchTop: Color,
    swatchBottom: Color,
    swatchOrb: Color,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = wickColors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.amber.container else c.chip)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else c.chipBorder, shape)
            .springPressable(isCard = true, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(swatchTop, swatchBottom)))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatchOrb),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .width(28.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(swatchOrb.copy(alpha = 0.35f)),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = if (selected) c.ink else c.inkSoft,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}
