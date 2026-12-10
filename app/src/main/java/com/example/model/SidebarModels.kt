package com.example.model

import androidx.compose.ui.graphics.ImageBitmap

enum class SidebarSide {
    LEFT,
    RIGHT
}

enum class SidebarVisualStyle(val displayName: String, val subtitle: String) {
    HYPER_DARK("HyperOS Dark", "Obsidian frosted glass & cyan glow"),
    FROST_LIGHT("HyperOS Frost", "Crisp translucent pearl glass"),
    TURBO_CRIMSON("Turbo Edition", "Redmi Turbo crimson performance accent")
}

enum class LaunchBehavior(val displayName: String, val description: String) {
    FREEFORM_FIRST("Small Floating Window", "Opens apps in a compact floating popup (auto-uses split screen if AOSP freeform is off)"),
    SPLIT_SCREEN("Small Split Screen", "Splits the screen automatically and opens the app in the compact half window"),
    STANDARD("Full Screen", "Launches apps directly in standard full-screen mode")
}

enum class ColorTone(val displayName: String) {
    NORMAL("Normal"),
    WARM("Warm"),
    VIBRANT("Vibrant")
}

enum class PerformanceProfile(val displayName: String, val badge: String) {
    NORMAL("Normal", "BALANCED"),
    PERFORMANCE("Performance", "HIGH"),
    BOOST("Boost", "MAX HZ"),
    TURBO("Turbo", "EXTREME")
}

enum class SidebarPanelTab {
    APPS,
    TOOLS,
    TURBO
}

data class SidebarConfig(
    val isEnabled: Boolean = false,
    val side: SidebarSide = SidebarSide.RIGHT,
    val handleYFraction: Float = 0.35f,
    val handleOpacity: Float = 0.80f,
    val handleHeightDp: Float = 86f,
    val handleThicknessDp: Float = 5f,
    val visualStyle: SidebarVisualStyle = SidebarVisualStyle.HYPER_DARK,
    val launchBehavior: LaunchBehavior = LaunchBehavior.FREEFORM_FIRST,
    val hapticFeedback: Boolean = true,
    val showTelemetryInPanel: Boolean = true,
    val pinnedPackages: List<String> = emptyList(),
    val hasCustomizedPins: Boolean = false,
    val quickNoteText: String = "",
    val boostLevel: Int = 0,
    // Game Mode settings
    val autoGameMode: Boolean = true,
    val forceGameModePreview: Boolean = false,
    val gamePackages: List<String> = emptyList(),
    val hasInitializedGames: Boolean = false,
    val targetFps: Int = 60,
    val colorTone: ColorTone = ColorTone.NORMAL,
    val performanceProfile: PerformanceProfile = PerformanceProfile.NORMAL
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isSystemApp: Boolean,
    val isGameApp: Boolean = false
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val usedRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val netDownKbps: Int = 0,
    val netUpKbps: Int = 0,
    val currentFps: Int = 60,
    val displayHz: Int = 60,
    val supportedRefreshRates: List<Int> = listOf(60, 90, 120),
    val cpuFreqMhz: Int? = null
) {
    val ramUsageFraction: Float
        get() = if (totalRamMb > 0L) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
}

data class SystemToolsState(
    val isFlashlightOn: Boolean = false,
    val hasFlashlight: Boolean = false,
    val brightnessFraction: Float = 0.5f,
    val canWriteSettings: Boolean = false,
    val volumeFraction: Float = 0.5f,
    val isDndEnabled: Boolean = false,
    val hasDndAccess: Boolean = false
)
