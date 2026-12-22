package dev.wick.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.ScenePreset
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.GlowingOrb
import dev.wick.app.ui.components.PrimaryActionPill
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.BentoTone
import dev.wick.app.ui.theme.wickColors
import dev.wick.app.widget.WickCommandWidgetProvider
import dev.wick.app.widget.WickCompactWidgetProvider
import dev.wick.app.widget.WickDeckWidgetProvider
import dev.wick.app.widget.WickStripWidgetProvider

@Composable
fun WidgetsScreen(
    state: RoomState,
    onSelectSize: (WidgetSize) -> Unit,
    onToggleShortcut: (WidgetShortcut) -> Unit,
    onTogglePower: () -> Unit,
    onSelectScene: (ScenePreset) -> Unit,
    onNudge: (Int) -> Unit,
    onPinMessage: (String) -> Unit,
) {
    val c = wickColors
    val context = LocalContext.current
    val plan = state.widgetPlan

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Widgets", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "${plan.shown.size} / ${plan.size.cap}",
                    color = c.inkSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.chip)
                        .border(1.dp, c.chipBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // Live Widget Preview (honest Android RemoteViews styling, zero fake shaders)
        item {
            LiveWidgetPreviewCard(
                state = state,
                onTogglePower = onTogglePower,
                onSelectScene = onSelectScene,
                onNudge = onNudge,
            )
        }

        // Crisp Bone-White/Ink Size Selector (4x1, 2x2, 4x2, 4x4)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WidgetSize.entries.forEach { size ->
                    val active = plan.size == size
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) c.actionBg else c.chip)
                            .border(1.dp, if (active) Color.Transparent else c.chipBorder, RoundedCornerShape(14.dp))
                            .springPressable { onSelectSize(size) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = size.label,
                            color = if (active) c.actionInk else c.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }

        // 3x2 Semantic Colored Shortcut Chips (NO wall of uniform blue)
        item {
            val shown = plan.shown.toSet()
            val parked = plan.parked.toSet()
            val rows = WidgetShortcut.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { shortcut ->
                            val isShown = shortcut in shown
                            val isParked = shortcut in parked
                            val tone = shortcutTone(shortcut)
                            val bg = if (isShown) tone.container else c.chip
                            val border = when {
                                isShown -> tone.border
                                isParked -> c.inkMuted
                                else -> c.chipBorder
                            }
                            val fg = if (isShown) tone.accent else c.inkSoft

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg)
                                    .border(1.5.dp, border, RoundedCornerShape(16.dp))
                                    .springPressable { onToggleShortcut(shortcut) },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                WickIcon(shortcutGlyph(shortcut), fg, size = 16.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = shortcut.compactLabel,
                                    color = fg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pin to Home Screen CTA (real Android requestPinAppWidget!)
        item {
            PrimaryActionPill(
                label = "Add to Home",
                glyph = WickGlyph.PLUS,
                onClick = {
                    val manager = AppWidgetManager.getInstance(context)
                    val providerClass = when (plan.size) {
                        WidgetSize.STRIP_4X1 -> WickStripWidgetProvider::class.java
                        WidgetSize.COMPACT_2X2 -> WickCompactWidgetProvider::class.java
                        WidgetSize.COMMAND_4X2 -> WickCommandWidgetProvider::class.java
                        WidgetSize.DECK_4X4 -> WickDeckWidgetProvider::class.java
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                        manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
                    } else {
                        onPinMessage("Add Wicklux ${plan.size.label} from your launcher widget picker")
                    }
                },
            )
        }
    }
}

@Composable
private fun LiveWidgetPreviewCard(
    state: RoomState,
    onTogglePower: () -> Unit,
    onSelectScene: (ScenePreset) -> Unit,
    onNudge: (Int) -> Unit,
) {
    val c = wickColors
    val plan = state.widgetPlan
    val shown = plan.shown
    val shape = RoundedCornerShape(26.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.cardBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlowingOrb(power = state.power, kelvin = state.kelvin, size = 36.dp)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(state.roomName, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        val badgeTxt = when (state.widgetLinkState) {
                            WidgetLinkState.SYNCED -> "✓ LAN"
                            WidgetLinkState.SENDING -> "↻ Sending"
                            WidgetLinkState.OFFLINE -> "⚠ Offline"
                        }
                        val badgeColor = when (state.widgetLinkState) {
                            WidgetLinkState.SYNCED -> c.mint
                            WidgetLinkState.SENDING -> c.amber.accent
                            WidgetLinkState.OFFLINE -> c.tomato
                        }
                        Text(badgeTxt, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (state.power) "${state.brightness}% · ${state.kelvin} K" else "Off · tap any tile",
                        color = c.inkSoft,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            GlassCircleButton(
                glyph = WickGlyph.POWER,
                contentDescription = "Widget power",
                size = 46.dp,
                containerColor = if (state.power) c.powerOnBg else c.powerOffBg,
                iconTint = if (state.power) c.powerOnInk else c.powerOffInk,
                onClick = onTogglePower,
            )
        }

        val scenes = shown.filter { it.scene != null }
        val nudges = shown.filter { it.brightnessDelta != null }
        if (scenes.isNotEmpty()) {
            val chunkSize = if (plan.size == WidgetSize.COMPACT_2X2 || scenes.size == 4) 2 else 3
            scenes.chunked(chunkSize).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { s ->
                        WidgetPreviewButton(
                            shortcut = s,
                            active = state.power && state.activeScene == s.scene,
                            onClick = { s.scene?.let(onSelectScene) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        if (nudges.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                nudges.forEach { s ->
                    WidgetPreviewButton(
                        shortcut = s,
                        active = false,
                        onClick = { s.brightnessDelta?.let(onNudge) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetPreviewButton(
    shortcut: WidgetShortcut,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val tone = shortcutTone(shortcut)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) c.actionBg else c.chip)
            .border(1.dp, if (active) Color.Transparent else c.chipBorder, RoundedCornerShape(16.dp))
            .springPressable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WickIcon(shortcutGlyph(shortcut), if (active) c.actionInk else tone.accent, size = 16.dp)
        Spacer(Modifier.width(5.dp))
        Text(
            text = shortcut.label,
            color = if (active) c.actionInk else c.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun shortcutTone(shortcut: WidgetShortcut): BentoTone {
    val c = wickColors
    return when (shortcut) {
        WidgetShortcut.DAY -> c.jade
        WidgetShortcut.NIGHT -> c.plum
        WidgetShortcut.COZY -> c.peach
        WidgetShortcut.MOVIE -> c.sky
        WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER -> c.amber
    }
}

private fun shortcutGlyph(shortcut: WidgetShortcut): WickGlyph = when (shortcut) {
    WidgetShortcut.DAY -> WickGlyph.SUN
    WidgetShortcut.NIGHT -> WickGlyph.MOON
    WidgetShortcut.COZY -> WickGlyph.LAMP
    WidgetShortcut.MOVIE -> WickGlyph.MOVIE
    WidgetShortcut.DIMMER -> WickGlyph.MINUS
    WidgetShortcut.BRIGHTER -> WickGlyph.PLUS
}
