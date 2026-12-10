package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.R
import com.example.data.SidebarPreferencesRepository
import com.example.model.ColorTone
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LaunchBehavior
import com.example.model.PerformanceProfile
import com.example.model.SidebarConfig
import com.example.model.SidebarSide
import com.example.model.SystemToolsState
import com.example.system.AppRepository
import com.example.system.FreeformLauncher
import com.example.system.SystemToolsHelper
import com.example.ui.sidebar.ColorToneOverlayFilter
import com.example.ui.sidebar.FloatingCalculatorWindow
import com.example.ui.sidebar.FloatingQuickNotesWindow
import com.example.ui.sidebar.FloatingTelemetryHudPill
import com.example.ui.sidebar.GameModeSidebarPanel
import com.example.ui.sidebar.HyperOsSidebarPanel
import com.example.ui.sidebar.SidebarEdgePill
import com.example.ui.theme.TurboSideTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class SidebarOverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "turboside_overlay_channel"
        private const val NOTIFICATION_ID = 4001
        private const val ACTION_STOP = "com.example.service.ACTION_STOP_SIDEBAR"

        val isRunning = MutableStateFlow(false)

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, SidebarOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SidebarOverlayService::class.java))
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var prefsRepo: SidebarPreferencesRepository
    private lateinit var appRepo: AppRepository

    private var lifecycleOwner: OverlayLifecycleOwner? = null

    private val configState = MutableStateFlow(SidebarConfig())
    private val installedAppsState = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isPanelExpanded = MutableStateFlow(false)
    private val isCalculatorOpen = MutableStateFlow(false)
    private val isNotesOpen = MutableStateFlow(false)
    private val isHudOpen = MutableStateFlow(false)
    private val telemetryState = MutableStateFlow(DeviceTelemetry())
    private val torchEnabledState = MutableStateFlow(false)
    private val toolsState = MutableStateFlow(SystemToolsState())

    private val isAutoGameDetected = MutableStateFlow(false)
    private val activeGameLabelState = MutableStateFlow<String?>(null)
    private val measuredFpsState = MutableStateFlow(0)

    private var handleView: ComposeView? = null
    private var handleParams: WindowManager.LayoutParams? = null

    private var panelView: ComposeView? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var calcView: ComposeView? = null
    private var calcParams: WindowManager.LayoutParams? = null

    private var notesView: ComposeView? = null
    private var notesParams: WindowManager.LayoutParams? = null

    private var hudView: ComposeView? = null
    private var hudParams: WindowManager.LayoutParams? = null

    private var colorFilterView: ComposeView? = null
    private var colorFilterParams: WindowManager.LayoutParams? = null

    private var telemetryJob: Job? = null
    private var gameWatcherJob: Job? = null
    private var torchCallback: CameraManager.TorchCallback? = null

    private var fpsFrameCount = 0
    private var fpsWindowStartNs = 0L
    private var isFpsCallbackRegistered = false

    private val fpsCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (fpsWindowStartNs == 0L) {
                fpsWindowStartNs = frameTimeNanos
                fpsFrameCount = 0
            } else {
                fpsFrameCount++
                val elapsedNs = frameTimeNanos - fpsWindowStartNs
                if (elapsedNs >= 500_000_000L) {
                    val fps = ((fpsFrameCount * 1_000_000_000.0) / elapsedNs).roundToInt().coerceIn(1, 144)
                    measuredFpsState.value = fps
                    fpsWindowStartNs = frameTimeNanos
                    fpsFrameCount = 0
                }
            }
            if (isFpsCallbackRegistered) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        isRunning.value = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefsRepo = SidebarPreferencesRepository(applicationContext)
        appRepo = AppRepository(applicationContext)

        lifecycleOwner = OverlayLifecycleOwner().apply { onCreate() }

        createNotificationChannel()
        startAsForeground()
        registerTorchListener()

        serviceScope.launch {
            val apps = appRepo.loadLaunchableApps()
            installedAppsState.value = apps
            val cfg = configState.value
            if (!cfg.hasInitializedGames && apps.isNotEmpty()) {
                val gameDefaults = appRepo.pickDefaultGamePackages(apps)
                prefsRepo.setGamePackages(gameDefaults, initialized = true)
            }
        }

        serviceScope.launch {
            prefsRepo.configFlow.collectLatest { cfg ->
                configState.value = cfg
                if (!cfg.hasCustomizedPins && cfg.pinnedPackages.isEmpty() && installedAppsState.value.isNotEmpty()) {
                    val defaults = appRepo.pickDefaultPinnedPackages(installedAppsState.value)
                    prefsRepo.setPinnedPackages(defaults, customized = false)
                }
                if (!cfg.hasInitializedGames && installedAppsState.value.isNotEmpty()) {
                    val gameDefaults = appRepo.pickDefaultGamePackages(installedAppsState.value)
                    prefsRepo.setGamePackages(gameDefaults, initialized = true)
                }
                updateHandleLayoutFromConfig(cfg)
                updateColorToneOverlay(cfg)
                SystemToolsHelper.applyPerformanceProfile(cfg.performanceProfile)
            }
        }

        serviceScope.launch {
            isPanelExpanded.collectLatest { expanded ->
                if (expanded) showPanelOverlay() else hidePanelOverlay()
                refreshTelemetryLoop()
            }
        }

        serviceScope.launch {
            isCalculatorOpen.collectLatest { open ->
                if (open) showCalculatorOverlay() else removeOverlayView(calcView).also { calcView = null }
            }
        }

        serviceScope.launch {
            isNotesOpen.collectLatest { open ->
                if (open) showNotesOverlay() else removeOverlayView(notesView).also { notesView = null }
            }
        }

        serviceScope.launch {
            isHudOpen.collectLatest { open ->
                if (open) showHudOverlay() else removeOverlayView(hudView).also { hudView = null }
                refreshTelemetryLoop()
            }
        }

        startForegroundGameWatcher()
        showHandleOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            serviceScope.launch { prefsRepo.setEnabled(false) }
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning.value = false
        telemetryJob?.cancel()
        gameWatcherJob?.cancel()
        stopFpsCallback()
        unregisterTorchListener()
        removeOverlayView(handleView)
        removeOverlayView(panelView)
        removeOverlayView(calcView)
        removeOverlayView(notesView)
        removeOverlayView(hudView)
        removeOverlayView(colorFilterView)
        handleView = null
        panelView = null
        calcView = null
        notesView = null
        hudView = null
        colorFilterView = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        serviceScope.cancel()
    }

    private fun screenDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = windowManager.currentWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val dm = resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun showHandleOverlay() {
        if (handleView != null) return
        val (_, screenH) = screenDimensions()
        val cfg = configState.value
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (cfg.side == SidebarSide.RIGHT) Gravity.END else Gravity.START) or Gravity.TOP
            x = 0
            y = (screenH * cfg.handleYFraction).roundToInt()
        }

        val view = ComposeView(this).apply {
            lifecycleOwner?.attachToView(this)
            setContent {
                TurboSideTheme {
                    val config by configState.collectAsStateWithLifecycle()
                    val expanded by isPanelExpanded.collectAsStateWithLifecycle()
                    val autoGame by isAutoGameDetected.collectAsStateWithLifecycle()
                    val isGameActive = config.forceGameModePreview || (config.autoGameMode && autoGame)
                    SidebarEdgePill(
                        config = config,
                        isExpanded = expanded,
                        isGameModeActive = isGameActive,
                        modifier = Modifier
                            .pointerInput(config.side, config.hapticFeedback) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startX = down.position.x
                                    val startY = down.position.y
                                    var lastY = startY
                                    var openedBySlide = false
                                    var draggingVertically = false

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                        if (!change.pressed) {
                                            if (draggingVertically) {
                                                val lp = handleParams
                                                if (lp != null) {
                                                    val (_, h) = screenDimensions()
                                                    val fraction = (lp.y.toFloat() / h.coerceAtLeast(1))
                                                        .coerceIn(0.12f, 0.85f)
                                                    serviceScope.launch { prefsRepo.setHandleYFraction(fraction) }
                                                }
                                            }
                                            break
                                        }

                                        val dx = change.position.x - startX
                                        val dy = change.position.y - startY
                                        val inwardDelta = if (config.side == SidebarSide.RIGHT) -dx else dx

                                        if (!openedBySlide && !draggingVertically &&
                                            inwardDelta > 14f &&
                                            kotlin.math.abs(dx) >= kotlin.math.abs(dy) * 0.65f
                                        ) {
                                            change.consume()
                                            openedBySlide = true
                                            if (config.hapticFeedback) {
                                                SystemToolsHelper.performHapticTick(this@SidebarOverlayService)
                                            }
                                            isPanelExpanded.value = !isPanelExpanded.value
                                            break
                                        } else if (!openedBySlide && (draggingVertically || kotlin.math.abs(dy) > 22f)) {
                                            draggingVertically = true
                                            val dyStep = change.position.y - lastY
                                            lastY = change.position.y
                                            change.consume()
                                            val lp = handleParams ?: continue
                                            val (_, h) = screenDimensions()
                                            val minY = (h * 0.12f).roundToInt()
                                            val maxY = (h * 0.85f).roundToInt()
                                            lp.y = (lp.y + dyStep.roundToInt()).coerceIn(minY, maxY)
                                            if (this@apply.isAttachedToWindow) {
                                                runCatching { windowManager.updateViewLayout(this@apply, lp) }
                                            }
                                        }
                                    }
                                }
                            }
                    )
                }
            }
        }

        handleParams = params
        handleView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun updateHandleLayoutFromConfig(cfg: SidebarConfig) {
        val view = handleView ?: return
        if (!view.isAttachedToWindow) return
        val lp = handleParams ?: return
        val (_, screenH) = screenDimensions()
        lp.gravity = (if (cfg.side == SidebarSide.RIGHT) Gravity.END else Gravity.START) or Gravity.TOP
        lp.y = (screenH * cfg.handleYFraction).roundToInt()
        runCatching { windowManager.updateViewLayout(view, lp) }
    }

    private fun showPanelOverlay() {
        if (panelView != null) return
        toolsState.value = SystemToolsHelper.readSystemToolsState(this, torchEnabledState.value)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        val view = ComposeView(this).apply {
            lifecycleOwner?.attachToView(this)
            setContent {
                TurboSideTheme {
                    val config by configState.collectAsStateWithLifecycle()
                    val allApps by installedAppsState.collectAsStateWithLifecycle()
                    val telemetry by telemetryState.collectAsStateWithLifecycle()
                    val tools by toolsState.collectAsStateWithLifecycle()
                    val hudPinned by isHudOpen.collectAsStateWithLifecycle()
                    val autoGame by isAutoGameDetected.collectAsStateWithLifecycle()
                    val activeGameLabel by activeGameLabelState.collectAsStateWithLifecycle()

                    var visible by remember { mutableStateOf(false) }
                    var forceStandardPeek by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { visible = true }

                    val showGameMode = (config.forceGameModePreview || (config.autoGameMode && autoGame)) && !forceStandardPeek

                    val pinnedApps = remember(config.pinnedPackages, allApps) {
                        val map = allApps.associateBy { it.packageName }
                        config.pinnedPackages.mapNotNull { map[it] }
                    }

                    val alignment = if (config.side == SidebarSide.RIGHT) {
                        Alignment.CenterEnd
                    } else {
                        Alignment.CenterStart
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                isPanelExpanded.value = false
                            }
                            .padding(horizontal = 12.dp, vertical = 24.dp),
                        contentAlignment = alignment
                    ) {
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn() + slideInHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                initialOffsetX = { fullWidth ->
                                    if (config.side == SidebarSide.RIGHT) fullWidth else -fullWidth
                                }
                            ),
                            exit = fadeOut() + slideOutHorizontally(
                                targetOffsetX = { fullWidth ->
                                    if (config.side == SidebarSide.RIGHT) fullWidth else -fullWidth
                                }
                            )
                        ) {
                            if (showGameMode) {
                                GameModeSidebarPanel(
                                    config = config,
                                    activeGameLabel = activeGameLabel,
                                    telemetry = telemetry,
                                    toolsState = tools,
                                    isHudPinned = hudPinned,
                                    onClose = { isPanelExpanded.value = false },
                                    onSwitchToNormalView = { forceStandardPeek = true },
                                    onTargetFpsChange = { fps ->
                                        serviceScope.launch {
                                            prefsRepo.setTargetFps(fps)
                                            SystemToolsHelper.applyRefreshRatePreference(
                                                this@SidebarOverlayService,
                                                fps
                                            )
                                            updateOverlayRefreshRates(fps)
                                        }
                                    },
                                    onColorToneChange = { tone ->
                                        serviceScope.launch { prefsRepo.setColorTone(tone) }
                                    },
                                    onPerformanceProfileChange = { profile ->
                                        if (config.hapticFeedback) {
                                            SystemToolsHelper.performHapticTick(this@SidebarOverlayService)
                                        }
                                        serviceScope.launch { prefsRepo.setPerformanceProfile(profile) }
                                    },
                                    onToggleDnd = {
                                        if (SystemToolsHelper.toggleDnd(this@SidebarOverlayService)) {
                                            toolsState.value = SystemToolsHelper.readSystemToolsState(
                                                this@SidebarOverlayService,
                                                torchEnabledState.value
                                            )
                                        } else {
                                            isPanelExpanded.value = false
                                            SystemToolsHelper.openDndAccessSettings(this@SidebarOverlayService)
                                        }
                                    },
                                    onToggleHud = { isHudOpen.value = !isHudOpen.value },
                                    onOpenCalculator = {
                                        isPanelExpanded.value = false
                                        isCalculatorOpen.value = true
                                    },
                                    onOpenNotes = {
                                        isPanelExpanded.value = false
                                        isNotesOpen.value = true
                                    }
                                )
                            } else {
                                HyperOsSidebarPanel(
                                    config = config,
                                    pinnedApps = pinnedApps,
                                    telemetry = telemetry,
                                    toolsState = tools,
                                    isHudPinned = hudPinned,
                                    onClose = { isPanelExpanded.value = false },
                                    onLaunchApp = { app ->
                                        isPanelExpanded.value = false
                                        val result = FreeformLauncher.launchApp(
                                            context = this@SidebarOverlayService,
                                            packageName = app.packageName,
                                            behavior = config.launchBehavior
                                        )
                                        when (result) {
                                            FreeformLauncher.LaunchResult.APP_NOT_FOUND -> {
                                                Toast.makeText(
                                                    this@SidebarOverlayService,
                                                    "Unable to open ${app.label}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            FreeformLauncher.LaunchResult.LAUNCHED_STANDARD_NEEDS_SETUP -> {
                                                Toast.makeText(
                                                    this@SidebarOverlayService,
                                                    "For small split/floating windows on this ROM, enable TurboSide Split-Screen Helper or Freeform in Studio.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                            else -> Unit
                                        }
                                    },
                                    onOpenEditPins = {
                                        isPanelExpanded.value = false
                                        val intent = Intent(this@SidebarOverlayService, MainActivity::class.java).apply {
                                            putExtra(MainActivity.EXTRA_START_TAB, 1)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                        }
                                        startActivity(intent)
                                    },
                                    onOpenCalculator = {
                                        isPanelExpanded.value = false
                                        isCalculatorOpen.value = true
                                    },
                                    onOpenNotes = {
                                        isPanelExpanded.value = false
                                        isNotesOpen.value = true
                                    },
                                    onToggleFlashlight = {
                                        val next = !torchEnabledState.value
                                        val ok = SystemToolsHelper.setFlashlight(this@SidebarOverlayService, next)
                                        if (ok) {
                                            torchEnabledState.value = next
                                            toolsState.value = toolsState.value.copy(isFlashlightOn = next)
                                        } else {
                                            Toast.makeText(
                                                this@SidebarOverlayService,
                                                "Camera flashlight unavailable",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onToggleDnd = {
                                        if (SystemToolsHelper.toggleDnd(this@SidebarOverlayService)) {
                                            toolsState.value = SystemToolsHelper.readSystemToolsState(
                                                this@SidebarOverlayService,
                                                torchEnabledState.value
                                            )
                                        } else {
                                            isPanelExpanded.value = false
                                            SystemToolsHelper.openDndAccessSettings(this@SidebarOverlayService)
                                        }
                                    },
                                    onToggleLaunchBehavior = {
                                        val next = when (config.launchBehavior) {
                                            LaunchBehavior.FREEFORM_FIRST -> LaunchBehavior.SPLIT_SCREEN
                                            LaunchBehavior.SPLIT_SCREEN -> LaunchBehavior.STANDARD
                                            LaunchBehavior.STANDARD -> LaunchBehavior.FREEFORM_FIRST
                                        }
                                        serviceScope.launch { prefsRepo.setLaunchBehavior(next) }
                                    },
                                    onToggleHud = {
                                        isHudOpen.value = !isHudOpen.value
                                    },
                                    onBrightnessChange = { fraction ->
                                        if (SystemToolsHelper.setBrightness(this@SidebarOverlayService, fraction)) {
                                            toolsState.value = toolsState.value.copy(brightnessFraction = fraction)
                                        }
                                    },
                                    onRequestWriteSettings = {
                                        isPanelExpanded.value = false
                                        SystemToolsHelper.openWriteSettingsScreen(this@SidebarOverlayService)
                                    },
                                    onVolumeChange = { fraction ->
                                        SystemToolsHelper.setMediaVolume(this@SidebarOverlayService, fraction)
                                        toolsState.value = toolsState.value.copy(volumeFraction = fraction)
                                    },
                                    onToggleBoost = {
                                        val next = if (config.boostLevel > 0) PerformanceProfile.NORMAL else PerformanceProfile.TURBO
                                        if (config.hapticFeedback) {
                                            SystemToolsHelper.performHapticTick(this@SidebarOverlayService)
                                        }
                                        serviceScope.launch { prefsRepo.setPerformanceProfile(next) }
                                    },
                                    onOpenDevSettings = {
                                        isPanelExpanded.value = false
                                        SystemToolsHelper.openDeveloperSettings(this@SidebarOverlayService)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        params.preferredRefreshRate = configState.value.targetFps.toFloat()
        panelParams = params
        panelView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun hidePanelOverlay() {
        removeOverlayView(panelView)
        panelView = null
        panelParams = null
    }

    private fun showCalculatorOverlay() {
        if (calcView != null) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 220
        }

        val view = ComposeView(this).apply {
            lifecycleOwner?.attachToView(this)
            setContent {
                TurboSideTheme {
                    FloatingCalculatorWindow(
                        onDrag = { dx, dy ->
                            val lp = calcParams ?: return@FloatingCalculatorWindow
                            lp.x += dx.roundToInt()
                            lp.y += dy.roundToInt()
                            runCatching { windowManager.updateViewLayout(this@apply, lp) }
                        },
                        onClose = { isCalculatorOpen.value = false }
                    )
                }
            }
        }
        calcParams = params
        calcView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun showNotesOverlay() {
        if (notesView != null) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 64
            y = 260
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        val view = ComposeView(this).apply {
            lifecycleOwner?.attachToView(this)
            setContent {
                TurboSideTheme {
                    val config by configState.collectAsStateWithLifecycle()
                    FloatingQuickNotesWindow(
                        initialText = config.quickNoteText,
                        onTextChange = { text ->
                            serviceScope.launch { prefsRepo.setQuickNoteText(text) }
                        },
                        onDrag = { dx, dy ->
                            val lp = notesParams ?: return@FloatingQuickNotesWindow
                            lp.x += dx.roundToInt()
                            lp.y += dy.roundToInt()
                            runCatching { windowManager.updateViewLayout(this@apply, lp) }
                        },
                        onClose = { isNotesOpen.value = false }
                    )
                }
            }
        }
        notesParams = params
        notesView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun showHudOverlay() {
        if (hudView != null) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 110
        }

        val view = ComposeView(this).apply {
            lifecycleOwner?.attachToView(this)
            setContent {
                TurboSideTheme {
                    val telemetry by telemetryState.collectAsStateWithLifecycle()
                    FloatingTelemetryHudPill(
                        telemetry = telemetry,
                        onDrag = { dx, dy ->
                            val lp = hudParams ?: return@FloatingTelemetryHudPill
                            lp.x += dx.roundToInt()
                            lp.y += dy.roundToInt()
                            runCatching { windowManager.updateViewLayout(this@apply, lp) }
                        },
                        onClose = { isHudOpen.value = false }
                    )
                }
            }
        }
        hudParams = params
        hudView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun removeOverlayView(view: ComposeView?) {
        if (view != null) {
            runCatching { view.disposeComposition() }
            if (view.isAttachedToWindow) {
                runCatching { windowManager.removeViewImmediate(view) }
            }
        }
    }

    private fun refreshTelemetryLoop() {
        val shouldPoll = isPanelExpanded.value || isHudOpen.value
        if (!shouldPoll) {
            telemetryJob?.cancel()
            telemetryJob = null
            stopFpsCallback()
            return
        }
        startFpsCallback()
        if (telemetryJob?.isActive == true) return
        telemetryJob = serviceScope.launch {
            while (true) {
                telemetryState.value = withContext(Dispatchers.IO) {
                    SystemToolsHelper.readTelemetry(
                        this@SidebarOverlayService,
                        currentMeasuredFps = measuredFpsState.value
                    )
                }
                delay(1200L)
            }
        }
    }

    private fun startFpsCallback() {
        if (isFpsCallbackRegistered) return
        isFpsCallbackRegistered = true
        fpsWindowStartNs = 0L
        fpsFrameCount = 0
        Choreographer.getInstance().postFrameCallback(fpsCallback)
    }

    private fun stopFpsCallback() {
        if (!isFpsCallbackRegistered) return
        isFpsCallbackRegistered = false
        Choreographer.getInstance().removeFrameCallback(fpsCallback)
    }

    private fun startForegroundGameWatcher() {
        gameWatcherJob?.cancel()
        gameWatcherJob = serviceScope.launch {
            while (true) {
                val cfg = configState.value
                if (cfg.autoGameMode && SystemToolsHelper.hasUsageStatsPermission(this@SidebarOverlayService)) {
                    val fgPkg = withContext(Dispatchers.IO) {
                        SystemToolsHelper.getForegroundPackageName(this@SidebarOverlayService)
                    }
                    if (!fgPkg.isNullOrBlank() && fgPkg != packageName) {
                        val appMatch = installedAppsState.value.firstOrNull { it.packageName == fgPkg }
                        val isGame = cfg.gamePackages.contains(fgPkg) || (appMatch?.isGameApp == true)
                        isAutoGameDetected.value = isGame
                        activeGameLabelState.value = if (isGame) (appMatch?.label ?: fgPkg) else null
                    }
                } else {
                    isAutoGameDetected.value = false
                    activeGameLabelState.value = null
                }
                delay(1500L)
            }
        }
    }

    private fun updateColorToneOverlay(cfg: SidebarConfig) {
        if (cfg.colorTone == ColorTone.NORMAL) {
            removeOverlayView(colorFilterView)
            colorFilterView = null
            colorFilterParams = null
            return
        }
        if (colorFilterView == null) {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                preferredRefreshRate = cfg.targetFps.toFloat()
            }
            val view = ComposeView(this).apply {
                lifecycleOwner?.attachToView(this)
                setContent {
                    val latestCfg by configState.collectAsStateWithLifecycle()
                    ColorToneOverlayFilter(colorTone = latestCfg.colorTone)
                }
            }
            colorFilterParams = params
            colorFilterView = view
            runCatching { windowManager.addView(view, params) }
        }
    }

    private fun updateOverlayRefreshRates(fps: Int) {
        val rate = fps.toFloat()
        handleView?.let { v ->
            handleParams?.let { lp ->
                lp.preferredRefreshRate = rate
                if (v.isAttachedToWindow) runCatching { windowManager.updateViewLayout(v, lp) }
            }
        }
        panelView?.let { v ->
            panelParams?.let { lp ->
                lp.preferredRefreshRate = rate
                if (v.isAttachedToWindow) runCatching { windowManager.updateViewLayout(v, lp) }
            }
        }
        colorFilterView?.let { v ->
            colorFilterParams?.let { lp ->
                lp.preferredRefreshRate = rate
                if (v.isAttachedToWindow) runCatching { windowManager.updateViewLayout(v, lp) }
            }
        }
    }

    private fun registerTorchListener() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                torchEnabledState.value = enabled
                toolsState.value = toolsState.value.copy(isFlashlightOn = enabled)
            }
        }
        torchCallback = cb
        runCatching { cm.registerTorchCallback(cb, null) }
    }

    private fun unregisterTorchListener() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val cb = torchCallback ?: return
        runCatching { cm.unregisterTorchCallback(cb) }
        torchCallback = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.sidebar_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.sidebar_service_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun startAsForeground() {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SidebarOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_sidebar)
            .setContentTitle(getString(R.string.sidebar_notif_title))
            .setContentText(getString(R.string.sidebar_notif_text))
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.sidebar_action_open), openIntent)
            .addAction(0, getString(R.string.sidebar_action_stop), stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }
}
