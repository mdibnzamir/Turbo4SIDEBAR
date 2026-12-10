package com.example.system

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import com.example.model.DeviceTelemetry
import com.example.model.PerformanceProfile
import com.example.model.SystemToolsState
import java.io.File
import kotlin.math.roundToInt

object SystemToolsHelper {

    private var lastRxBytes: Long = -1L
    private var lastTxBytes: Long = -1L
    private var lastTrafficTimeMs: Long = 0L

    fun readTelemetry(context: Context, currentMeasuredFps: Int = 0): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val nowMs = System.currentTimeMillis()
        val rx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val tx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        var downKbps = 0
        var upKbps = 0
        if (lastRxBytes >= 0L && lastTrafficTimeMs > 0L) {
            val dtSec = ((nowMs - lastTrafficTimeMs) / 1000f).coerceAtLeast(0.5f)
            downKbps = (((rx - lastRxBytes).coerceAtLeast(0L) / 1024f) / dtSec).toInt()
            upKbps = (((tx - lastTxBytes).coerceAtLeast(0L) / 1024f) / dtSec).toInt()
        }
        lastRxBytes = rx
        lastTxBytes = tx
        lastTrafficTimeMs = nowMs

        val (activeHz, supportedRates) = getDisplayRefreshInfo(context)
        val effectiveFps = if (currentMeasuredFps > 0) currentMeasuredFps else activeHz

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            batteryTempC = tempC,
            isCharging = isCharging,
            usedRamMb = usedMb,
            totalRamMb = totalMb,
            netDownKbps = downKbps,
            netUpKbps = upKbps,
            currentFps = effectiveFps,
            displayHz = activeHz,
            supportedRefreshRates = supportedRates,
            cpuFreqMhz = readCpuFreqMhz()
        )
    }

    fun getDisplayRefreshInfo(context: Context): Pair<Int, List<Int>> {
        return runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display: Display? = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                ?: @Suppress("DEPRECATION") (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
            if (display == null) return@runCatching 60 to listOf(30, 60, 90, 120)

            val activeHz = display.mode.refreshRate.roundToInt().coerceIn(30, 144)
            val hardwareRates = display.supportedModes
                .map { it.refreshRate.roundToInt() }
                .filter { it in 30..144 }
            val merged = (hardwareRates + listOf(30, 45, 60)).distinct().sorted()
            activeHz to merged
        }.getOrDefault(60 to listOf(30, 45, 60, 90, 120))
    }

    fun readCpuFreqMhz(): Int? {
        return runCatching {
            val file = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
            if (file.exists() && file.canRead()) {
                val khz = file.readText().trim().toLongOrNull() ?: return@runCatching null
                (khz / 1000L).toInt()
            } else {
                null
            }
        }.getOrNull()
    }

    fun applyRefreshRatePreference(context: Context, targetFps: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            val rate = targetFps.toFloat()
            Settings.System.putFloat(context.contentResolver, "peak_refresh_rate", rate)
            Settings.System.putFloat(context.contentResolver, "min_refresh_rate", rate.coerceAtMost(60f))
            true
        }.getOrDefault(false)
    }

    fun applyPerformanceProfile(profile: PerformanceProfile) {
        runCatching {
            when (profile) {
                PerformanceProfile.NORMAL -> {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT)
                }
                PerformanceProfile.PERFORMANCE -> {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_MORE_FAVORABLE)
                }
                PerformanceProfile.BOOST -> {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY)
                }
                PerformanceProfile.TURBO -> {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_DISPLAY)
                    Runtime.getRuntime().gc()
                }
            }
        }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun getForegroundPackageName(context: Context): String? {
        if (!hasUsageStatsPermission(context)) return null
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - 15_000L, now)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTime = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                if (isForegroundEvent && event.timeStamp >= latestTime) {
                    latestTime = event.timeStamp
                    latestPkg = event.packageName
                }
            }
            latestPkg
        }.getOrNull()
    }

    fun readSystemToolsState(context: Context, currentTorchState: Boolean): SystemToolsState {
        val hasFlash = findFlashCameraId(context) != null
        val canWrite = Settings.System.canWrite(context)
        val brightness = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            (raw / 255f).coerceIn(0.05f, 1f)
        }.getOrDefault(0.5f)

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volumeFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val hasDndAccess = nm.isNotificationPolicyAccessGranted
        val isDnd = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        return SystemToolsState(
            isFlashlightOn = currentTorchState,
            hasFlashlight = hasFlash,
            brightnessFraction = brightness,
            canWriteSettings = canWrite,
            volumeFraction = volumeFraction,
            isDndEnabled = isDnd,
            hasDndAccess = hasDndAccess
        )
    }

    fun findFlashCameraId(context: Context): String? {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return runCatching {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun setFlashlight(context: Context, enabled: Boolean): Boolean {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val camId = findFlashCameraId(context) ?: return false
        return runCatching {
            cm.setTorchMode(camId, enabled)
            true
        }.getOrDefault(false)
    }

    fun setBrightness(context: Context, fraction: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val value = (fraction.coerceIn(0.05f, 1f) * 255f).toInt()
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        }.getOrDefault(false)
    }

    fun setMediaVolume(context: Context, fraction: Float) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * maxVol).toInt()
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun toggleDnd(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return false
        val currentlyDnd = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        val nextFilter = if (currentlyDnd) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        }
        nm.setInterruptionFilter(nextFilter)
        return true
    }

    fun openDeveloperSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { runCatching { context.startActivity(fallback) } }
    }

    fun openWriteSettingsScreen(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openDndAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isSplitAccessibilityEnabled(context: Context): Boolean {
        if (com.example.service.TurboSideAccessibilityService.isConnected.value) return true
        val expectedComponent = "${context.packageName}/${com.example.service.TurboSideAccessibilityService::class.java.name}"
        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()
        return enabledServices.contains(expectedComponent, ignoreCase = true) ||
            enabledServices.contains(com.example.service.TurboSideAccessibilityService::class.java.simpleName, ignoreCase = true)
    }

    fun performHapticTick(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(14L)
                }
            }
        }
    }
}
