package com.example.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.ColorTone
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LaunchBehavior
import com.example.model.PerformanceProfile
import com.example.model.SidebarConfig
import com.example.model.SidebarSide
import com.example.model.SystemToolsState
import com.example.ui.sidebar.ColorToneOverlayFilter
import com.example.ui.sidebar.FloatingCalculatorWindow
import com.example.ui.sidebar.FloatingQuickNotesWindow
import com.example.ui.sidebar.FloatingTelemetryHudPill
import com.example.ui.sidebar.GameModeSidebarPanel
import com.example.ui.sidebar.HyperOsSidebarPanel
import com.example.ui.sidebar.SidebarEdgePill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.TurboCrimson
import kotlin.math.roundToInt

@Composable
fun HomeStudioScreen(
    config: SidebarConfig,
    pinnedApps: List<InstalledAppInfo>,
    isServiceRunning: Boolean,
    permissions: PermissionsSnapshot,
    telemetry: DeviceTelemetry,
    toolsState: SystemToolsState,
    onToggleService: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onRequestDndAccess: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenDevSettings: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onNavigateToAppsTab: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleLaunchBehavior: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleBoost: () -> Unit,
    onQuickNoteChange: (String) -> Unit,
    onToggleAutoGameMode: (Boolean) -> Unit,
    onToggleForceGamePreview: (Boolean) -> Unit,
    onTargetFpsChange: (Int) -> Unit,
    onColorToneChange: (ColorTone) -> Unit,
    onPerformanceProfileChange: (PerformanceProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewExpanded by remember { mutableStateOf(false) }
    var previewCalcOpen by remember { mutableStateOf(false) }
    var previewNotesOpen by remember { mutableStateOf(false) }
    var previewHudOpen by remember { mutableStateOf(false) }
    var previewForceStandard by remember { mutableStateOf(false) }
    var miniWinOffsetX by remember { mutableStateOf(16f) }
    var miniWinOffsetY by remember { mutableStateOf(36f) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Activation Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(
                    1.dp,
                    if (isServiceRunning) HyperCyan.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                if (isServiceRunning) {
                                    listOf(Color(0xFF0E2238), Color(0xFF0A1424))
                                } else {
                                    listOf(
                                        MaterialTheme.colorScheme.surface,
                                        MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isServiceRunning) MintEmerald else AmberPulse)
                                )
                                Text(
                                    text = if (isServiceRunning) "SYSTEM OVERLAY ACTIVE" else "READY FOR AOSP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isServiceRunning) MintEmerald else AmberPulse,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            }

                            Switch(
                                checked = isServiceRunning,
                                onCheckedChange = { checked ->
                                    if (checked && !permissions.canDrawOverlays) {
                                        onRequestOverlayPermission()
                                    } else {
                                        onToggleService(checked)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = HyperCyan
                                ),
                                modifier = Modifier.testTag("master_sidebar_switch")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Redmi Turbo 4 Pro Sidebar",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (isServiceRunning) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Floating HyperOS-style smart dock, AOSP freeform window launcher, mini calculator, notes & live telemetry for any Android phone.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isServiceRunning) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!permissions.canDrawOverlays) {
                                        onRequestOverlayPermission()
                                    } else {
                                        onToggleService(!isServiceRunning)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isServiceRunning) TurboCrimson else HyperCyan,
                                    contentColor = if (isServiceRunning) Color.White else Color(0xFF041524)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_overlay_button")
                            ) {
                                Icon(
                                    imageVector = if (isServiceRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        !permissions.canDrawOverlays -> "Enable Overlay"
                                        isServiceRunning -> "Stop Sidebar"
                                        else -> "Start Sidebar"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { previewExpanded = !previewExpanded },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_preview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (previewExpanded) "Hide Demo" else "Test Demo")
                            }
                        }
                    }
                }
            }
        }

        // Interactive In-App Redmi Turbo 4 Pro Simulator
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Interactive Sidebar Simulator",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Touch & slide inward from the ${config.side.name.lowercase()} edge (no tap needed)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = HyperCyan.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${pinnedApps.size} Pinned",
                                style = MaterialTheme.typography.labelSmall,
                                color = HyperCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mode Switcher for Simulator + Auto Game Mode Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !config.forceGameModePreview,
                                onClick = {
                                    previewForceStandard = false
                                    onToggleForceGamePreview(false)
                                },
                                label = { Text("Normal Mode") },
                                modifier = Modifier.testTag("sim_normal_mode")
                            )
                            FilterChip(
                                selected = config.forceGameModePreview,
                                onClick = {
                                    previewForceStandard = false
                                    onToggleForceGamePreview(true)
                                    previewExpanded = true
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Game Mode") },
                                modifier = Modifier.testTag("sim_game_mode")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Auto",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = config.autoGameMode,
                                onCheckedChange = onToggleAutoGameMode,
                                modifier = Modifier.testTag("auto_game_mode_switch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Simulated Phone Screen Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(488.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF172742),
                                        Color(0xFF0A101D)
                                    )
                                )
                            )
                            .border(1.5.dp, Color(0xFF28354D), RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (previewExpanded) previewExpanded = false
                            }
                    ) {
                        // Mock background wallpaper details
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = HyperCyan.copy(alpha = 0.35f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "AOSP Screen Preview",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "Slide inward from the ${config.side.name.lowercase()} edge",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569)
                            )
                        }

                        // Live Color Tone Overlay Preview
                        ColorToneOverlayFilter(colorTone = config.colorTone)

                        // Generous Edge Slide Zone + Pill inside Simulator (opens purely on slide, no tap required)
                        Box(
                            modifier = Modifier
                                .align(
                                    if (config.side == SidebarSide.RIGHT) Alignment.CenterEnd
                                    else Alignment.CenterStart
                                )
                                .width(40.dp)
                                .height(180.dp)
                                .pointerInput(config.side) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val startX = down.position.x
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                            val dx = change.position.x - startX
                                            val inward = if (config.side == SidebarSide.RIGHT) -dx else dx
                                            if (inward > 12f) {
                                                change.consume()
                                                previewForceStandard = false
                                                previewExpanded = true
                                                break
                                            }
                                        }
                                    }
                                }
                                .testTag("simulator_edge_pill"),
                            contentAlignment = if (config.side == SidebarSide.RIGHT) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            SidebarEdgePill(
                                config = config,
                                isExpanded = previewExpanded,
                                isGameModeActive = config.forceGameModePreview
                            )
                        }

                        // Floating Telemetry HUD inside Simulator
                        if (previewHudOpen) {
                            FloatingTelemetryHudPill(
                                telemetry = telemetry,
                                onDrag = { dx, dy ->
                                    miniWinOffsetX = (miniWinOffsetX + dx).coerceIn(0f, 180f)
                                    miniWinOffsetY = (miniWinOffsetY + dy).coerceIn(0f, 380f)
                                },
                                onClose = { previewHudOpen = false },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }

                        // Floating Calculator inside Simulator
                        if (previewCalcOpen) {
                            FloatingCalculatorWindow(
                                onDrag = { dx, dy ->
                                    miniWinOffsetX = (miniWinOffsetX + dx).coerceIn(0f, 180f)
                                    miniWinOffsetY = (miniWinOffsetY + dy).coerceIn(0f, 180f)
                                },
                                onClose = { previewCalcOpen = false },
                                modifier = Modifier
                                    .offset {
                                        IntOffset(miniWinOffsetX.roundToInt(), miniWinOffsetY.roundToInt())
                                    }
                            )
                        }

                        // Floating Quick Notes inside Simulator
                        if (previewNotesOpen) {
                            FloatingQuickNotesWindow(
                                initialText = config.quickNoteText,
                                onTextChange = onQuickNoteChange,
                                onDrag = { dx, dy ->
                                    miniWinOffsetX = (miniWinOffsetX + dx).coerceIn(0f, 160f)
                                    miniWinOffsetY = (miniWinOffsetY + dy).coerceIn(0f, 200f)
                                },
                                onClose = { previewNotesOpen = false },
                                modifier = Modifier
                                    .offset {
                                        IntOffset(miniWinOffsetX.roundToInt(), miniWinOffsetY.roundToInt())
                                    }
                            )
                        }

                        // Expanded HyperOS Sidebar Panel inside Simulator
                        androidx.compose.animation.AnimatedVisibility(
                            visible = previewExpanded,
                            enter = fadeIn() + slideInHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                initialOffsetX = { w -> if (config.side == SidebarSide.RIGHT) w else -w }
                            ),
                            exit = fadeOut() + slideOutHorizontally(
                                targetOffsetX = { w -> if (config.side == SidebarSide.RIGHT) w else -w }
                            ),
                            modifier = Modifier
                                .align(
                                    if (config.side == SidebarSide.RIGHT) Alignment.CenterEnd
                                    else Alignment.CenterStart
                                )
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            if (config.forceGameModePreview && !previewForceStandard) {
                                GameModeSidebarPanel(
                                    config = config,
                                    activeGameLabel = "Game Turbo Preview",
                                    telemetry = telemetry,
                                    toolsState = toolsState,
                                    isHudPinned = previewHudOpen,
                                    onClose = { previewExpanded = false },
                                    onSwitchToNormalView = { previewForceStandard = true },
                                    onTargetFpsChange = onTargetFpsChange,
                                    onColorToneChange = onColorToneChange,
                                    onPerformanceProfileChange = onPerformanceProfileChange,
                                    onToggleDnd = onToggleDnd,
                                    onToggleHud = { previewHudOpen = !previewHudOpen },
                                    onOpenCalculator = {
                                        previewExpanded = false
                                        previewNotesOpen = false
                                        previewCalcOpen = true
                                    },
                                    onOpenNotes = {
                                        previewExpanded = false
                                        previewCalcOpen = false
                                        previewNotesOpen = true
                                    }
                                )
                            } else {
                                HyperOsSidebarPanel(
                                    config = config,
                                    pinnedApps = pinnedApps,
                                    telemetry = telemetry,
                                    toolsState = toolsState,
                                    isHudPinned = previewHudOpen,
                                    onClose = { previewExpanded = false },
                                    onLaunchApp = { app ->
                                        previewExpanded = false
                                        onLaunchApp(app)
                                    },
                                    onOpenEditPins = {
                                        previewExpanded = false
                                        onNavigateToAppsTab()
                                    },
                                    onOpenCalculator = {
                                        previewExpanded = false
                                        previewNotesOpen = false
                                        previewCalcOpen = true
                                    },
                                    onOpenNotes = {
                                        previewExpanded = false
                                        previewCalcOpen = false
                                        previewNotesOpen = true
                                    },
                                    onToggleFlashlight = onToggleFlashlight,
                                    onToggleDnd = onToggleDnd,
                                    onToggleLaunchBehavior = onToggleLaunchBehavior,
                                    onToggleHud = { previewHudOpen = !previewHudOpen },
                                    onBrightnessChange = onBrightnessChange,
                                    onRequestWriteSettings = onRequestWriteSettings,
                                    onVolumeChange = onVolumeChange,
                                    onToggleBoost = onToggleBoost,
                                    onOpenDevSettings = onOpenDevSettings
                                )
                            }
                        }
                    }
                }
            }
        }

        // Permissions & AOSP Readiness Checklist
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "AOSP Permissions & Readiness",
                        style = MaterialTheme.typography.titleMedium
                    )

                    PermissionRow(
                        icon = Icons.Rounded.Layers,
                        title = "Display Over Other Apps",
                        subtitle = if (permissions.canDrawOverlays) "Granted — overlay ready on all screens" else "Required to float the sidebar on any app",
                        granted = permissions.canDrawOverlays,
                        actionLabel = "Grant",
                        onAction = onRequestOverlayPermission,
                        testTag = "perm_overlay_row"
                    )

                    PermissionRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Foreground Service Notification",
                        subtitle = if (permissions.hasNotificationPermission) "Granted — keeps sidebar alive reliably" else "Recommended on Android 13+ AOSP",
                        granted = permissions.hasNotificationPermission,
                        actionLabel = "Allow",
                        onAction = onRequestNotificationPermission,
                        testTag = "perm_notif_row"
                    )

                    PermissionRow(
                        icon = Icons.Rounded.SportsEsports,
                        title = "Usage Access (Auto Game Mode)",
                        subtitle = if (permissions.hasUsageStatsPermission) {
                            "Granted — auto-switches to Game Mode inside games"
                        } else {
                            "Required to auto-detect when you open a game"
                        },
                        granted = permissions.hasUsageStatsPermission,
                        actionLabel = "Grant",
                        onAction = onRequestUsageAccess,
                        testTag = "perm_usage_access_row"
                    )

                    PermissionRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Auto Split-Screen Helper",
                        subtitle = if (permissions.isSplitAccessibilityEnabled) {
                            "Active — opens apps in a small split screen instead of full screen"
                        } else {
                            "Recommended: lets apps open in small split-screen on any AOSP phone"
                        },
                        granted = permissions.isSplitAccessibilityEnabled,
                        actionLabel = "Enable",
                        onAction = onRequestAccessibility,
                        testTag = "perm_split_accessibility_row"
                    )

                    PermissionRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "AOSP Freeform Windows",
                        subtitle = if (permissions.isFreeformEnabledInAosp) {
                            "Enabled in Developer Options"
                        } else {
                            "Optional: enable in Developer Options for resizable floating popups"
                        },
                        granted = permissions.isFreeformEnabledInAosp,
                        actionLabel = "Setup",
                        onAction = onOpenDevSettings,
                        testTag = "perm_freeform_row"
                    )

                    if (!permissions.canWriteSettings) {
                        PermissionRow(
                            icon = Icons.Rounded.Bolt,
                            title = "Sidebar Brightness Slider",
                            subtitle = "Optional: allow modifying screen brightness",
                            granted = false,
                            actionLabel = "Allow",
                            onAction = onRequestWriteSettings,
                            testTag = "perm_write_settings_row"
                        )
                    }

                    if (!permissions.hasDndAccess) {
                        PermissionRow(
                            icon = Icons.Rounded.Bolt,
                            title = "Do Not Disturb Control",
                            subtitle = "Optional: toggle DND from Turbo Tools",
                            granted = false,
                            actionLabel = "Allow",
                            onAction = onRequestDndAccess,
                            testTag = "perm_dnd_row"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) MintEmerald else HyperCyan,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = MintEmerald,
                modifier = Modifier.size(22.dp)
            )
        } else {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
