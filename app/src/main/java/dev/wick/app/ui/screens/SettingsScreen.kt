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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.springPressable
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showNameDialog by remember { mutableStateOf(false) }
    var showPlaceDialog by remember { mutableStateOf(false) }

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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Pushed child screen header: single back button, centered title, balanced spacer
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
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(48.dp))
            }
        }

        // Home & Lighting
        item {
            SettingsCard(title = "Home & Lighting") {
                SettingsValueRow(
                    title = "Greeting name",
                    value = state.settings.userName.ifBlank { "None (time only)" },
                    onClick = { showNameDialog = true },
                )
                SettingsValueRow(
                    title = "Active place",
                    value = state.homeName,
                    onClick = { showPlaceDialog = true },
                )
                SettingsToggleRow(
                    title = "Circadian auto-warmth",
                    subtitle = "Match warmth & brightness to time of day when turning on",
                    checked = state.settings.circadianEnabled,
                    accent = c.amber.accent,
                    onToggle = onToggleCircadian,
                )
            }
        }

        // Appearance: Dark Sky vs Light Sky
        item {
            SettingsCard(title = "Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemeOptionPill(
                        label = "Dark Sky",
                        glyph = WickGlyph.MOON,
                        selected = state.settings.skyTheme == SkyTheme.DARK,
                        accent = c.plum.accent,
                        activeContainer = c.plum.container,
                        activeBorder = c.plum.border,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectSkyTheme(SkyTheme.DARK) },
                    )
                    ThemeOptionPill(
                        label = "Light Sky",
                        glyph = WickGlyph.SUN,
                        selected = state.settings.skyTheme == SkyTheme.LIGHT,
                        accent = c.amber.accent,
                        activeContainer = c.amber.container,
                        activeBorder = c.amber.border,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectSkyTheme(SkyTheme.LIGHT) },
                    )
                }
            }
        }

        // Motion & Tactile Feel
        item {
            SettingsCard(title = "Feel & Glass") {
                Text(
                    text = "Spring physics",
                    color = c.inkSoft,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MotionPreset.entries.forEach { preset ->
                        val active = state.settings.motionPreset == preset
                        val shape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(if (active) c.actionBg else c.chip)
                                .border(1.dp, if (active) c.actionBg else c.chipBorder, shape)
                                .springPressable { onSelectMotion(preset) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = preset.label,
                                color = if (active) c.actionInk else c.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                SettingsToggleRow(
                    title = "Solid Glass Dock",
                    subtitle = "Higher contrast for the floating tab bar",
                    checked = state.settings.solidGlass,
                    accent = c.sky.accent,
                    onToggle = onToggleSolidGlass,
                )

                SettingsToggleRow(
                    title = "Haptic Detents",
                    subtitle = "Crisp tick feedback on taps, drags, and dimming",
                    checked = state.settings.hapticsEnabled,
                    accent = c.amber.accent,
                    onToggle = onToggleHaptics,
                )
            }
        }

        // Widget Reliability (Android Doze / Battery Optimization check)
        item {
            SettingsCard(title = "Widget Reliability") {
                val badgeTone = if (batteryUnrestricted) c.jade else c.amber
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(badgeTone.container)
                        .border(1.dp, badgeTone.border, RoundedCornerShape(18.dp))
                        .springPressable {
                            if (batteryUnrestricted) {
                                onToast("Widgets already have unrestricted background access")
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
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeTone.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        WickIcon(
                            glyph = if (batteryUnrestricted) WickGlyph.SPARK else WickGlyph.BELL,
                            tint = badgeTone.accent,
                            size = 20.dp,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (batteryUnrestricted) "Unrestricted background" else "Keep widgets instant",
                            color = c.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (batteryUnrestricted) {
                                "Android won't pause local Wi-Fi taps while asleep"
                            } else {
                                "Tap to exempt Wicklux from battery sleep so widgets never stall"
                            },
                            color = c.inkSoft,
                            fontSize = 12.sp,
                        )
                    }
                    WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 16.dp)
                }

                // Local Wi-Fi quick probe
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.chip)
                        .border(1.dp, c.chipBorder, RoundedCornerShape(16.dp))
                        .springPressable(onClick = onRetryConnection)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WickIcon(glyph = WickGlyph.REFRESH, tint = c.ink, size = 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sync lamps on Wi-Fi",
                                color = c.ink,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Last check · ${state.lastSyncedLabel}",
                                color = c.inkMuted,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                    WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 16.dp)
                }
            }
        }

        // Open-source metadata footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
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
                    fontSize = 12.sp,
                )
            }
        }
    }

    if (showNameDialog) {
        var nameDraft by remember { mutableStateOf(state.settings.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Greeting name") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Name (leave blank for time only)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetUserName(nameDraft.trim())
                        showNameDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showPlaceDialog) {
        var placeDraft by remember { mutableStateOf(state.homeName) }
        AlertDialog(
            onDismissRequest = { showPlaceDialog = false },
            title = { Text("Active place") },
            text = {
                OutlinedTextField(
                    value = placeDraft,
                    onValueChange = { placeDraft = it },
                    label = { Text("Place name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = placeDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameActivePlace(trimmed)
                        }
                        showPlaceDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPlaceDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val c = wickColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.chip)
            .border(1.dp, c.chipBorder, shape)
            .springPressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = c.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(text = value, color = c.inkMuted, fontSize = 12.sp)
        }
        WickIcon(glyph = WickGlyph.CHEVRON, tint = c.inkMuted, size = 16.dp)
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val c = wickColors
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.cardBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            color = c.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        content()
    }
}

@Composable
private fun ThemeOptionPill(
    label: String,
    glyph: WickGlyph,
    selected: Boolean,
    accent: Color,
    activeContainer: Color,
    activeBorder: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = wickColors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) activeContainer else c.chip)
            .border(1.dp, if (selected) activeBorder else c.chipBorder, shape)
            .springPressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        WickIcon(
            glyph = glyph,
            tint = if (selected) accent else c.inkSoft,
            size = 18.dp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = if (selected) c.ink else c.inkSoft,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SettingsToggleRow(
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
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = c.inkMuted, fontSize = 12.sp)
        }
        SemanticSwitch(
            checked = checked,
            activeColor = accent,
            onCheckedChange = { onToggle() },
        )
    }
}
