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
import dev.wick.app.domain.LampForm
import dev.wick.app.domain.LightDevice
import dev.wick.app.domain.ProtocolKind
import dev.wick.app.domain.RoomState
import dev.wick.app.ui.components.ExpressiveBentoTile
import dev.wick.app.ui.components.GlassCircleButton
import dev.wick.app.ui.components.PrimaryActionPill
import dev.wick.app.ui.components.SemanticSwitch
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
    onUpdateNetwork: (deviceId: String, ip: String, tuyaId: String, tuyaKey: String) -> Unit,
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
                Text(text = "Devices", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                GlassCircleButton(
                    glyph = WickGlyph.PLUS,
                    contentDescription = "Add light",
                    onClick = { showAddDialog = true },
                )
            }
        }

        // Expressive Side-by-Side Visual Device Cards (zero network jargon on main surface)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.devices.chunked(2).forEach { pair ->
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
                                minHeight = 132.dp,
                                onClick = { onToggleDevice(device.id) },
                                modifier = Modifier.weight(1f),
                                trailingIndicator = {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(if (device.isOn) c.mint else Color(0xFF64748B)),
                                    )
                                },
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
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
                        Text("${state.devices.size} lights ready on Wi-Fi", color = c.inkSoft, fontSize = 12.sp)
                    }
                    WickIcon(WickGlyph.CHEVRON, c.inkSoft, size = 18.dp)
                }
            }
        }
    }

    if (showAddDialog) {
        AddDeviceDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { dev ->
                onAddDevice(dev)
                showAddDialog = false
            },
        )
    }

    if (showNetSheet) {
        LocalKeysDialog(
            devices = state.devices,
            onDismiss = { showNetSheet = false },
            onSave = { id, ip, devId, key ->
                onUpdateNetwork(id, ip, devId, key)
                showNetSheet = false
            },
        )
    }
}

@Composable
private fun AddDeviceDialog(
    onDismiss: () -> Unit,
    onAdd: (LightDevice) -> Unit,
) {
    var name by remember { mutableStateOf("Desk lamp") }
    var ip by remember { mutableStateOf("192.168.1.40") }
    var isBardi by remember { mutableStateOf(false) }
    var tuyaId by remember { mutableStateOf("") }
    var tuyaKey by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add light") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { isBardi = false }) { Text(if (!isBardi) "• Philips WiZ" else "Philips WiZ") }
                    TextButton(onClick = { isBardi = true }) { Text(if (isBardi) "• Bardi / Tuya" else "Bardi / Tuya") }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("Local IP") }, singleLine = true)
                if (isBardi) {
                    OutlinedTextField(value = tuyaId, onValueChange = { tuyaId = it }, label = { Text("Tuya Device ID") }, singleLine = true)
                    OutlinedTextField(value = tuyaKey, onValueChange = { tuyaKey = it }, label = { Text("Tuya localKey (16 chars)") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAdd(
                    LightDevice(
                        id = UUID.randomUUID().toString(),
                        name = name.ifBlank { "Light" },
                        room = "Bedroom",
                        brand = if (isBardi) "Bardi" else "WiZ",
                        protocol = if (isBardi) ProtocolKind.BARDI_TUYA_TCP else ProtocolKind.WIZ_UDP,
                        form = if (isBardi) LampForm.BEDSIDE_LAMP else LampForm.CEILING_DOWNLIGHT,
                        ipAddress = ip.trim(),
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
    onSave: (String, String, String, String) -> Unit,
) {
    var selected by remember { mutableStateOf(devices.first()) }
    var ip by remember(selected) { mutableStateOf(selected.ipAddress) }
    var tuyaId by remember(selected) { mutableStateOf(selected.tuyaDeviceId) }
    var tuyaKey by remember(selected) { mutableStateOf(selected.tuyaLocalKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Local keys & IP") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    devices.forEach { d ->
                        TextButton(onClick = { selected = d }) {
                            Text(if (selected.id == d.id) "• ${d.name}" else d.name)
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
                OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("IP address") }, singleLine = true)
                if (selected.protocol == ProtocolKind.BARDI_TUYA_TCP) {
                    OutlinedTextField(value = tuyaId, onValueChange = { tuyaId = it }, label = { Text("Tuya Device ID") }, singleLine = true)
                    OutlinedTextField(value = tuyaKey, onValueChange = { tuyaKey = it }, label = { Text("Tuya localKey") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected.id, ip, tuyaId, tuyaKey) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
