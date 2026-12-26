package dev.wick.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.wick.app.data.WickRepository
import dev.wick.app.ui.components.GlassTabItem
import dev.wick.app.ui.components.GlassTabs
import dev.wick.app.ui.components.LocalLiquidBackdrop
import dev.wick.app.ui.components.SkyBackground
import dev.wick.app.ui.components.WickBottomSheet
import dev.wick.app.ui.components.WickGlyph
import dev.wick.app.ui.components.WickIcon
import dev.wick.app.ui.components.WickSheetButton
import dev.wick.app.ui.components.liquidBackdropSource
import dev.wick.app.ui.components.rememberLiquidBackdropState
import dev.wick.app.ui.components.springPressable
import androidx.compose.runtime.CompositionLocalProvider
import dev.wick.app.ui.theme.kelvinOrbColors
import dev.wick.app.ui.theme.wickColors
import kotlinx.coroutines.delay

private enum class ChildRoute {
    NONE,
    BEDROOM,
    SETTINGS,
}

private val TopTabs = listOf(
    GlassTabItem("home", "Home", WickGlyph.HOME),
    GlassTabItem("presets", "Presets", WickGlyph.SPARK),
    GlassTabItem("routines", "Routines", WickGlyph.ROUTINES),
    GlassTabItem("devices", "Devices", WickGlyph.DEVICES),
)

@Composable
fun WickRoot(repository: WickRepository) {
    val state by repository.state.collectAsState()
    val repoBanner by repository.bannerMessage.collectAsState()
    val c = wickColors

    var selectedTab by remember { mutableIntStateOf(0) }
    var childRoute by remember { mutableStateOf(ChildRoute.NONE) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showVpnHelpSheet by remember { mutableStateOf(false) }

    LaunchedEffect(repoBanner) {
        if (repoBanner != null) {
            toastMessage = repoBanner
            repository.clearBanner()
        }
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2400L)
            toastMessage = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                repository.syncLiveStateFromLan()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = childRoute != ChildRoute.NONE) {
        childRoute = ChildRoute.NONE
    }

    BackHandler(
        enabled = childRoute == ChildRoute.NONE &&
            selectedTab == 0 &&
            state.isMultiRoom &&
            state.selectedRoom != null,
    ) {
        repository.selectRoom(null)
    }

    val ambientColor = state.displayRgb?.let { (r, g, b) -> Color(r, g, b) }
        ?: kelvinOrbColors(state.displayKelvin).first
    val backdropState = rememberLiquidBackdropState()

    Box(modifier = Modifier.fillMaxSize()) {
        SkyBackground(
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(backdropState),
            ambientColor = ambientColor,
            ambientPower = state.displayPower,
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
            // Screen Stage
            val routeKey = if (childRoute != ChildRoute.NONE) "child_$childRoute" else "tab_$selectedTab"
            AnimatedContent(
                targetState = routeKey,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val isChildEnter = targetState.startsWith("child_")
                    val isChildExit = initialState.startsWith("child_")
                    when {
                        isChildEnter -> (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = FastOutSlowInEasing))) togetherWith
                            (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 0.98f, animationSpec = tween(150, easing = FastOutSlowInEasing)))
                        isChildExit -> (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.98f, animationSpec = tween(200, easing = FastOutSlowInEasing))) togetherWith
                            (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(160, easing = FastOutSlowInEasing)))
                        else -> {
                            val fromIdx = initialState.removePrefix("tab_").toIntOrNull() ?: 0
                            val toIdx = targetState.removePrefix("tab_").toIntOrNull() ?: 0
                            val dir = if (toIdx >= fromIdx) 1 else -1
                            (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { dir * (it / 16) }) togetherWith
                                (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -dir * (it / 22) })
                        }
                    }
                },
                label = "wickScreenStage",
            ) { key ->
                when (key) {
                    "child_BEDROOM" -> BedroomScreen(
                        state = state,
                        onBack = { childRoute = ChildRoute.NONE },
                        onTogglePower = { repository.toggleMasterPower() },
                        onBrightnessChange = { repository.setBrightness(it) },
                        onKelvinChange = { repository.setKelvin(it) },
                        onToggleDevice = { repository.toggleDevice(it) },
                        onScrubDeviceBrightness = { id, pct -> repository.setDeviceBrightness(id, pct) },
                        onSelectDeviceScope = { repository.selectDeviceScope(it) },
                        onRgbChange = { r, g, b -> repository.applyRgb(r, g, b) },
                        onSelectScene = { repository.applyScene(it) },
                        onSpeedChange = { repository.setDynamicSpeed(it) },
                        onStartSleepTimer = { repository.startSleepTimer(it) },
                        onCancelSleepTimer = { repository.cancelSleepTimer() },
                        onSaveCustomMood = { name, b, k, rgb, presetId, coverFile ->
                            repository.saveCurrentAsCustomMood(name, b, k, rgb, presetId, coverFile)
                        },
                        onApplyCustomMood = { repository.applyCustomMood(it) },
                        onToggleWarmGlow = { repository.toggleWarmGlow() },
                        onToggleBrighterColors = { repository.toggleBrighterColors() },
                    )
                    "child_SETTINGS" -> SettingsScreen(
                        state = state,
                        onBack = { childRoute = ChildRoute.NONE },
                        onSelectSkyTheme = { repository.setSkyTheme(it) },
                        onSelectMotion = { repository.setMotionPreset(it) },
                        onToggleSolidGlass = { repository.toggleSolidGlass() },
                        onToggleHaptics = { repository.toggleHaptics() },
                        onRetryConnection = { repository.retryConnection() },
                        onToast = { toastMessage = it },
                        onSetUserName = { repository.setUserName(it) },
                        onRenameActivePlace = { repository.renamePlace(state.activePlace.id, it) },
                        onToggleCircadian = { repository.toggleCircadian() },
                        onToggleWarmGlow = { repository.toggleWarmGlow() },
                        onToggleBrighterColors = { repository.toggleBrighterColors() },
                    )
                    "tab_1" -> PresetsScreen(
                        state = state,
                        onTogglePower = { repository.toggleMasterPower() },
                        onSelectScene = { repository.applyScene(it) },
                        onSpeedChange = { repository.setDynamicSpeed(it) },
                        onSaveCustomMood = { name, b, k, rgb, presetId, coverFile ->
                            repository.saveCurrentAsCustomMood(name, b, k, rgb, presetId, coverFile)
                        },
                        onApplyCustomMood = { repository.applyCustomMood(it) },
                        onRemoveCustomMood = { repository.removeCustomMood(it) },
                    )
                    "tab_2" -> RoutinesScreen(
                        state = state,
                        onToggleRoutine = { repository.toggleRoutine(it) },
                        onAddRoutine = { repository.addRoutine(it) },
                        onUpdateRoutine = { repository.updateRoutine(it) },
                        onRemoveRoutine = { repository.removeRoutine(it) },
                    )
                    "tab_3" -> DevicesScreen(
                        state = state,
                        onToggleDevice = { repository.toggleDevice(it) },
                        onToggleRoomPower = { repository.toggleRoomPower(it) },
                        onScrubDeviceBrightness = { id, pct -> repository.setDeviceBrightness(id, pct) },
                        onScanNearby = { repository.scanNearbyLights() },
                        onToggleAwayRelay = { repository.toggleAwayRelay() },
                        onAddDevice = { repository.addDevice(it) },
                        onRemoveDevice = { repository.removeDevice(it) },
                        onBlinkDevice = { repository.pulseDevice(it) },
                        onUpdateNetwork = { id, ip, tuyaId, tuyaKey, room, name ->
                            repository.updateDeviceNetwork(id, ip, tuyaId, tuyaKey, room, name)
                        },
                    )
                    else -> HomeScreen(
                        state = state,
                        onOpenSettings = { childRoute = ChildRoute.SETTINGS },
                        onOpenBedroom = { childRoute = ChildRoute.BEDROOM },
                        onOpenPresets = { selectedTab = 1 },
                        onOpenRoutines = { selectedTab = 2 },
                        onTogglePower = { repository.toggleMasterPower() },
                        onSelectScene = { repository.applyScene(it) },
                        onNudgeBrightness = { repository.nudgeBrightness(it) },
                        onScrubBrightness = { repository.setBrightness(it) },
                        onSelectPlace = { repository.selectPlace(it) },
                        onAddPlace = { repository.addPlace(it) },
                        onRenamePlace = { id, name -> repository.renamePlace(id, name) },
                        onSelectRoom = { repository.selectRoom(it) },
                        onSelectDeviceScope = { repository.selectDeviceScope(it) },
                        onToggleRoomPower = { repository.toggleRoomPower(it) },
                        onScrubRoomBrightness = { room, pct -> repository.setRoomBrightness(room, pct) },
                        onSetAllRoomsPower = { repository.setAllRoomsPower(it) },
                        onCancelSleepTimer = { repository.cancelSleepTimer() },
                        onApplyCustomMood = { repository.applyCustomMood(it) },
                        onRemoveCustomMood = { repository.removeCustomMood(it) },
                    )
                }
            }
        }
        }

        CompositionLocalProvider(LocalLiquidBackdrop provides backdropState) {
            val dockOffset = if (childRoute == ChildRoute.NONE) 82.dp else 16.dp

            // Animated Feedback Toast Pill (stacks cleanly above offline capsule when both are visible)
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = dockOffset + if (state.isOffline) 58.dp else 10.dp),
            ) {
                val msg = toastMessage.orEmpty()
                Text(
                    text = msg,
                    color = c.actionInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .shadow(12.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(c.actionBg)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            // Floating Bottom Offline / VPN Capsule (overlay above dock, zero page layout shift)
            AnimatedVisibility(
                visible = state.isOffline,
                enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = dockOffset),
            ) {
                val bannerTone = if (state.isVpnActive) c.amber else c.tomatoTone
                val capsuleBg = when {
                    c.isDark && state.isVpnActive -> Color(0xF01C170F)
                    c.isDark -> Color(0xF01A1318)
                    state.isVpnActive -> Color(0xF5FFFBEB)
                    else -> Color(0xF5FFF5F5)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .shadow(16.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(capsuleBg)
                        .border(1.dp, bannerTone.border, CircleShape)
                        .springPressable {
                            if (state.isVpnActive) {
                                showVpnHelpSheet = true
                            } else {
                                repository.retryConnection()
                            }
                        }
                        .padding(start = 16.dp, end = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(bannerTone.accent),
                        )
                        Text(
                            text = if (state.isVpnActive) "VPN blocking Wi-Fi" else "Offline on Wi-Fi",
                            color = c.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(bannerTone.container)
                            .border(1.dp, bannerTone.border, CircleShape)
                            .springPressable {
                                if (state.isVpnActive) {
                                    showVpnHelpSheet = true
                                } else {
                                    repository.retryConnection()
                                }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.isVpnActive) "Fix" else "Retry",
                            color = bannerTone.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Floating Liquid Glass Bottom Dock (top-level tabs only — live AGSL refraction over backdrop)
            AnimatedVisibility(
                visible = childRoute == ChildRoute.NONE,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                GlassTabs(
                    items = TopTabs,
                    selectedIndex = selectedTab,
                    onSelect = { index ->
                        selectedTab = index
                        childRoute = ChildRoute.NONE
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (showVpnHelpSheet) {
            val context = LocalContext.current
            WickBottomSheet(
                title = "Allow local Wi-Fi in VPN",
                subtitle = "Your VPN is currently blocking local bulb traffic (192.168.x.x)",
                onDismiss = { showVpnHelpSheet = false },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. Open your VPN app (e.g. Proton VPN, WARP, WireGuard).",
                        color = c.ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "2. Go to Settings → turn on LAN connections (or Local network access).",
                        color = c.ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "3. Or open Split Tunneling and exclude Wicklux so local lights stay instant while your VPN stays on.",
                        color = c.inkSoft,
                        fontSize = 13.sp,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WickSheetButton(
                        label = "Android VPN",
                        primary = false,
                        onClick = {
                            showVpnHelpSheet = false
                            runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    WickSheetButton(
                        label = "Retry Wi-Fi",
                        onClick = {
                            showVpnHelpSheet = false
                            repository.retryConnection()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
