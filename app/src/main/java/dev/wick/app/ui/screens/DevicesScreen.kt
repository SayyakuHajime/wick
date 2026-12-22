package dev.wick.app.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wick.app.domain.DeviceCapability
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.ProtocolKind
import dev.wick.app.domain.RoomState
import dev.wick.app.ui.components.ExpressiveBentoTile
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.PrimaryActionPill
import dev.wick.app.ui.components.SemanticSwitch
import dev.wick.app.ui.components.SingleLampHeroCard
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.springPressable
import dev.wick.app.ui.theme.wickColors
import java.util.UUID

@Composable
fun DevicesScreen(
    state: RoomState,
    onToggleDevice: (String) -> Unit,
    onScanNearby: () -> Unit,
    onToggleAwayRelay: () -> Unit,
    onAddDevice: (LightDevice) -> Unit,
    onRemoveDevice: (String) -> Unit,
    onUpdateNetwork: (deviceId: String, ip: String, tuyaId: String, tuyaKey: String, room: String, name: String) -> Unit,
) {
    val c = wickColors
    var showAddDialog by remember { mutableStateOf(false) }
    var showNetSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Pure hardware header: Devices + '+' (zero duplicate settings gear)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(text = "Devices", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(text = state.homeName, color = c.inkSoft, fontSize = 12.5.sp)
                }
                GlassCircleButton(
                    glyph = WickGlyph.PLUS,
                    contentDescription = "Add light",
                    onClick = { showAddDialog = true },
                )
            }
        }

        // Adaptive Visual Device Cards (full-width hero for 1 lamp / odd last lamp, 2-col bento for pairs)
        item {
            val placeDevices = state.placeDevices
            if (placeDevices.isEmpty()) {
                val shape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card)
                        .border(1.dp, c.cardBorder, shape)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WickIcon(WickGlyph.LAMP, c.inkMuted, size = 26.dp)
                    Text("No lights added yet", color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Tap Find nearby lights below to discover WiZ bulbs on your Wi-Fi, or add one manually with +.",
                        color = c.inkSoft,
                        fontSize = 12.5.sp,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    placeDevices.chunked(2).forEach { pair ->
                        if (pair.size == 1) {
                            val device = pair.first()
                            val isCeiling = device.form == LampForm.CEILING_DOWNLIGHT
                            SingleLampHeroCard(
                                tone = if (isCeiling) c.jade else c.peach,
                                glyph = if (isCeiling) WickGlyph.DOWNLIGHT else WickGlyph.LAMP,
                                title = device.name,
                                subtitle = if (!device.isLight) {
                                    "${device.brand} · ${device.room} · ${if (device.isOn) "On" else "Off"}"
                                } else if (device.isOn) {
                                    "${device.brand} · ${device.room} · ${device.brightness}%"
                                } else {
                                    "${device.brand} · ${device.room} · Off"
                                },
                                isOn = device.isOn,
                                onToggle = { onToggleDevice(device.id) },
                                minHeight = 100.dp,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { device ->
                                    val isCeiling = device.form == LampForm.CEILING_DOWNLIGHT
                                    ExpressiveBentoTile(
                                        tone = if (isCeiling) c.jade else c.peach,
                                        glyph = if (isCeiling) WickGlyph.DOWNLIGHT else WickGlyph.LAMP,
                                        title = device.name,
                                        subtitle = "${device.brand} · ${device.room}",
                                        isActive = device.isOn,
                                        dimWhenInactive = true,
                                        minHeight = 124.dp,
                                        onClick = { onToggleDevice(device.id) },
                                        modifier = Modifier.weight(1f),
                                        trailingIndicator = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (device.isOn) c.mint else Color(0xFF64748B)),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Single Friendly Local Discovery CTA
        item {
            PrimaryActionPill(
                label = if (state.isScanning) "Searching Wi-Fi…" else "Find nearby lights",
                glyph = WickGlyph.WIFI,
                enabled = !state.isScanning,
                onClick = onScanNearby,
            )
        }

        // Two Quiet Utility Rows (Away from home + expandable Local keys & IP for power users)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val shape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card)
                        .border(1.dp, c.cardBorder, shape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(c.sky.container),
                        contentAlignment = Alignment.Center,
                    ) {
                        WickIcon(WickGlyph.DEVICES, c.sky.accent, size = 19.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Away from home", color = c.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text("Control off Wi-Fi", color = c.inkSoft, fontSize = 12.sp)
                    }
                    SemanticSwitch(
                        checked = state.settings.awayCloudRelay,
                        activeColor = Color(0xFF10B981),
                        onCheckedChange = { onToggleAwayRelay() },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card)
                        .border(1.dp, c.cardBorder, shape)
                        .springPressable(isCard = true) { showNetSheet = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(c.chip),
                        contentAlignment = Alignment.Center,
                    ) {
                        WickIcon(WickGlyph.KEY, c.inkSoft, size = 19.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local keys & IP", color = c.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        val count = state.placeDevices.size
                        Text(
                            text = when (count) {
                                0 -> "No devices configured yet"
                                1 -> "1 device ready on Wi-Fi"
                                else -> "$count devices ready on Wi-Fi"
                            },
                            color = c.inkSoft,
                            fontSize = 12.sp,
                        )
                    }
                    WickIcon(WickGlyph.CHEVRON, c.inkSoft, size = 18.dp)
                }
            }
        }
    }

    if (showAddDialog) {
        AddDeviceDialog(
            activePlaceId = state.activePlace.id,
            onDismiss = { showAddDialog = false },
            onAdd = { dev ->
                onAddDevice(dev)
                showAddDialog = false
            },
        )
    }

    if (showNetSheet) {
        LocalKeysDialog(
            devices = state.placeDevices,
            onDismiss = { showNetSheet = false },
            onSave = { id, ip, devId, key, room, name ->
                onUpdateNetwork(id, ip, devId, key, room, name)
                showNetSheet = false
            },
            onRemove = { id ->
                onRemoveDevice(id)
                showNetSheet = false
            },
        )
    }
}

@Composable
private fun AddDeviceDialog(
    activePlaceId: String,
    onDismiss: () -> Unit,
    onAdd: (LightDevice) -> Unit,
) {
    var name by remember { mutableStateOf("Desk lamp") }
    var room by remember { mutableStateOf("Bedroom") }
    var ip by remember { mutableStateOf("192.168.1.40") }
    var isBardi by remember { mutableStateOf(false) }
    var selectedForm by remember { mutableStateOf(LampForm.BEDSIDE_LAMP) }
    var tuyaId by remember { mutableStateOf("") }
    var tuyaKey by remember { mutableStateOf("") }

    val formOptions = listOf(
        "Ceiling" to LampForm.CEILING_DOWNLIGHT,
        "Lamp" to LampForm.BEDSIDE_LAMP,
        "Strip" to LampForm.LIGHT_STRIP,
        "Plug" to LampForm.SMART_PLUG,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add device") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { isBardi = false }) { Text(if (!isBardi) "• Philips WiZ" else "Philips WiZ") }
                    TextButton(onClick = { isBardi = true }) { Text(if (isBardi) "• Bardi / Tuya" else "Bardi / Tuya") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    formOptions.forEach { (label, form) ->
                        TextButton(
                            onClick = { selectedForm = form },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Text(if (selectedForm == form) "• $label" else label, fontSize = 12.sp)
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, singleLine = true)
                OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("Local IP") }, singleLine = true)
                if (isBardi) {
                    OutlinedTextField(value = tuyaId, onValueChange = { tuyaId = it }, label = { Text("Tuya Device ID") }, singleLine = true)
                    OutlinedTextField(value = tuyaKey, onValueChange = { tuyaKey = it }, label = { Text("Tuya localKey (16 chars)") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val capability = if (selectedForm == LampForm.SMART_PLUG) {
                    DeviceCapability.SMART_PLUG
                } else {
                    DeviceCapability.LIGHT_RGBTW
                }
                onAdd(
                    LightDevice(
                        id = UUID.randomUUID().toString(),
                        name = name.ifBlank { "Light" },
                        room = room.trim().ifBlank { "Bedroom" },
                        brand = if (isBardi) "Bardi" else "WiZ",
                        protocol = if (isBardi) ProtocolKind.BARDI_TUYA_TCP else ProtocolKind.WIZ_UDP,
                        form = selectedForm,
                        ipAddress = ip.trim(),
                        placeId = activePlaceId,
                        capability = capability,
                        tuyaDeviceId = tuyaId.trim(),
                        tuyaLocalKey = tuyaKey.trim(),
                    ),
                )
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun LocalKeysDialog(
    devices: List<LightDevice>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
    onRemove: (String) -> Unit,
) {
    if (devices.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Local keys & IP") },
            text = { Text("No devices saved yet. Tap Find nearby lights or + to add one first.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        )
        return
    }

    var selected by remember(devices) { mutableStateOf(devices.first()) }
    var name by remember(selected) { mutableStateOf(selected.name) }
    var room by remember(selected) { mutableStateOf(selected.room) }
    var ip by remember(selected) { mutableStateOf(selected.ipAddress) }
    var tuyaId by remember(selected) { mutableStateOf(selected.tuyaDeviceId) }
    var tuyaKey by remember(selected) { mutableStateOf(selected.tuyaLocalKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Local keys & IP") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (devices.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        devices.forEach { d ->
                            TextButton(onClick = { selected = d }) {
                                Text(if (selected.id == d.id) "• ${d.name}" else d.name)
                            }
                        }
                    }
                }
                Text(
                    text = if (selected.protocol == ProtocolKind.WIZ_UDP) {
                        "Protocol: WiZ Local UDP 38899 (no key needed)"
                    } else {
                        "Protocol: Bardi / Tuya Local TCP 6668 (v${selected.tuyaVersion})"
                    },
                    fontSize = 12.sp,
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, singleLine = true)
                OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("IP address") }, singleLine = true)
                if (selected.protocol == ProtocolKind.BARDI_TUYA_TCP) {
                    OutlinedTextField(value = tuyaId, onValueChange = { tuyaId = it }, label = { Text("Tuya Device ID") }, singleLine = true)
                    OutlinedTextField(value = tuyaKey, onValueChange = { tuyaKey = it }, label = { Text("Tuya localKey") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onRemove(selected.id) }) { Text("Remove") }
                TextButton(
                    onClick = {
                        onSave(
                            selected.id,
                            ip,
                            tuyaId,
                            tuyaKey,
                            room.trim().ifBlank { "Bedroom" },
                            name.trim().ifBlank { selected.name },
                        )
                    },
                ) { Text("Save") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
