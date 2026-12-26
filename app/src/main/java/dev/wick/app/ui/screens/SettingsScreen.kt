package dev.wick.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import dev.wick.app.ui.components.WickSegmentedBar
import dev.wick.app.ui.components.WickSegmentedStyle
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
    onToggleWarmGlow: () -> Unit = {},
    onToggleBrighterColors: () -> Unit = {},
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

    fun openBatteryReliability() {
        val appDetails = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
        if (batteryUnrestricted) {
            onToast("Unrestricted battery is already enabled")
            runCatching { context.startActivity(appDetails) }
        } else {
            val pkgIntent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            )
            runCatching { context.startActivity(pkgIntent) }
                .onFailure {
                    runCatching { context.startActivity(appDetails) }
                        .onFailure { onToast("Open Android Settings -> Apps -> Wicklux -> Battery") }
                }
        }
    }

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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header with live LAN status pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassCircleButton(
                    glyph = WickGlyph.BACK,
                    contentDescription = "Back to Home",
                    onClick = onBack,
                )
                Text(
                    text = "Settings",
                    color = c.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                val statusAccent = when {
                    state.isOffline && state.isVpnActive -> c.amber.accent
                    state.isOffline -> c.tomatoTone.accent
                    else -> c.jade.accent
                }
                val statusLabel = when {
                    state.isOffline && state.isVpnActive -> "VPN"
                    state.isOffline -> "Offline"
                    else -> "Wi-Fi"
                }
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(c.card)
                        .border(1.dp, c.cardBorder, CircleShape)
                        .springPressable {
                            feel(Feel.TICK)
                            onRetryConnection()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusAccent),
                    )
                    Text(
                        text = statusLabel,
                        color = c.ink,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Contextual top prompt when Android battery optimization is still throttling background widgets
        if (!batteryUnrestricted) {
            item(key = "battery_callout") {
                val calloutShape = RoundedCornerShape(22.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(calloutShape)
                        .background(c.amber.container)
                        .border(1.dp, c.amber.border, calloutShape)
                        .springPressable(isCard = true) {
                            feel(Feel.TICK)
                            openBatteryReliability()
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(glyph = WickGlyph.BELL, tint = c.amber.accent)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Keep widgets instant",
                            color = c.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Allow unrestricted battery so home widgets stay online",
                            color = c.inkSoft,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(c.amber.accent)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Allow",
                            color = Color(0xFF0B0E17),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }

        // Section 1: Compact 2-column Personalize Bento (Greeting + Active place)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionHeader("PERSONALIZE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsBentoTile(
                        glyph = WickGlyph.SPARK,
                        iconTint = c.amber.accent,
                        label = "Greeting",
                        value = state.settings.userName.ifBlank { "Time only" },
                        onClick = { showNameSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsBentoTile(
                        glyph = WickGlyph.HOME,
                        iconTint = c.sky.accent,
                        label = "Active place",
                        value = state.homeName,
                        onClick = { showPlaceSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Section 2: Lighting Behavior
        item {
            SettingsSection(label = "LIGHTING") {
                SettingsToggleItem(
                    glyph = WickGlyph.SUN,
                    iconTint = c.peach.accent,
                    title = "Circadian warmth",
                    subtitle = "Match warmth to time of day on wake",
                    checked = state.settings.circadianEnabled,
                    accent = c.amber.accent,
                    onToggle = onToggleCircadian,
                )
                SettingsHairline()
                SettingsToggleItem(
                    glyph = WickGlyph.LAMP,
                    iconTint = c.amber.accent,
                    title = "Warm Glow",
                    subtitle = "Shift warmer automatically as you dim",
                    checked = state.settings.warmGlowEnabled,
                    accent = c.amber.accent,
                    onToggle = onToggleWarmGlow,
                )
                SettingsHairline()
                SettingsToggleItem(
                    glyph = WickGlyph.SPARK,
                    iconTint = c.plum.accent,
                    title = "Brighter colors",
                    subtitle = "Blend white LED for punchier WiZ RGB",
                    checked = state.settings.brighterColors,
                    accent = c.plum.accent,
                    onToggle = onToggleBrighterColors,
                )
            }
        }

        // Section 3: Appearance & Feel
        item {
            SettingsSection(label = "APPEARANCE & FEEL") {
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
                SettingsHairline(insetStart = false)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Spring physics",
                            color = c.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Drag or tap",
                            color = c.inkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    WickSegmentedBar(
                        options = MotionPreset.entries.map { it.label to it },
                        selected = state.settings.motionPreset,
                        onSelect = onSelectMotion,
                        style = WickSegmentedStyle.SOLID,
                        height = 40.dp,
                        fontSize = 12.5.sp,
                    )
                }
                SettingsHairline(insetStart = false)
                SettingsToggleItem(
                    glyph = WickGlyph.WIDGETS,
                    iconTint = c.sky.accent,
                    title = "Solid Glass Dock",
                    subtitle = "Higher contrast for the floating bar",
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
                        "Unrestricted, widgets stay instant"
                    } else {
                        "Set battery to Unrestricted for widgets"
                    },
                    badgeText = if (batteryUnrestricted) "Ready" else "Fix",
                    badgeAccent = if (batteryUnrestricted) c.jade.accent else c.amber.accent,
                    badgeContainer = if (batteryUnrestricted) c.jade.container else c.amber.container,
                    onClick = {
                        feel(Feel.TICK)
                        openBatteryReliability()
                    },
                )
                SettingsHairline()
                SettingsRow(
                    glyph = WickGlyph.REFRESH,
                    iconTint = c.sky.accent,
                    title = "Sync lamps on Wi-Fi",
                    subtitle = "Last synced ${state.lastSyncedLabel}",
                    badgeText = "Sync",
                    badgeAccent = c.sky.accent,
                    badgeContainer = c.sky.container,
                    onClick = {
                        feel(Feel.TICK)
                        onRetryConnection()
                    },
                )
            }
        }

        // Quiet Version Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Wicklux ${BuildConfig.VERSION_NAME}",
                    color = c.inkSoft,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Open-source MIT, local Wi-Fi first",
                    color = c.inkMuted,
                    fontSize = 11.sp,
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
            footer = {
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
            },
        ) {
            WickTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 28) nameDraft = it },
                label = "Your name",
                placeholder = "e.g. Alex",
            )
        }
    }

    if (showPlaceSheet) {
        var placeDraft by remember { mutableStateOf(state.homeName) }
        val trimmed = placeDraft.trim()
        WickBottomSheet(
            title = "Rename place",
            subtitle = "Shown in your Home header and widgets",
            onDismiss = { showPlaceSheet = false },
            footer = {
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
            },
        ) {
            WickTextField(
                value = placeDraft,
                onValueChange = { if (it.length <= 32) placeDraft = it },
                label = "Place name",
                placeholder = "My Home, Dorm, Studio",
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(label: String) {
    val c = wickColors
    Text(
        text = label,
        color = c.inkMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun SettingsSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = wickColors
    val shape = RoundedCornerShape(22.dp)
    val sheen = Brush.verticalGradient(
        colors = if (c.isDark) {
            listOf(Color.White.copy(alpha = 0.045f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.60f), Color.Transparent)
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader(label)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.card)
                .background(sheen)
                .border(1.dp, c.cardBorder, shape),
            content = content,
        )
    }
}

@Composable
private fun SettingsIconBadge(
    glyph: WickGlyph,
    tint: Color,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center,
    ) {
        WickIcon(glyph = glyph, tint = tint, size = 17.dp)
    }
}

@Composable
private fun SettingsBentoTile(
    glyph: WickGlyph,
    iconTint: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val shape = RoundedCornerShape(20.dp)
    val sheen = Brush.verticalGradient(
        colors = if (c.isDark) {
            listOf(Color.White.copy(alpha = 0.045f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.60f), Color.Transparent)
        },
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.card)
            .background(sheen)
            .border(1.dp, c.cardBorder, shape)
            .springPressable(isCard = true, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(glyph = glyph, tint = iconTint)
            WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 13.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = c.inkMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = value,
                color = c.ink,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsHairline(insetStart: Boolean = true) {
    val c = wickColors
    HorizontalDivider(
        color = if (c.isDark) Color.White.copy(alpha = 0.07f) else c.cardBorder.copy(alpha = 0.55f),
        thickness = 1.dp,
        modifier = Modifier.padding(start = if (insetStart) 62.dp else 14.dp, end = 14.dp),
    )
}

@Composable
private fun SettingsRow(
    glyph: WickGlyph,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeAccent: Color = iconTint,
    badgeContainer: Color = iconTint.copy(alpha = 0.14f),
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
        SettingsIconBadge(glyph = glyph, tint = iconTint)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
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
                    lineHeight = 15.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(badgeContainer)
                    .border(1.dp, badgeAccent.copy(alpha = 0.38f), CircleShape)
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    color = badgeAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        } else {
            WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 14.dp)
        }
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
            .semantics { role = Role.Switch }
            .springPressable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(glyph = glyph, tint = iconTint)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = c.inkMuted,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(swatchTop, swatchBottom)))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 11.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(swatchOrb),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(swatchOrb.copy(alpha = 0.55f)),
                )
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(swatchOrb.copy(alpha = 0.25f)),
                )
            }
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
