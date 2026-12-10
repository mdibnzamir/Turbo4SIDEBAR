package com.example.ui.sidebar

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorTone
import com.example.model.DeviceTelemetry
import com.example.model.PerformanceProfile
import com.example.model.SidebarConfig
import com.example.model.SystemToolsState
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.TurboCrimson

@Composable
fun GameModeSidebarPanel(
    config: SidebarConfig,
    activeGameLabel: String?,
    telemetry: DeviceTelemetry,
    toolsState: SystemToolsState,
    isHudPinned: Boolean,
    onClose: () -> Unit,
    onSwitchToNormalView: () -> Unit,
    onTargetFpsChange: (Int) -> Unit,
    onColorToneChange: (ColorTone) -> Unit,
    onPerformanceProfileChange: (PerformanceProfile) -> Unit,
    onToggleDnd: () -> Unit,
    onToggleHud: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (config.performanceProfile) {
        PerformanceProfile.TURBO -> TurboCrimson
        PerformanceProfile.BOOST -> AmberPulse
        PerformanceProfile.PERFORMANCE -> HyperCyan
        PerformanceProfile.NORMAL -> MintEmerald
    }

    val panelBg = Color(0xF2080B14)
    val cardBg = Color(0xFF131A2B)
    val fpsOptions = (telemetry.supportedRefreshRates + listOf(30, 45, 60, 90, 120))
        .distinct()
        .filter { it <= (telemetry.supportedRefreshRates.maxOrNull() ?: 120).coerceAtLeast(60) }
        .sorted()

    Surface(
        modifier = modifier
            .width(248.dp)
            .heightIn(min = 360.dp, max = 474.dp),
        shape = RoundedCornerShape(28.dp),
        color = panelBg,
        shadowElevation = 20.dp,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            Color(0x33050811)
                        )
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Game Turbo Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "GAME TURBO",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = activeGameLabel ?: "Gaming Mode Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSwitchToNormalView,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("game_switch_normal_apps")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Open standard apps dock",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("game_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Collapse game sidebar",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Live FPS Meter + FPS Increase/Decrease Stepper
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "LIVE FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${telemetry.currentFps}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MintEmerald
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "FPS / ${telemetry.displayHz}Hz",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    // - / + Target FPS Stepper
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B))
                                .clickable {
                                    val lower = fpsOptions.lastOrNull { it < config.targetFps }
                                        ?: (config.targetFps - 15).coerceAtLeast(30)
                                    onTargetFpsChange(lower)
                                }
                                .testTag("fps_decrease_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease FPS",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Text(
                            text = "${config.targetFps}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accent
                        )

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B))
                                .clickable {
                                    val maxFps = fpsOptions.maxOrNull() ?: 120
                                    val higher = fpsOptions.firstOrNull { it > config.targetFps }
                                        ?: (config.targetFps + 15).coerceAtMost(maxFps)
                                    onTargetFpsChange(higher)
                                }
                                .testTag("fps_increase_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase FPS",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Quick FPS Preset Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    fpsOptions.take(4).forEach { fps ->
                        val selected = config.targetFps == fps
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent.copy(alpha = 0.25f) else Color(0xFF1B2438))
                                .border(
                                    1.dp,
                                    if (selected) accent else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onTargetFpsChange(fps) }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$fps",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }

            // Clock Speed / Performance Profile (Normal, Performance, Boost, Turbo)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Clock & Boost Mode",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = telemetry.cpuFreqMhz?.let { "${it} MHz" } ?: config.performanceProfile.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontFamily = JetBrainsMonoFamily
                    )
                }

                val profiles = PerformanceProfile.entries
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profiles.take(2).forEach { profile ->
                            ProfileChip(
                                profile = profile,
                                selected = config.performanceProfile == profile,
                                onClick = { onPerformanceProfileChange(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("perf_${profile.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profiles.drop(2).forEach { profile ->
                            ProfileChip(
                                profile = profile,
                                selected = config.performanceProfile == profile,
                                onClick = { onPerformanceProfileChange(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("perf_${profile.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Color Tone Selector (Normal, Warm, Vibrant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = HyperCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Display Color Tone",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorTone.entries.forEach { tone ->
                        val selected = config.colorTone == tone
                        val toneColor = when (tone) {
                            ColorTone.NORMAL -> HyperCyan
                            ColorTone.WARM -> AmberPulse
                            ColorTone.VIBRANT -> Color(0xFFF43F5E)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) toneColor.copy(alpha = 0.24f) else Color(0xFF1B2438))
                                .border(
                                    1.dp,
                                    if (selected) toneColor else Color.Transparent,
                                    RoundedCornerShape(11.dp)
                                )
                                .clickable { onColorToneChange(tone) }
                                .padding(vertical = 7.dp)
                                .testTag("tone_${tone.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tone.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) Color.White else Color(0xFF94A3B8),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Compact Telemetry + Quick Gaming Tools
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallMetricChip(
                    icon = Icons.Rounded.Memory,
                    value = "RAM ${(telemetry.ramUsageFraction * 100).toInt()}%",
                    tint = HyperCyan,
                    modifier = Modifier.weight(1f)
                )
                SmallMetricChip(
                    icon = Icons.Rounded.Thermostat,
                    value = String.format("%.1f°C", telemetry.batteryTempC),
                    tint = AmberPulse,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameActionIconChip(
                    label = "DND",
                    icon = Icons.Rounded.DoNotDisturbOn,
                    active = toolsState.isDndEnabled,
                    activeColor = TurboCrimson,
                    onClick = onToggleDnd,
                    modifier = Modifier.weight(1f)
                )
                GameActionIconChip(
                    label = "FPS HUD",
                    icon = Icons.Rounded.Speed,
                    active = isHudPinned,
                    activeColor = MintEmerald,
                    onClick = onToggleHud,
                    modifier = Modifier.weight(1f)
                )
                GameActionIconChip(
                    label = "Calc",
                    icon = Icons.Rounded.Calculate,
                    active = false,
                    activeColor = HyperCyan,
                    onClick = onOpenCalculator,
                    modifier = Modifier.weight(1f)
                )
                GameActionIconChip(
                    label = "Note",
                    icon = Icons.Rounded.EditNote,
                    active = false,
                    activeColor = MintEmerald,
                    onClick = onOpenNotes,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProfileChip(
    profile: PerformanceProfile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profileColor = when (profile) {
        PerformanceProfile.NORMAL -> MintEmerald
        PerformanceProfile.PERFORMANCE -> HyperCyan
        PerformanceProfile.BOOST -> AmberPulse
        PerformanceProfile.TURBO -> TurboCrimson
    }
    val bg by animateColorAsState(
        targetValue = if (selected) profileColor.copy(alpha = 0.26f) else Color(0xFF1B2438),
        label = "profile_bg"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                1.dp,
                if (selected) profileColor else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = if (selected) profileColor else Color(0xFF64748B),
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = profile.displayName,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else Color(0xFF94A3B8),
            maxLines = 1
        )
    }
}

@Composable
private fun SmallMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF131A2B))
            .padding(vertical = 6.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFE2E8F0)
        )
    }
}

@Composable
private fun GameActionIconChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else Color(0xFF131A2B))
            .border(
                1.dp,
                if (active) activeColor.copy(alpha = 0.7f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else Color(0xFF94A3B8),
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Color.White else Color(0xFF94A3B8),
            maxLines = 1
        )
    }
}
