package com.example.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald

@Composable
fun AospGuideScreen(
    isFreeformEnabled: Boolean,
    onOpenDevSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "AOSP Port Architecture",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "How Redmi Turbo 4 Pro's HyperOS 2 sidebar works on any AOSP ROM",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Freeform Enablement Action Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (isFreeformEnabled) MintEmerald.copy(alpha = 0.6f) else HyperCyan.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperMode,
                            contentDescription = null,
                            tint = if (isFreeformEnabled) MintEmerald else HyperCyan
                        )
                        Column {
                            Text(
                                text = if (isFreeformEnabled) "AOSP Freeform Support: ENABLED" else "Enable True AOSP Floating Windows",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isFreeformEnabled) {
                                    "Your ROM allows third-party apps to open in resizable floating windows."
                                } else {
                                    "Stock AOSP keeps freeform windows hidden in Developer Options. Enable two toggles for full HyperOS popup windows:"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "1. Open Settings → System → Developer options",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "2. Turn ON \"Enable freeform windows\"",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "3. Turn ON \"Force activities to be resizable\"",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "4. Add the \"TurboSide\" Quick Settings Tile to your shade!",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Button(
                        onClick = onOpenDevSettings,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("open_dev_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Developer Settings", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            ArchitectureLayerCard(
                icon = Icons.Rounded.Layers,
                title = "1. HyperOS Edge Trigger → Standard Overlay",
                hyperOsSource = "HyperOS uses com.miui.securitycenter + private WindowManagerService edge gesture hooks.",
                aospAdaptation = "TurboSide uses a ForegroundService (specialUse) + WindowManager TYPE_APPLICATION_OVERLAY with ComposeView, giving identical swipe-in physics on Pixel, LineageOS, crDroid, and any AOSP device without root."
            )
        }

        item {
            ArchitectureLayerCard(
                icon = Icons.Rounded.PictureInPictureAlt,
                title = "2. MiuiFreeform → ActivityOptions Bounds",
                hyperOsSource = "Redmi Turbo 4 Pro calls MiuiMultiWindowManager & TaskOrganizer system APIs.",
                aospAdaptation = "TurboSide launches apps using ActivityOptions.setLaunchBounds() + WINDOWING_MODE_FREEFORM (5) and FLAG_ACTIVITY_LAUNCH_ADJACENT, automatically falling back to standard full-screen if the ROM blocks freeform."
            )
        }

        item {
            ArchitectureLayerCard(
                icon = Icons.Rounded.Widgets,
                title = "3. Built-In Floating Mini-Apps & Quick Tile",
                hyperOsSource = "HyperOS Sidebar bundles quick floating utilities and Game Turbo telemetry.",
                aospAdaptation = "Mini Calculator, Persistent Quick Notes, and the Live RAM/Thermal/Net HUD run directly inside draggable overlay windows, plus a Quick Settings Tile so it works everywhere."
            )
        }
    }
}

@Composable
private fun ArchitectureLayerCard(
    icon: ImageVector,
    title: String,
    hyperOsSource: String,
    aospAdaptation: String
) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(HyperCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = HyperCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(title, style = MaterialTheme.typography.titleMedium)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "HYPEROS / REDMI TURBO 4 PRO",
                        style = MaterialTheme.typography.labelSmall,
                        color = HyperCyan,
                        fontFamily = JetBrainsMonoFamily
                    )
                    Text(
                        text = hyperOsSource,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E231D).copy(alpha = 0.35f))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "UNIVERSAL AOSP IMPLEMENTATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintEmerald,
                        fontFamily = JetBrainsMonoFamily
                    )
                    Text(
                        text = aospAdaptation,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
