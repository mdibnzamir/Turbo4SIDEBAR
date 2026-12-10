package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ColorTone
import com.example.model.LaunchBehavior
import com.example.model.PerformanceProfile
import com.example.model.SidebarConfig
import com.example.model.SidebarSide
import com.example.model.SidebarVisualStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sidebarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "turboside_preferences"
)

class SidebarPreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_ENABLED = booleanPreferencesKey("is_enabled")
        val SIDE = stringPreferencesKey("sidebar_side")
        val HANDLE_Y_FRACTION = floatPreferencesKey("handle_y_fraction")
        val HANDLE_OPACITY = floatPreferencesKey("handle_opacity")
        val HANDLE_HEIGHT_DP = floatPreferencesKey("handle_height_dp")
        val HANDLE_THICKNESS_DP = floatPreferencesKey("handle_thickness_dp")
        val VISUAL_STYLE = stringPreferencesKey("visual_style")
        val LAUNCH_BEHAVIOR = stringPreferencesKey("launch_behavior")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages")
        val HAS_CUSTOMIZED_PINS = booleanPreferencesKey("has_customized_pins")
        val QUICK_NOTE_TEXT = stringPreferencesKey("quick_note_text")
        val BOOST_LEVEL = intPreferencesKey("boost_level")

        // Game Mode keys
        val AUTO_GAME_MODE = booleanPreferencesKey("auto_game_mode")
        val FORCE_GAME_MODE_PREVIEW = booleanPreferencesKey("force_game_mode_preview")
        val GAME_PACKAGES = stringPreferencesKey("game_packages")
        val HAS_INITIALIZED_GAMES = booleanPreferencesKey("has_initialized_games")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val COLOR_TONE = stringPreferencesKey("color_tone")
        val PERFORMANCE_PROFILE = stringPreferencesKey("performance_profile")
    }

    val configFlow: Flow<SidebarConfig> = context.sidebarDataStore.data.map { prefs ->
        val side = runCatching {
            SidebarSide.valueOf(prefs[Keys.SIDE] ?: SidebarSide.RIGHT.name)
        }.getOrDefault(SidebarSide.RIGHT)

        val visualStyle = runCatching {
            SidebarVisualStyle.valueOf(prefs[Keys.VISUAL_STYLE] ?: SidebarVisualStyle.HYPER_DARK.name)
        }.getOrDefault(SidebarVisualStyle.HYPER_DARK)

        val launchBehavior = runCatching {
            LaunchBehavior.valueOf(prefs[Keys.LAUNCH_BEHAVIOR] ?: LaunchBehavior.FREEFORM_FIRST.name)
        }.getOrDefault(LaunchBehavior.FREEFORM_FIRST)

        val colorTone = runCatching {
            ColorTone.valueOf(prefs[Keys.COLOR_TONE] ?: ColorTone.NORMAL.name)
        }.getOrDefault(ColorTone.NORMAL)

        val perfProfile = runCatching {
            PerformanceProfile.valueOf(prefs[Keys.PERFORMANCE_PROFILE] ?: PerformanceProfile.NORMAL.name)
        }.getOrDefault(PerformanceProfile.NORMAL)

        val rawPins = prefs[Keys.PINNED_PACKAGES].orEmpty()
        val pinnedList = if (rawPins.isBlank()) {
            emptyList()
        } else {
            rawPins.split("|").filter { it.isNotBlank() }
        }

        val rawGames = prefs[Keys.GAME_PACKAGES].orEmpty()
        val gameList = if (rawGames.isBlank()) {
            emptyList()
        } else {
            rawGames.split("|").filter { it.isNotBlank() }
        }

        SidebarConfig(
            isEnabled = prefs[Keys.IS_ENABLED] ?: false,
            side = side,
            handleYFraction = (prefs[Keys.HANDLE_Y_FRACTION] ?: 0.35f).coerceIn(0.12f, 0.85f),
            handleOpacity = (prefs[Keys.HANDLE_OPACITY] ?: 0.80f).coerceIn(0.20f, 1.0f),
            handleHeightDp = (prefs[Keys.HANDLE_HEIGHT_DP] ?: 86f).coerceIn(52f, 130f),
            handleThicknessDp = (prefs[Keys.HANDLE_THICKNESS_DP] ?: 5f).coerceIn(3f, 10f),
            visualStyle = visualStyle,
            launchBehavior = launchBehavior,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            showTelemetryInPanel = prefs[Keys.SHOW_TELEMETRY] ?: true,
            pinnedPackages = pinnedList,
            hasCustomizedPins = prefs[Keys.HAS_CUSTOMIZED_PINS] ?: false,
            quickNoteText = prefs[Keys.QUICK_NOTE_TEXT] ?: "",
            boostLevel = prefs[Keys.BOOST_LEVEL] ?: 0,
            autoGameMode = prefs[Keys.AUTO_GAME_MODE] ?: true,
            forceGameModePreview = prefs[Keys.FORCE_GAME_MODE_PREVIEW] ?: false,
            gamePackages = gameList,
            hasInitializedGames = prefs[Keys.HAS_INITIALIZED_GAMES] ?: false,
            targetFps = (prefs[Keys.TARGET_FPS] ?: 60).coerceIn(30, 144),
            colorTone = colorTone,
            performanceProfile = perfProfile
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.sidebarDataStore.edit { it[Keys.IS_ENABLED] = enabled }
    }

    suspend fun setSide(side: SidebarSide) {
        context.sidebarDataStore.edit { it[Keys.SIDE] = side.name }
    }

    suspend fun setHandleYFraction(fraction: Float) {
        context.sidebarDataStore.edit {
            it[Keys.HANDLE_Y_FRACTION] = fraction.coerceIn(0.12f, 0.85f)
        }
    }

    suspend fun setHandleOpacity(opacity: Float) {
        context.sidebarDataStore.edit {
            it[Keys.HANDLE_OPACITY] = opacity.coerceIn(0.20f, 1.0f)
        }
    }

    suspend fun setHandleHeightDp(heightDp: Float) {
        context.sidebarDataStore.edit {
            it[Keys.HANDLE_HEIGHT_DP] = heightDp.coerceIn(52f, 130f)
        }
    }

    suspend fun setHandleThicknessDp(thicknessDp: Float) {
        context.sidebarDataStore.edit {
            it[Keys.HANDLE_THICKNESS_DP] = thicknessDp.coerceIn(3f, 10f)
        }
    }

    suspend fun setVisualStyle(style: SidebarVisualStyle) {
        context.sidebarDataStore.edit { it[Keys.VISUAL_STYLE] = style.name }
    }

    suspend fun setLaunchBehavior(behavior: LaunchBehavior) {
        context.sidebarDataStore.edit { it[Keys.LAUNCH_BEHAVIOR] = behavior.name }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.sidebarDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setShowTelemetry(show: Boolean) {
        context.sidebarDataStore.edit { it[Keys.SHOW_TELEMETRY] = show }
    }

    suspend fun setPinnedPackages(packages: List<String>, customized: Boolean = true) {
        context.sidebarDataStore.edit {
            it[Keys.PINNED_PACKAGES] = packages.distinct().joinToString("|")
            it[Keys.HAS_CUSTOMIZED_PINS] = customized
        }
    }

    suspend fun setQuickNoteText(text: String) {
        context.sidebarDataStore.edit { it[Keys.QUICK_NOTE_TEXT] = text }
    }

    suspend fun setBoostLevel(level: Int) {
        context.sidebarDataStore.edit { it[Keys.BOOST_LEVEL] = level.coerceIn(0, 1) }
    }

    suspend fun setAutoGameMode(enabled: Boolean) {
        context.sidebarDataStore.edit { it[Keys.AUTO_GAME_MODE] = enabled }
    }

    suspend fun setForceGameModePreview(forced: Boolean) {
        context.sidebarDataStore.edit { it[Keys.FORCE_GAME_MODE_PREVIEW] = forced }
    }

    suspend fun setGamePackages(packages: List<String>, initialized: Boolean = true) {
        context.sidebarDataStore.edit {
            it[Keys.GAME_PACKAGES] = packages.distinct().joinToString("|")
            it[Keys.HAS_INITIALIZED_GAMES] = initialized
        }
    }

    suspend fun setTargetFps(fps: Int) {
        context.sidebarDataStore.edit { it[Keys.TARGET_FPS] = fps.coerceIn(30, 144) }
    }

    suspend fun setColorTone(tone: ColorTone) {
        context.sidebarDataStore.edit { it[Keys.COLOR_TONE] = tone.name }
    }

    suspend fun setPerformanceProfile(profile: PerformanceProfile) {
        context.sidebarDataStore.edit {
            it[Keys.PERFORMANCE_PROFILE] = profile.name
            it[Keys.BOOST_LEVEL] = if (profile == PerformanceProfile.TURBO || profile == PerformanceProfile.BOOST) 1 else 0
        }
    }
}
