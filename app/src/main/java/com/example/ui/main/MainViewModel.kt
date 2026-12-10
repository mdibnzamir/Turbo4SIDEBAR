package com.example.ui.main

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.Choreographer
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SidebarPreferencesRepository
import com.example.model.ColorTone
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LaunchBehavior
import com.example.model.PerformanceProfile
import com.example.model.SidebarConfig
import com.example.model.SidebarSide
import com.example.model.SidebarVisualStyle
import com.example.model.SystemToolsState
import com.example.service.SidebarOverlayService
import com.example.system.AppRepository
import com.example.system.FreeformLauncher
import com.example.system.SystemToolsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class PermissionsSnapshot(
    val canDrawOverlays: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val canWriteSettings: Boolean = false,
    val hasDndAccess: Boolean = false,
    val isFreeformEnabledInAosp: Boolean = false,
    val isSplitAccessibilityEnabled: Boolean = false,
    val hasUsageStatsPermission: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefsRepo = SidebarPreferencesRepository(context)
    private val appRepo = AppRepository(context)

    val config: StateFlow<SidebarConfig> = prefsRepo.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SidebarConfig()
    )

    val isServiceRunning: StateFlow<Boolean> = SidebarOverlayService.isRunning

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    private val _toolsState = MutableStateFlow(SystemToolsState())
    val toolsState: StateFlow<SystemToolsState> = _toolsState.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionsSnapshot())
    val permissions: StateFlow<PermissionsSnapshot> = _permissions.asStateFlow()

    @Volatile
    private var latestMeasuredFps: Int = 0
    private var fpsFrameCount = 0
    private var fpsWindowStartNs = 0L

    private val fpsCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (fpsWindowStartNs == 0L) {
                fpsWindowStartNs = frameTimeNanos
                fpsFrameCount = 0
            } else {
                fpsFrameCount++
                val elapsedNs = frameTimeNanos - fpsWindowStartNs
                if (elapsedNs >= 500_000_000L) {
                    latestMeasuredFps = ((fpsFrameCount * 1_000_000_000.0) / elapsedNs)
                        .roundToInt()
                        .coerceIn(1, 144)
                    fpsWindowStartNs = frameTimeNanos
                    fpsFrameCount = 0
                }
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        loadApps()
        refreshSystemStates()
        startTelemetryPolling()
        Choreographer.getInstance().postFrameCallback(fpsCallback)
    }

    override fun onCleared() {
        super.onCleared()
        Choreographer.getInstance().removeFrameCallback(fpsCallback)
    }

    private fun loadApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val apps = appRepo.loadLaunchableApps()
            _installedApps.value = apps
            _isLoadingApps.value = false

            val current = config.value
            if (!current.hasCustomizedPins && current.pinnedPackages.isEmpty() && apps.isNotEmpty()) {
                val defaults = appRepo.pickDefaultPinnedPackages(apps)
                prefsRepo.setPinnedPackages(defaults, customized = false)
            }
            if (!current.hasInitializedGames && apps.isNotEmpty()) {
                val gameDefaults = appRepo.pickDefaultGamePackages(apps)
                prefsRepo.setGamePackages(gameDefaults, initialized = true)
            }
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            while (true) {
                _telemetry.value = SystemToolsHelper.readTelemetry(context, latestMeasuredFps)
                delay(1200L)
            }
        }
    }

    fun refreshSystemStates() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _permissions.value = readPermissionsSnapshot()
            _toolsState.value = SystemToolsHelper.readSystemToolsState(context, _torchOn.value)
        }
    }

    private fun readPermissionsSnapshot(): PermissionsSnapshot {
        val overlay = Settings.canDrawOverlays(context)
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val writeSettings = Settings.System.canWrite(context)
        val tools = SystemToolsHelper.readSystemToolsState(context, _torchOn.value)
        val freeform = FreeformLauncher.isFreeformSupportEnabled(context)
        val splitAccessibility = SystemToolsHelper.isSplitAccessibilityEnabled(context)
        val usageStats = SystemToolsHelper.hasUsageStatsPermission(context)

        return PermissionsSnapshot(
            canDrawOverlays = overlay,
            hasNotificationPermission = notif,
            canWriteSettings = writeSettings,
            hasDndAccess = tools.hasDndAccess,
            isFreeformEnabledInAosp = freeform,
            isSplitAccessibilityEnabled = splitAccessibility,
            hasUsageStatsPermission = usageStats
        )
    }

    fun toggleSidebarService(enable: Boolean) {
        viewModelScope.launch {
            if (enable) {
                if (Settings.canDrawOverlays(context)) {
                    prefsRepo.setEnabled(true)
                    SidebarOverlayService.start(context)
                }
            } else {
                prefsRepo.setEnabled(false)
                SidebarOverlayService.stop(context)
            }
        }
    }

    fun setSide(side: SidebarSide) {
        viewModelScope.launch { prefsRepo.setSide(side) }
    }

    fun setHandleYFraction(fraction: Float) {
        viewModelScope.launch { prefsRepo.setHandleYFraction(fraction) }
    }

    fun setHandleOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setHandleOpacity(opacity) }
    }

    fun setHandleHeightDp(heightDp: Float) {
        viewModelScope.launch { prefsRepo.setHandleHeightDp(heightDp) }
    }

    fun setHandleThicknessDp(thicknessDp: Float) {
        viewModelScope.launch { prefsRepo.setHandleThicknessDp(thicknessDp) }
    }

    fun setVisualStyle(style: SidebarVisualStyle) {
        viewModelScope.launch { prefsRepo.setVisualStyle(style) }
    }

    fun setLaunchBehavior(behavior: LaunchBehavior) {
        viewModelScope.launch { prefsRepo.setLaunchBehavior(behavior) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticFeedback(enabled) }
    }

    fun togglePinnedPackage(packageName: String) {
        viewModelScope.launch {
            val current = config.value.pinnedPackages.toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else if (current.size < 12) {
                current.add(packageName)
            }
            prefsRepo.setPinnedPackages(current, customized = true)
        }
    }

    fun resetDefaultPins() {
        viewModelScope.launch {
            val defaults = appRepo.pickDefaultPinnedPackages(_installedApps.value)
            prefsRepo.setPinnedPackages(defaults, customized = false)
        }
    }

    fun setQuickNoteText(text: String) {
        viewModelScope.launch { prefsRepo.setQuickNoteText(text) }
    }

    fun toggleBoostLevel() {
        viewModelScope.launch {
            val next = if (config.value.boostLevel > 0) PerformanceProfile.NORMAL else PerformanceProfile.TURBO
            SystemToolsHelper.applyPerformanceProfile(next)
            prefsRepo.setPerformanceProfile(next)
        }
    }

    fun setAutoGameMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoGameMode(enabled) }
    }

    fun setForceGameModePreview(forced: Boolean) {
        viewModelScope.launch { prefsRepo.setForceGameModePreview(forced) }
    }

    fun toggleGamePackage(packageName: String) {
        viewModelScope.launch {
            val current = config.value.gamePackages.toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefsRepo.setGamePackages(current, initialized = true)
        }
    }

    fun setTargetFps(fps: Int) {
        viewModelScope.launch {
            prefsRepo.setTargetFps(fps)
            SystemToolsHelper.applyRefreshRatePreference(context, fps)
        }
    }

    fun setColorTone(tone: ColorTone) {
        viewModelScope.launch { prefsRepo.setColorTone(tone) }
    }

    fun setPerformanceProfile(profile: PerformanceProfile) {
        viewModelScope.launch {
            SystemToolsHelper.applyPerformanceProfile(profile)
            prefsRepo.setPerformanceProfile(profile)
        }
    }

    fun toggleFlashlight(): Boolean {
        val next = !_torchOn.value
        val ok = SystemToolsHelper.setFlashlight(context, next)
        if (ok) {
            _torchOn.value = next
            _toolsState.value = _toolsState.value.copy(isFlashlightOn = next)
        }
        return ok
    }

    fun setBrightness(fraction: Float) {
        if (SystemToolsHelper.setBrightness(context, fraction)) {
            _toolsState.value = _toolsState.value.copy(brightnessFraction = fraction)
        }
    }

    fun setMediaVolume(fraction: Float) {
        SystemToolsHelper.setMediaVolume(context, fraction)
        _toolsState.value = _toolsState.value.copy(volumeFraction = fraction)
    }

    fun toggleDnd(): Boolean {
        val ok = SystemToolsHelper.toggleDnd(context)
        if (ok) refreshSystemStates()
        return ok
    }
}
