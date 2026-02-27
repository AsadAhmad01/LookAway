package com.lookaway.app.ui.tile

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.lookaway.app.R
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.overlay.PermissionManager
import com.lookaway.app.overlay.PrivacyOverlayService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Quick Settings Tile for rapid toggle of the privacy overlay.
 *
 * Tile states:
 *  - INACTIVE → overlay is off; tap to enable
 *  - ACTIVE   → overlay is on; tap to disable
 *  - UNAVAILABLE → overlay permission not granted
 */
@AndroidEntryPoint
class LookAwayTileService : TileService() {

    @Inject lateinit var preferences: PrivacyPreferences
    @Inject lateinit var permissionManager: PermissionManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val settings = preferences.settingsFlow.first()
            updateTile(settings.isEnabled)
        }
    }

    override fun onClick() {
        super.onClick()
        if (!permissionManager.hasOverlayPermission()) {
            qsTile.state = Tile.STATE_UNAVAILABLE
            qsTile.updateTile()
            return
        }

        scope.launch {
            val settings = preferences.settingsFlow.first()
            val newEnabled = !settings.isEnabled
            preferences.setEnabled(newEnabled)

            if (newEnabled) {
                startForegroundService(PrivacyOverlayService.startIntent(this@LookAwayTileService))
            } else {
                startService(PrivacyOverlayService.stopIntent(this@LookAwayTileService))
            }

            updateTile(newEnabled)
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        scope.cancel()
    }

    private fun updateTile(isEnabled: Boolean) {
        qsTile.state = if (isEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile.label = "LookAway"
        qsTile.subtitle = if (isEnabled) "Active" else "Off"
        qsTile.updateTile()
    }
}
