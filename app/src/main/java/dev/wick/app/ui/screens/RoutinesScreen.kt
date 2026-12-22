package dev.wick.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.RoutineItem
import dev.wick.app.domain.ScenePreset
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.SemanticSwitch
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.wickColors

@Composable
fun RoutinesScreen(
    state: RoomState,
    onToggleRoutine: (String) -> Unit,
    onAddRoutine: (RoutineItem) -> Unit,
    onRemoveRoutine: (String) -> Unit,
) {
    val c = wickColors
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedRoutine by remember { mutableStateOf<RoutineItem?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Routines", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                GlassCircleButton(
                    glyph = WickGlyph.PLUS,
                    contentDescription = "Add routine",
                    onClick = { showAddDialog = true },
                )
            }
        }

        // Interactive Sun-to-Moon Day-Arc Timeline (chronological, supports all routines)
        item {
            val sorted = state.routines.sortedBy { it.hour * 60 + it.minute }
            val nextId = state.nextRoutine?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.card)
                    .border(1.dp, c.cardBorder, RoundedCornerShape(22.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                sorted.forEach { r ->
                    val isNext = r.id == nextId
                    val (glyph, tint, nodeTone) = routineVisuals(r.scene)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (r.enabled) 1f else 0.42f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isNext) nodeTone.container else Color.Transparent)
                            .border(
                                1.dp,
                                if (isNext) nodeTone.border else Color.Transparent,
                                RoundedCornerShape(14.dp),
                            )
                            .springPressable { onToggleRoutine(r.id) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        WickIcon(glyph, tint, size = 18.dp)
                        Text(
                            text = r.timeLabel,
                            color = if (isNext) c.ink else c.inkSoft,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Expressive Color-Coded Routine Cards with Matching Semantic Switches
        val orderedRoutines = state.routines.sortedBy { it.hour * 60 + it.minute }
        val upcomingId = state.nextRoutine?.id
        items(orderedRoutines, key = { it.id }) { routine ->
            val (tone, switchColor, glyph) = when (routine.scene) {
                ScenePreset.DAY -> Triple(c.amber, Color(0xFFF59E0B), WickGlyph.SUN)
                ScenePreset.COZY, ScenePreset.EVENING -> Triple(c.peach, Color(0xFFF97316), WickGlyph.EVENING)
                else -> Triple(c.plum, Color(0xFF8B5CF6), WickGlyph.MOON)
            }
            val isUpcoming = routine.id == upcomingId
            val shape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (routine.enabled) 1f else 0.56f)
                    .clip(shape)
                    .background(tone.container)
                    .border(if (isUpcoming) 1.5.dp else 1.dp, if (isUpcoming) tone.accent else tone.border, shape)
                    .springPressable(isCard = true) { selectedRoutine = routine }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                WickIcon(
                    glyph = glyph,
                    tint = tone.accent.copy(alpha = 0.14f),
                    size = 56.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 8.dp, y = 12.dp),
                )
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = routine.timeLabel,
                                color = c.ink,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 26.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            if (isUpcoming) {
                                Text(
                                    text = "NEXT",
                                    color = tone.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(tone.accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = routine.displaySubtitle,
                            color = c.inkSoft,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    SemanticSwitch(
                        checked = routine.enabled,
                        activeColor = switchColor,
                        onCheckedChange = { onToggleRoutine(routine.id) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddRoutineDialog(
            onDismiss = { showAddDialog = false },
            onSave = { item ->
                onAddRoutine(item)
                showAddDialog = false
            },
        )
    }

    selectedRoutine?.let { routine ->
        AlertDialog(
            onDismissRequest = { selectedRoutine = null },
            title = { Text(routine.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${routine.timeLabel} · ${routine.shortSceneLabel}", fontWeight = FontWeight.SemiBold)
                    Text("Repeat: ${routine.repeatLabel}", fontSize = 13.sp)
                    Text("Status: ${if (routine.enabled) "Enabled" else "Paused"}", fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveRoutine(routine.id)
                        selectedRoutine = null
                    },
                ) {
                    Text("Remove", color = Color(0xFFEF4444))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRoutine = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun routineVisuals(scene: ScenePreset): Triple<WickGlyph, Color, dev.wick.app.ui.theme.BentoTone> {
    val c = wickColors
    return when (scene) {
        ScenePreset.DAY -> Triple(WickGlyph.SUN, c.amber.accent, c.amber)
        ScenePreset.COZY, ScenePreset.EVENING -> Triple(WickGlyph.EVENING, c.peach.accent, c.peach)
        else -> Triple(WickGlyph.MOON, c.plum.accent, c.plum)
    }
}

@Composable
private fun AddRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (RoutineItem) -> Unit,
) {
    var name by remember { mutableStateOf("Study focus") }
    var time by remember { mutableStateOf("19:30") }
    var selectedScene by remember { mutableStateOf(ScenePreset.EVENING) }
    var daysOfWeek by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val repeatOptions = listOf(
        "Every day" to emptySet(),
        "Weekdays" to setOf(1, 2, 3, 4, 5),
        "Weekends" to setOf(6, 7),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New routine") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:MM)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ScenePreset.DAY, ScenePreset.EVENING, ScenePreset.COZY, ScenePreset.NIGHT).forEach { sc ->
                        TextButton(
                            onClick = { selectedScene = sc },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Text(if (selectedScene == sc) "• ${sc.label}" else sc.label, fontSize = 12.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeatOptions.forEach { (label, days) ->
                        TextButton(
                            onClick = { daysOfWeek = days },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Text(if (daysOfWeek == days) "• $label" else label, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parts = time.split(':')
                val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 19
                val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30
                onSave(
                    RoutineItem(
                        name = name.ifBlank { "Routine" },
                        hour = h,
                        minute = m,
                        scene = selectedScene,
                        daysOfWeek = daysOfWeek,
                    ),
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
