package com.zfloatee.app.tile

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.zfloatee.app.floating.FloatingWindowService

class ZFloateeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (FloatingWindowService.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (!Settings.canDrawOverlays(this)) return

        val intent = Intent(this, FloatingWindowService::class.java).apply {
            action = if (FloatingWindowService.isRunning) {
                FloatingWindowService.ACTION_STOP
            } else {
                FloatingWindowService.ACTION_START
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !FloatingWindowService.isRunning) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
