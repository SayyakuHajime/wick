package dev.wick.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import dev.wick.app.ui.components.WickSegmentedBar
import dev.wick.app.ui.components.WickSegmentedStyle
import dev.wick.app.ui.components.WickSheetButton
import dev.wick.app.ui.components.WickTextField
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.kelvinOrbColors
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
        orderedRoutines.isEmpty() -> "No routines yet, tap + to schedule"
        upcoming != null -> "$activeCount active, next ${upcoming.name} at ${upcoming.timeLabel}"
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

        // Direct-drag time-of-day filter bar
        item {
            val filters: List<Pair<String, RoutineBucket?>> = listOf(
                "All" to null,
                "Morning" to RoutineBucket.MORNING,
                "Afternoon" to RoutineBucket.AFTERNOON,
                "Night" to RoutineBucket.EVENING,
            )
            WickSegmentedBar(
                options = filters,
                selected = selectedBucket,
                onSelect = { selectedBucket = it },
                style = WickSegmentedStyle.AMBER,
                height = 42.dp,
                fontSize = 12.sp,
            )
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
            availableRooms = state.availableRooms,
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
            availableRooms = state.availableRooms,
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
    val (accent, switchColor, glyph) = when (routine.scene) {
        ScenePreset.DAY, ScenePreset.WAKE_UP, ScenePreset.BRIGHT, ScenePreset.FOCUS ->
            Triple(kelvinOrbColors(routine.scene.kelvin).first, Color(0xFFF59E0B), WickGlyph.SUN)
        ScenePreset.COZY, ScenePreset.EVENING, ScenePreset.RELAX, ScenePreset.READING, ScenePreset.FIREPLACE ->
            Triple(Color(0xFFFDBA74), Color(0xFFF97316), WickGlyph.EVENING)
        else -> Triple(Color(0xFFC4B5FD), Color(0xFF8B5CF6), WickGlyph.MOON)
    }
    val shape = RoundedCornerShape(22.dp)
    val borderColor by animateColorAsState(
        targetValue = when {
            !routine.enabled -> c.cardBorder
            isUpcoming -> accent.copy(alpha = 0.65f)
            else -> accent.copy(alpha = 0.34f)
        },
        label = "routineCardBorder",
    )
    val photoMatrix = remember(routine.enabled) {
        ColorMatrix().apply {
            setToSaturation(if (routine.enabled) 1.08f else 0.12f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(shape)
            .background(Color(0xFF0E1320))
            .springPressable(isCard = true, onClick = onEdit),
    ) {
        // 1. Scheduled scene architectural cover photograph
        Image(
            painter = painterResource(id = presetPhotoRes(routine.scene)),
            contentDescription = routine.name,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(photoMatrix),
            alpha = if (routine.enabled) 0.54f else 0.22f,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Calibrated horizontal readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = if (routine.enabled) {
                            arrayOf(
                                0.0f to Color(0xD6080B14),
                                0.55f to Color(0xA6080B14),
                                1.0f to Color(0xC9080B14),
                            )
                        } else {
                            arrayOf(
                                0.0f to Color(0xE60B0E17),
                                0.60f to Color(0xD40B0E17),
                                1.0f to Color(0xE60B0E17),
                            )
                        },
                    ),
                ),
        )

        // 3. Crisp luminous glass rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(if (isUpcoming && routine.enabled) 1.4.dp else 1.dp, borderColor, shape),
        )

        // 4. Foreground row: Frosted time-of-day icon badge, tabular time & details, SemanticSwitch
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(42.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (routine.enabled) accent.copy(alpha = 0.20f) else Color(0xB80F1420))
                        .border(
                            width = 1.dp,
                            color = if (routine.enabled) accent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    WickIcon(
                        glyph = glyph,
                        tint = if (routine.enabled) accent else Color(0xFF94A3B8),
                        size = 20.dp,
                    )
                }
                if (routine.enabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .border(1.5.dp, Color(0xFF0B0E17), CircleShape),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = routine.timeLabel,
                        color = if (routine.enabled) Color.White else Color(0xFF94A3B8),
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (isUpcoming && routine.enabled) {
                        Text(
                            text = "NEXT",
                            color = Color(0xFF0B0E17),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = routine.displaySubtitle,
                    color = if (routine.enabled) Color(0xFFE2E8F0) else Color(0xFF64748B),
                    fontSize = 12.5.sp,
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
    availableRooms: List<String>,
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
    var targetRoom by remember(initial?.id) { mutableStateOf(initial?.targetRoom) }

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
        footer = {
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
                                targetRoom = targetRoom,
                            )
                        } else {
                            RoutineItem(
                                name = name.trim().ifBlank { "Routine" },
                                hour = h,
                                minute = m,
                                scene = selectedScene,
                                daysOfWeek = daysOfWeek,
                                targetRoom = targetRoom,
                            )
                        }
                        onSave(result)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        },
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

        val initialTarget = initial?.targetRoom?.takeIf { it.isNotBlank() }
        val roomChoices = buildList {
            addAll(availableRooms)
            val extra = (targetRoom ?: initialTarget)?.takeIf { it.isNotBlank() }
            if (extra != null && none { it.equals(extra, ignoreCase = true) }) {
                add(extra)
            }
        }
        if (roomChoices.size >= 2 || targetRoom != null || initialTarget != null) {
            Text("Target room", color = c.inkSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "room_whole_home") {
                    val active = targetRoom == null
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(if (active) c.amber.container else c.chip)
                            .border(1.dp, if (active) c.amber.accent else c.chipBorder, CircleShape)
                            .springPressable {
                                feel(Feel.TICK)
                                targetRoom = null
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Whole home",
                            color = if (active) c.amber.accent else c.inkSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                items(roomChoices, key = { "room_$it" }) { roomName ->
                    val active = targetRoom.equals(roomName, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(if (active) c.amber.container else c.chip)
                            .border(1.dp, if (active) c.amber.accent else c.chipBorder, CircleShape)
                            .springPressable {
                                feel(Feel.TICK)
                                targetRoom = roomName
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = roomName,
                            color = if (active) c.amber.accent else c.inkSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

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
    }
}
