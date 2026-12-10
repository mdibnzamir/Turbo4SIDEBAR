package com.example.ui.main

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.LaunchBehavior
import com.example.system.FreeformLauncher
import com.example.system.SystemToolsHelper

private data class StudioNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurboSideApp(
    viewModel: MainViewModel,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val config by viewModel.config.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val toolsState by viewModel.toolsState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStates()
        if (Settings.canDrawOverlays(context)) {
            viewModel.toggleSidebarService(true)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemStates()
        if (!granted) {
            Toast.makeText(
                context,
                "Notification permission keeps the overlay service reliable on Android 13+",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val pinnedApps = remember(config.pinnedPackages, installedApps) {
        val map = installedApps.associateBy { it.packageName }
        config.pinnedPackages.mapNotNull { map[it] }
    }

    val tabs = listOf(
        StudioNavTab("Studio", Icons.Rounded.Home, Icons.Outlined.Home, "nav_studio"),
        StudioNavTab("Apps", Icons.Rounded.Apps, Icons.Outlined.Apps, "nav_apps"),
        StudioNavTab("Style", Icons.Rounded.Palette, Icons.Outlined.Palette, "nav_style"),
        StudioNavTab("AOSP", Icons.Rounded.DeveloperMode, Icons.Outlined.DeveloperMode, "nav_aosp")
    )

    val requestOverlay: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        overlayPermissionLauncher.launch(intent)
    }

    val requestNotification: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "TurboSide",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> HomeStudioScreen(
                        config = config,
                        pinnedApps = pinnedApps,
                        isServiceRunning = isServiceRunning,
                        permissions = permissions,
                        telemetry = telemetry,
                        toolsState = toolsState,
                        onToggleService = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.hasNotificationPermission) {
                                requestNotification()
                            }
                            viewModel.toggleSidebarService(enable)
                        },
                        onRequestOverlayPermission = requestOverlay,
                        onRequestNotificationPermission = requestNotification,
                        onRequestWriteSettings = { SystemToolsHelper.openWriteSettingsScreen(context) },
                        onRequestDndAccess = { SystemToolsHelper.openDndAccessSettings(context) },
                        onRequestAccessibility = { SystemToolsHelper.openAccessibilitySettings(context) },
                        onRequestUsageAccess = { SystemToolsHelper.openUsageAccessSettings(context) },
                        onOpenDevSettings = { SystemToolsHelper.openDeveloperSettings(context) },
                        onLaunchApp = { app ->
                            val result = FreeformLauncher.launchApp(context, app.packageName, config.launchBehavior)
                            if (result == FreeformLauncher.LaunchResult.LAUNCHED_STANDARD_NEEDS_SETUP) {
                                Toast.makeText(
                                    context,
                                    "Enable Auto Split-Screen Helper or Freeform Windows below so apps open in a small window instead of full screen.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        onNavigateToAppsTab = { selectedTab = 1 },
                        onToggleFlashlight = {
                            if (!viewModel.toggleFlashlight()) {
                                Toast.makeText(context, "Camera flashlight unavailable", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleDnd = {
                            if (!viewModel.toggleDnd()) {
                                SystemToolsHelper.openDndAccessSettings(context)
                            }
                        },
                        onToggleLaunchBehavior = {
                            val next = when (config.launchBehavior) {
                                LaunchBehavior.FREEFORM_FIRST -> LaunchBehavior.SPLIT_SCREEN
                                LaunchBehavior.SPLIT_SCREEN -> LaunchBehavior.STANDARD
                                LaunchBehavior.STANDARD -> LaunchBehavior.FREEFORM_FIRST
                            }
                            viewModel.setLaunchBehavior(next)
                        },
                        onBrightnessChange = { viewModel.setBrightness(it) },
                        onVolumeChange = { viewModel.setMediaVolume(it) },
                        onToggleBoost = { viewModel.toggleBoostLevel() },
                        onQuickNoteChange = { viewModel.setQuickNoteText(it) },
                        onToggleAutoGameMode = { viewModel.setAutoGameMode(it) },
                        onToggleForceGamePreview = { viewModel.setForceGameModePreview(it) },
                        onTargetFpsChange = { viewModel.setTargetFps(it) },
                        onColorToneChange = { viewModel.setColorTone(it) },
                        onPerformanceProfileChange = { viewModel.setPerformanceProfile(it) },
                        modifier = Modifier.weight(1f)
                    )

                    1 -> AppDockPickerScreen(
                        allApps = installedApps,
                        pinnedPackages = config.pinnedPackages,
                        gamePackages = config.gamePackages,
                        isLoading = isLoadingApps,
                        onTogglePin = { viewModel.togglePinnedPackage(it) },
                        onToggleGame = { viewModel.toggleGamePackage(it) },
                        onResetDefaults = { viewModel.resetDefaultPins() },
                        modifier = Modifier.weight(1f)
                    )

                    2 -> CustomizeSidebarScreen(
                        config = config,
                        onSideChange = { viewModel.setSide(it) },
                        onStyleChange = { viewModel.setVisualStyle(it) },
                        onOpacityChange = { viewModel.setHandleOpacity(it) },
                        onHeightChange = { viewModel.setHandleHeightDp(it) },
                        onThicknessChange = { viewModel.setHandleThicknessDp(it) },
                        onYFractionChange = { viewModel.setHandleYFraction(it) },
                        onLaunchBehaviorChange = { viewModel.setLaunchBehavior(it) },
                        onHapticChange = { viewModel.setHapticFeedback(it) },
                        modifier = Modifier.weight(1f)
                    )

                    3 -> AospGuideScreen(
                        isFreeformEnabled = permissions.isFreeformEnabledInAosp,
                        onOpenDevSettings = { SystemToolsHelper.openDeveloperSettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
