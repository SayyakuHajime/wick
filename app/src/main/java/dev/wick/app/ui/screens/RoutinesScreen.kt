package dev.wick.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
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
import dev.wick.app.ui.components.WickBottomSheet
import dev.wick.app.ui.components.WickChoiceRow
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.WickSheetButton
import dev.wick.app.ui.components.WickTextField
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors

private enum class RoutineBucket(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening & Night"),
}

private fun bucketFor(routine: RoutineItem): RoutineBucket = when (routine.hour) {
    in 5..11 -> RoutineBucket.MORNING
    in 12..17 -> RoutineBucket.AFTERNOON
    else -> RoutineBucket.EVENING
}

@Composable
fun RoutinesScreen(
    state: RoomState,
    onToggleRoutine: (String) -> Unit,
    onAddRoutine: (RoutineItem) -> Unit,
    onUpdateRoutine: (RoutineItem) -> Unit,
    onRemoveRoutine: (String) -> Unit,
) {
    val c = wickColors
    val feel = rememberFeel()
    var showAddSheet by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<RoutineItem?>(null) }
    var selectedBucket by remember { mutableStateOf<RoutineBucket?>(null) } // null = All
    var collapsedBuckets by remember { mutableStateOf<Set<RoutineBucket>>(emptySet()) }

    val orderedRoutines = remember(state.routines) {
        state.routines.sortedBy { it.hour * 60 + it.minute }
    }
    val activeCount = remember(state.routines) { state.routines.count { it.enabled } }
    val upcoming = state.nextRoutine
    val subtitle = when {
        orderedRoutines.isEmpty() -> "No routines yet · tap + to schedule"
        upcoming != null -> "$activeCount active · Next: ${upcoming.name} ${upcoming.timeLabel}"
        else -> "$activeCount of ${orderedRoutines.size} active"
    }

    val visibleBuckets = if (selectedBucket == null) {
        RoutineBucket.entries
    } else {
        listOf(selectedBucket!!)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        text = "Routines",
                        color = c.ink,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = subtitle,
                        color = c.inkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                GlassCircleButton(
                    glyph = WickGlyph.PLUS,
                    contentDescription = "Add routine",
                    onClick = { showAddSheet = true },
                )
            }
        }

        // Time-of-day directory filter pills (scales cleanly to 5+ or 50+ routines)
        item {
            val filters: List<Pair<RoutineBucket?, String>> = listOf(
                null to "All (${orderedRoutines.size})",
                RoutineBucket.MORNING to "Morning",
                RoutineBucket.AFTERNOON to "Afternoon",
                RoutineBucket.EVENING to "Night",
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filters, key = { it.second }) { (bucket, label) ->
                    val active = selectedBucket == bucket
                    val bg by animateColorAsState(
                        if (active) c.amber.container else c.chip,
                        tween(180),
                        label = "routineFilterBg_$label",
                    )
                    val border by animateColorAsState(
                        if (active) c.amber.accent else c.chipBorder,
                        tween(180),
                        label = "routineFilterBorder_$label",
                    )
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .border(1.dp, border, CircleShape)
                            .springPressable {
                                feel(Feel.TICK)
                                selectedBucket = bucket
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (active) c.amber.accent else c.inkSoft,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Grouped collapsible routine sections
        val upcomingId = upcoming?.id
        visibleBuckets.forEach { bucket ->
            val group = orderedRoutines.filter { bucketFor(it) == bucket }
            if (group.isNotEmpty()) {
                val isCollapsed = selectedBucket == null && bucket in collapsedBuckets
                item(key = "header_${bucket.name}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .springPressable {
                                feel(Feel.TICK)
                                if (selectedBucket == null) {
                                    collapsedBuckets = if (isCollapsed) {
                                        collapsedBuckets - bucket
                                    } else {
                                        collapsedBuckets + bucket
                                    }
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = bucket.label.uppercase(),
                                color = c.inkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp,
                            )
                            Text(
                                text = "${group.size}",
                                color = c.inkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.chip)
                                    .padding(horizontal = 7.dp, vertical = 1.dp),
                            )
                        }
                        if (selectedBucket == null) {
                            WickIcon(
                                glyph = WickGlyph.CHEVRON,
                                tint = c.inkMuted,
                                size = 14.dp,
                                modifier = Modifier.graphicsLayer {
                                    rotationZ = if (isCollapsed) 0f else 90f
                                },
                            )
                        }
                    }
                }

                if (!isCollapsed) {
                    items(group, key = { it.id }) { routine ->
                        RoutineCard(
                            routine = routine,
                            isUpcoming = routine.id == upcomingId,
                            onEdit = { editingRoutine = routine },
                            onToggle = { onToggleRoutine(routine.id) },
                        )
                    }
                }
            }
        }

        // Empty state for filtered bucket or empty list
        val anyVisible = visibleBuckets.any { b -> orderedRoutines.any { bucketFor(it) == b } }
        if (!anyVisible) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.card)
                        .border(1.dp, c.cardBorder, RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (selectedBucket == null) "No routines yet" else "No ${selectedBucket!!.label.lowercase()} routines",
                        color = c.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tap + in the top right to schedule a lighting routine.",
                        color = c.inkMuted,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        RoutineEditorSheet(
            initial = null,
            onDismiss = { showAddSheet = false },
            onSave = { item ->
                onAddRoutine(item)
                showAddSheet = false
            },
            onRemove = null,
        )
    }

    editingRoutine?.let { routine ->
        RoutineEditorSheet(
            initial = routine,
            onDismiss = { editingRoutine = null },
            onSave = { updated ->
                onUpdateRoutine(updated)
                editingRoutine = null
            },
            onRemove = {
                onRemoveRoutine(routine.id)
                editingRoutine = null
            },
        )
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineItem,
    isUpcoming: Boolean,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
) {
    val c = wickColors
    val (tone, switchColor, glyph) = when (routine.scene) {
        ScenePreset.DAY, ScenePreset.WAKE_UP, ScenePreset.BRIGHT, ScenePreset.FOCUS ->
            Triple(c.amber, Color(0xFFF59E0B), WickGlyph.SUN)
        ScenePreset.COZY, ScenePreset.EVENING, ScenePreset.RELAX, ScenePreset.READING, ScenePreset.FIREPLACE ->
            Triple(c.peach, Color(0xFFF97316), WickGlyph.EVENING)
        else -> Triple(c.plum, Color(0xFF8B5CF6), WickGlyph.MOON)
    }
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (routine.enabled) 1f else 0.56f)
            .clip(shape)
            .background(tone.container)
            .border(if (isUpcoming) 1.5.dp else 1.dp, if (isUpcoming) tone.accent else tone.border, shape)
            .springPressable(isCard = true, onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        WickIcon(
            glyph = glyph,
            tint = tone.accent.copy(alpha = 0.14f),
            size = 54.dp,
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
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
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
                onCheckedChange = { onToggle() },
            )
        }
    }
}

@Composable
private fun RoutineEditorSheet(
    initial: RoutineItem?,
    onDismiss: () -> Unit,
    onSave: (RoutineItem) -> Unit,
    onRemove: (() -> Unit)?,
) {
    val c = wickColors
    val feel = rememberFeel()
    val isEditing = initial != null
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "Study focus") }
    var time by remember(initial?.id) { mutableStateOf(initial?.timeLabel ?: "19:30") }
    var selectedScene by remember(initial?.id) { mutableStateOf(initial?.scene ?: ScenePreset.COZY) }
    var daysOfWeek by remember(initial?.id) { mutableStateOf(initial?.daysOfWeek ?: emptySet()) }

    val quickScenes = listOf(
        ScenePreset.WAKE_UP,
        ScenePreset.FOCUS,
        ScenePreset.BRIGHT,
        ScenePreset.RELAX,
        ScenePreset.COZY,
        ScenePreset.WIND_DOWN,
        ScenePreset.BEDTIME,
        ScenePreset.DEEP_RED,
        ScenePreset.MOVIE,
        ScenePreset.GAMING,
        ScenePreset.FIREPLACE,
    )
    val repeatOptions = listOf(
        "Every day" to emptySet(),
        "Weekdays" to setOf(1, 2, 3, 4, 5),
        "Weekends" to setOf(6, 7),
    )
    val dayChips = listOf(
        1 to "M",
        2 to "T",
        3 to "W",
        4 to "T",
        5 to "F",
        6 to "S",
        7 to "S",
    )

    WickBottomSheet(
        title = if (isEditing) "Edit routine" else "New routine",
        subtitle = "Runs locally via Android exact alarms",
        onDismiss = onDismiss,
    ) {
        WickTextField(
            value = name,
            onValueChange = { if (it.length <= 28) name = it },
            label = "Routine name",
            placeholder = "Study focus",
        )
        WickTextField(
            value = time,
            onValueChange = { if (it.length <= 5) time = it },
            label = "Time (24h HH:MM)",
            placeholder = "19:30",
        )

        Text("Preset", color = c.inkSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickScenes, key = { it.name }) { preset ->
                val active = selectedScene == preset
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(if (active) c.amber.container else c.chip)
                        .border(1.dp, if (active) c.amber.accent else c.chipBorder, CircleShape)
                        .springPressable {
                            feel(Feel.TICK)
                            selectedScene = preset
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset.label,
                        color = if (active) c.amber.accent else c.inkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Text("Repeat", color = c.inkSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        WickChoiceRow(
            options = repeatOptions,
            selected = daysOfWeek,
            onSelect = { daysOfWeek = it },
        )

        // Fine-grained day toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            dayChips.forEach { (dayNum, letter) ->
                val selected = daysOfWeek.isEmpty() || dayNum in daysOfWeek
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (selected) c.amber.container else c.chip)
                        .border(1.dp, if (selected) c.amber.accent else c.chipBorder, CircleShape)
                        .springPressable {
                            feel(Feel.TICK)
                            val base = if (daysOfWeek.isEmpty()) setOf(1, 2, 3, 4, 5, 6, 7) else daysOfWeek
                            val next = if (dayNum in base) base - dayNum else base + dayNum
                            daysOfWeek = if (next.size == 7 || next.isEmpty()) emptySet() else next
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = letter,
                        color = if (selected) c.amber.accent else c.inkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isEditing && onRemove != null) {
                WickSheetButton(
                    label = "Remove",
                    destructive = true,
                    onClick = onRemove,
                    modifier = Modifier.weight(1f),
                )
            } else {
                WickSheetButton(
                    label = "Cancel",
                    primary = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
            }
            WickSheetButton(
                label = if (isEditing) "Save changes" else "Add routine",
                onClick = {
                    val parts = time.split(':')
                    val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: (initial?.hour ?: 19)
                    val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: (initial?.minute ?: 30)
                    val result = if (initial != null) {
                        initial.copy(
                            name = name.trim().ifBlank { "Routine" },
                            hour = h,
                            minute = m,
                            scene = selectedScene,
                            daysOfWeek = daysOfWeek,
                        )
                    } else {
                        RoutineItem(
                            name = name.trim().ifBlank { "Routine" },
                            hour = h,
                            minute = m,
                            scene = selectedScene,
                            daysOfWeek = daysOfWeek,
                        )
                    }
                    onSave(result)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
