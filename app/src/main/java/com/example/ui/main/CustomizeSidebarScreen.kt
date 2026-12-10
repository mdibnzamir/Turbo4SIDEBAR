package com.example.ui.main

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LaunchBehavior
import com.example.model.SidebarConfig
import com.example.model.SidebarSide
import com.example.model.SidebarVisualStyle
import com.example.ui.sidebar.SidebarEdgePill
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TurboCrimson

@Composable
fun CustomizeSidebarScreen(
    config: SidebarConfig,
    onSideChange: (SidebarSide) -> Unit,
    onStyleChange: (SidebarVisualStyle) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onHeightChange: (Float) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onYFractionChange: (Float) -> Unit,
    onLaunchBehaviorChange: (LaunchBehavior) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "Appearance & Trigger",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Fine-tune the Redmi Turbo 4 Pro edge pill & window behavior",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Edge Side Selector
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
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Screen Edge Anchor", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SideOptionCard(
                            label = "Left Edge",
                            icon = Icons.Rounded.AlignHorizontalLeft,
                            selected = config.side == SidebarSide.LEFT,
                            onClick = { onSideChange(SidebarSide.LEFT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("side_left_option")
                        )
                        SideOptionCard(
                            label = "Right Edge",
                            icon = Icons.Rounded.AlignHorizontalRight,
                            selected = config.side == SidebarSide.RIGHT,
                            onClick = { onSideChange(SidebarSide.RIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("side_right_option")
                        )
                    }
                }
            }
        }

        // Visual Theme Style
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
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("HyperOS Glass Style", style = MaterialTheme.typography.titleMedium)

                    SidebarVisualStyle.entries.forEach { style ->
                        val selected = config.visualStyle == style
                        val swatchColor = when (style) {
                            SidebarVisualStyle.HYPER_DARK -> HyperCyan
                            SidebarVisualStyle.FROST_LIGHT -> Color(0xFFE2E8F0)
                            SidebarVisualStyle.TURBO_CRIMSON -> TurboCrimson
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) HyperCyan else Color.Transparent,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { onStyleChange(style) }
                                .padding(12.dp)
                                .testTag("style_${style.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(style.displayName, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    style.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = HyperCyan
                                )
                            }
                        }
                    }
                }
            }
        }

        // Edge Handle Geometry Sliders + Live Preview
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
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Edge Pill Geometry", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Updates the floating handle in real time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 96.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A1120)),
                            contentAlignment = if (config.side == SidebarSide.RIGHT) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            SidebarEdgePill(config = config, isExpanded = false)
                        }
                    }

                    SliderRow(
                        label = "Opacity",
                        valueLabel = "${(config.handleOpacity * 100).toInt()}%",
                        value = config.handleOpacity,
                        range = 0.25f..1.0f,
                        onValueChange = onOpacityChange
                    )
                    SliderRow(
                        label = "Length",
                        valueLabel = "${config.handleHeightDp.toInt()} dp",
                        value = config.handleHeightDp,
                        range = 56f..124f,
                        onValueChange = onHeightChange
                    )
                    SliderRow(
                        label = "Thickness",
                        valueLabel = "${config.handleThicknessDp.toInt()} dp",
                        value = config.handleThicknessDp,
                        range = 3f..9f,
                        onValueChange = onThicknessChange
                    )
                    SliderRow(
                        label = "Vertical Position",
                        valueLabel = "${(config.handleYFraction * 100).toInt()}%",
                        value = config.handleYFraction,
                        range = 0.14f..0.82f,
                        onValueChange = onYFractionChange
                    )
                }
            }
        }

        // Launch Behavior & Haptics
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
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("AOSP Window Behavior", style = MaterialTheme.typography.titleMedium)

                    LaunchBehavior.entries.forEach { mode ->
                        val selected = config.launchBehavior == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) HyperCyan else Color.Transparent,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { onLaunchBehaviorChange(mode) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.displayName, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    mode.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = HyperCyan
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null,
                                tint = HyperCyan
                            )
                            Column {
                                Text("Haptic Detent", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Tactile tick on sidebar swipe",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = config.hapticFeedback,
                            onCheckedChange = onHapticChange,
                            modifier = Modifier.testTag("haptic_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SideOptionCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .border(
                1.dp,
                if (selected) HyperCyan else Color.Transparent,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) HyperCyan else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = HyperCyan,
                fontFamily = JetBrainsMonoFamily
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
