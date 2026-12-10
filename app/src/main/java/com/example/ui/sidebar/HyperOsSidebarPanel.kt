package com.example.ui.sidebar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LaunchBehavior
import com.example.model.SidebarConfig
import com.example.model.SidebarPanelTab
import com.example.model.SidebarSide
import com.example.model.SidebarVisualStyle
import com.example.model.SystemToolsState
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.TurboCrimson

@Composable
fun SidebarEdgePill(
    config: SidebarConfig,
    isExpanded: Boolean,
    isGameModeActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = when {
        isGameModeActive || config.boostLevel > 0 -> TurboCrimson
        config.visualStyle == SidebarVisualStyle.TURBO_CRIMSON -> TurboCrimson
        config.visualStyle == SidebarVisualStyle.FROST_LIGHT -> Color(0xFF0284C7)
        else -> HyperCyan
    }

    val coreColor = when (config.visualStyle) {
        SidebarVisualStyle.FROST_LIGHT -> Color(0xFFF8FAFC)
        else -> Color(0xFFE2E8F0)
    }

    val pillShape = if (config.side == SidebarSide.RIGHT) {
        RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp)
    }

    Box(
        modifier = modifier
            .alpha(if (isExpanded) 0.25f else config.handleOpacity)
            .width(30.dp)
            .height(config.handleHeightDp.dp)
            .padding(
                start = if (config.side == SidebarSide.RIGHT) 20.dp else 2.dp,
                end = if (config.side == SidebarSide.LEFT) 20.dp else 2.dp
            ),
        contentAlignment = if (config.side == SidebarSide.RIGHT) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .width(config.handleThicknessDp.dp)
                .height(config.handleHeightDp.dp)
                .clip(pillShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.85f),
                            coreColor.copy(alpha = 0.96f),
                            accent.copy(alpha = 0.85f)
                        )
                    )
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.55f), pillShape)
        )
    }
}

@Composable
fun HyperOsSidebarPanel(
    config: SidebarConfig,
    pinnedApps: List<InstalledAppInfo>,
    telemetry: DeviceTelemetry,
    toolsState: SystemToolsState,
    isHudPinned: Boolean,
    onClose: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenEditPins: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenNotes: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleLaunchBehavior: () -> Unit,
    onToggleHud: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onRequestWriteSettings: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleBoost: () -> Unit,
    onOpenDevSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(SidebarPanelTab.APPS) }

    val isLight = config.visualStyle == SidebarVisualStyle.FROST_LIGHT
    val accent = when {
        config.boostLevel > 0 -> TurboCrimson
        config.visualStyle == SidebarVisualStyle.TURBO_CRIMSON -> TurboCrimson
        isLight -> Color(0xFF0284C7)
        else -> HyperCyan
    }

    val panelBg = if (isLight) {
        Color(0xF0F8FAFC)
    } else {
        Color(0xEB0B111E)
    }
    val cardBg = if (isLight) Color(0xFFE9EFF7) else Color(0xFF161F31)
    val borderColor = if (isLight) Color(0xFFD0DCEB) else Color(0xFF2B3952)
    val textPrimary = if (isLight) Color(0xFF0F172A) else Color(0xFFF1F5F9)
    val textSecondary = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8)

    Surface(
        modifier = modifier
            .width(232.dp)
            .heightIn(min = 340.dp, max = 468.dp),
        shape = RoundedCornerShape(28.dp),
        color = panelBg,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.9f))
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            if (isLight) Color(0x22DCE6F2) else Color(0x33040812)
                        )
                    )
                )
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header with HyperOS badge & Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = if (config.boostLevel > 0) "TURBO BAR" else "SMART SIDEBAR",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = textPrimary
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("sidebar_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Collapse sidebar",
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Mode Switcher Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SidebarModeChip(
                        label = "Apps",
                        icon = Icons.Rounded.Apps,
                        selected = activeTab == SidebarPanelTab.APPS,
                        accent = accent,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = { activeTab = SidebarPanelTab.APPS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sidebar_tab_apps")
                    )
                    SidebarModeChip(
                        label = "Tools",
                        icon = Icons.Rounded.Tune,
                        selected = activeTab == SidebarPanelTab.TOOLS,
                        accent = accent,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = { activeTab = SidebarPanelTab.TOOLS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sidebar_tab_tools")
                    )
                    SidebarModeChip(
                        label = "Turbo",
                        icon = Icons.Rounded.Bolt,
                        selected = activeTab == SidebarPanelTab.TURBO,
                        accent = TurboCrimson,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = { activeTab = SidebarPanelTab.TURBO },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sidebar_tab_turbo")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "sidebar_tab_content"
                ) { tab ->
                    when (tab) {
                        SidebarPanelTab.APPS -> AppsTabContent(
                            config = config,
                            pinnedApps = pinnedApps,
                            accent = accent,
                            cardBg = cardBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onLaunchApp = onLaunchApp,
                            onOpenEditPins = onOpenEditPins,
                            onOpenCalculator = onOpenCalculator,
                            onOpenNotes = onOpenNotes
                        )

                        SidebarPanelTab.TOOLS -> ToolsTabContent(
                            config = config,
                            toolsState = toolsState,
                            isHudPinned = isHudPinned,
                            accent = accent,
                            cardBg = cardBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onToggleFlashlight = onToggleFlashlight,
                            onToggleDnd = onToggleDnd,
                            onToggleLaunchBehavior = onToggleLaunchBehavior,
                            onToggleHud = onToggleHud,
                            onBrightnessChange = onBrightnessChange,
                            onRequestWriteSettings = onRequestWriteSettings,
                            onVolumeChange = onVolumeChange,
                            onOpenDevSettings = onOpenDevSettings
                        )

                        SidebarPanelTab.TURBO -> TurboTabContent(
                            config = config,
                            telemetry = telemetry,
                            isHudPinned = isHudPinned,
                            cardBg = cardBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onToggleBoost = onToggleBoost,
                            onToggleHud = onToggleHud
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
        label = "chip_bg"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else textSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) textPrimary else textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AppsTabContent(
    config: SidebarConfig,
    pinnedApps: List<InstalledAppInfo>,
    accent: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenEditPins: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenNotes: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Floating Mini-Apps Bar (always works in AOSP overlay without dev flags)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniAppQuickChip(
                label = "Float Calc",
                icon = Icons.Rounded.Calculate,
                accent = accent,
                cardBg = cardBg,
                textPrimary = textPrimary,
                onClick = onOpenCalculator,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sidebar_open_calc")
            )
            MiniAppQuickChip(
                label = "Quick Note",
                icon = Icons.Rounded.EditNote,
                accent = MintEmerald,
                cardBg = cardBg,
                textPrimary = textPrimary,
                onClick = onOpenNotes,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sidebar_open_notes")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (pinnedApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No pinned apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap + Edit Dock below",
                        style = MaterialTheme.typography.labelMedium,
                        color = textSecondary
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 250.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pinnedApps, key = { it.packageName }) { app ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg.copy(alpha = 0.72f))
                            .clickable { onLaunchApp(app) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(accent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (config.launchBehavior == LaunchBehavior.FREEFORM_FIRST) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureInPictureAlt,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(9.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Edit Dock button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .clickable(onClick = onOpenEditPins)
                .padding(vertical = 9.dp, horizontal = 12.dp)
                .testTag("sidebar_edit_dock"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Edit pinned apps",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Customize Dock",
                style = MaterialTheme.typography.labelLarge,
                color = textPrimary
            )
        }
    }
}

@Composable
private fun MiniAppQuickChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    cardBg: Color,
    textPrimary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ToolsTabContent(
    config: SidebarConfig,
    toolsState: SystemToolsState,
    isHudPinned: Boolean,
    accent: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    onToggleFlashlight: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleLaunchBehavior: () -> Unit,
    onToggleHud: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onRequestWriteSettings: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenDevSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 2x2 Quick Action Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolToggleTile(
                label = "Torch",
                icon = Icons.Rounded.FlashlightOn,
                active = toolsState.isFlashlightOn,
                accent = AmberPulse,
                cardBg = cardBg,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = onToggleFlashlight,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_torch")
            )
            ToolToggleTile(
                label = if (toolsState.hasDndAccess) "DND" else "DND Setup",
                icon = Icons.Rounded.DoNotDisturbOn,
                active = toolsState.isDndEnabled,
                accent = TurboCrimson,
                cardBg = cardBg,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = onToggleDnd,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_dnd")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolToggleTile(
                label = when (config.launchBehavior) {
                    LaunchBehavior.FREEFORM_FIRST -> "Float Win"
                    LaunchBehavior.SPLIT_SCREEN -> "Split Win"
                    LaunchBehavior.STANDARD -> "Full Win"
                },
                icon = Icons.Rounded.PictureInPictureAlt,
                active = config.launchBehavior != LaunchBehavior.STANDARD,
                accent = accent,
                cardBg = cardBg,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = onToggleLaunchBehavior,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_launch_mode")
            )
            ToolToggleTile(
                label = "Stats HUD",
                icon = Icons.Rounded.Speed,
                active = isHudPinned,
                accent = MintEmerald,
                cardBg = cardBg,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onClick = onToggleHud,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tool_hud")
            )
        }

        // Brightness Slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BrightnessHigh,
                        contentDescription = null,
                        tint = AmberPulse,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Brightness",
                        style = MaterialTheme.typography.labelMedium,
                        color = textPrimary
                    )
                }
                if (!toolsState.canWriteSettings) {
                    Text(
                        text = "Grant",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.clickable(onClick = onRequestWriteSettings)
                    )
                } else {
                    Text(
                        text = "${(toolsState.brightnessFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
            }
            Slider(
                value = toolsState.brightnessFraction,
                onValueChange = {
                    if (toolsState.canWriteSettings) onBrightnessChange(it) else onRequestWriteSettings()
                },
                colors = SliderDefaults.colors(
                    thumbColor = AmberPulse,
                    activeTrackColor = AmberPulse
                ),
                modifier = Modifier.height(28.dp)
            )
        }

        // Media Volume Slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Media Volume",
                        style = MaterialTheme.typography.labelMedium,
                        color = textPrimary
                    )
                }
                Text(
                    text = "${(toolsState.volumeFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = textSecondary
                )
            }
            Slider(
                value = toolsState.volumeFraction,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent
                ),
                modifier = Modifier.height(28.dp)
            )
        }

        // Developer Options / Freeform quick jump
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .clickable(onClick = onOpenDevSettings)
                .padding(vertical = 8.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AOSP Dev Settings",
                    style = MaterialTheme.typography.labelMedium,
                    color = textPrimary
                )
            }
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = null,
                tint = textSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ToolToggleTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.22f) else cardBg,
        label = "tool_bg"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (active) accent.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active) textPrimary else textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun TurboTabContent(
    config: SidebarConfig,
    telemetry: DeviceTelemetry,
    isHudPinned: Boolean,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    onToggleBoost: () -> Unit,
    onToggleHud: () -> Unit
) {
    val isTurbo = config.boostLevel > 0
    val pulseScale by animateFloatAsState(
        targetValue = if (isTurbo) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "turbo_scale"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Redmi Turbo 4 Pro Performance Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (isTurbo) {
                        Brush.linearGradient(
                            listOf(
                                TurboCrimson.copy(alpha = 0.35f),
                                Color(0xFF3A121C)
                            )
                        )
                    } else {
                        Brush.linearGradient(listOf(cardBg, cardBg))
                    }
                )
                .border(
                    1.dp,
                    if (isTurbo) TurboCrimson.copy(alpha = 0.8f) else Color.Transparent,
                    RoundedCornerShape(18.dp)
                )
                .clickable(onClick = onToggleBoost)
                .padding(12.dp)
                .testTag("turbo_mode_toggle")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTurbo) "TURBO BOOST ON" else "BALANCED MODE",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isTurbo) Color.White else textPrimary
                    )
                    Text(
                        text = if (isTurbo) "High-contrast HUD & touch priority" else "Tap to engage Turbo profile",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isTurbo) TurboCrimson.copy(alpha = 0.9f) else textSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.RocketLaunch,
                    contentDescription = "Toggle Turbo Mode",
                    tint = if (isTurbo) TurboCrimson else textSecondary,
                    modifier = Modifier.size((24 * pulseScale).dp)
                )
            }
        }

        // Live Memory Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = HyperCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RAM Load",
                        style = MaterialTheme.typography.labelMedium,
                        color = textPrimary
                    )
                }
                Text(
                    text = "${telemetry.usedRamMb}/${telemetry.totalRamMb} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = HyperCyan,
                    fontFamily = JetBrainsMonoFamily
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { telemetry.ramUsageFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (telemetry.ramUsageFraction > 0.85f) TurboCrimson else HyperCyan,
                trackColor = Color.White.copy(alpha = 0.1f)
            )
        }

        // Battery + Temp + Net Telemetry
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = MintEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Battery", style = MaterialTheme.typography.labelMedium, color = textSecondary)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = textPrimary
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = AmberPulse,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thermal", style = MaterialTheme.typography.labelMedium, color = textSecondary)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format("%.1f°C", telemetry.batteryTempC),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = textPrimary
                )
            }
        }

        // Pin Telemetry HUD Pill Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isHudPinned) MintEmerald.copy(alpha = 0.22f) else cardBg)
                .border(
                    1.dp,
                    if (isHudPinned) MintEmerald.copy(alpha = 0.7f) else Color.Transparent,
                    RoundedCornerShape(14.dp)
                )
                .clickable(onClick = onToggleHud)
                .padding(vertical = 9.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = if (isHudPinned) MintEmerald else HyperCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isHudPinned) "Hide Telemetry Pill" else "Pin Floating Telemetry HUD",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textPrimary
            )
        }
    }
}
