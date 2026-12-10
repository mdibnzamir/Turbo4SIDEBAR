package com.example.service

import android.content.Intent
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.data.SidebarPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SidebarQuickTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
            return
        }

        val currentlyRunning = SidebarOverlayService.isRunning.value
        val repo = SidebarPreferencesRepository(applicationContext)
        if (currentlyRunning) {
            SidebarOverlayService.stop(this)
            tileScope.launch { repo.setEnabled(false) }
        } else {
            SidebarOverlayService.start(this)
            tileScope.launch { repo.setEnabled(true) }
        }
        updateTileState(!currentlyRunning)
    }

    override fun onDestroy() {
        super.onDestroy()
        tileScope.cancel()
    }

    private fun updateTileState(forcedActive: Boolean? = null) {
        val tile = qsTile ?: return
        val active = forcedActive ?: SidebarOverlayService.isRunning.value
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "TurboSide"
        tile.updateTile()
    }
}
