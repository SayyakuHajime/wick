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
import androidx.compose.ui.text.font.FontWeight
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
) {
    val c = wickColors
    var showAddDialog by remember { mutableStateOf(false) }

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

        // Interactive Sun-to-Moon Day-Arc Timeline
        item {
            val nextId = state.nextRoutine?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card)
                    .border(1.dp, c.cardBorder, RoundedCornerShape(20.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.routines.take(3).forEach { r ->
                    val isNext = r.id == nextId
                    val (glyph, tint) = routineVisuals(r.scene)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (r.enabled) 1f else 0.42f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isNext) c.plum.container else Color.Transparent)
                            .border(
                                1.dp,
                                if (isNext) c.plum.border else Color.Transparent,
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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Expressive Color-Coded Routine Cards with Matching Semantic Switches
        items(state.routines, key = { it.id }) { routine ->
            val (tone, switchColor, glyph) = when (routine.scene) {
                ScenePreset.DAY -> Triple(c.amber, Color(0xFFF59E0B), WickGlyph.SUN)
                ScenePreset.COZY, ScenePreset.EVENING -> Triple(c.peach, Color(0xFFF97316), WickGlyph.EVENING)
                else -> Triple(c.plum, Color(0xFF8B5CF6), WickGlyph.MOON)
            }
            val shape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (routine.enabled) 1f else 0.56f)
                    .clip(shape)
                    .background(tone.container)
                    .border(1.dp, tone.border, shape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                WickIcon(
                    glyph = glyph,
                    tint = tone.accent.copy(alpha = 0.22f),
                    size = 70.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-52).dp, y = 16.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = routine.timeLabel,
                            color = c.ink,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "${routine.name} · ${routine.shortSceneLabel}",
                            color = c.inkSoft,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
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
}

@Composable
private fun routineVisuals(scene: ScenePreset): Pair<WickGlyph, Color> {
    val c = wickColors
    return when (scene) {
        ScenePreset.DAY -> WickGlyph.SUN to c.amber.accent
        ScenePreset.COZY, ScenePreset.EVENING -> WickGlyph.EVENING to c.peach.accent
        else -> WickGlyph.MOON to c.plum.accent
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New routine") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:MM)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ScenePreset.DAY, ScenePreset.EVENING, ScenePreset.COZY, ScenePreset.NIGHT).forEach { sc ->
                        TextButton(onClick = { selectedScene = sc }) {
                            Text(if (selectedScene == sc) "• ${sc.label}" else sc.label)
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
                onSave(RoutineItem(name = name.ifBlank { "Routine" }, hour = h, minute = m, scene = selectedScene))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
