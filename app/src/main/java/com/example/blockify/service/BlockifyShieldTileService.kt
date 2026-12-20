package com.example.blockify.service

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.blockify.R
import com.example.blockify.data.BlockifyPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android Quick Settings Tile ("Blockify") in the notification panel.
 * Tapping toggles visibility of the top-right floating Blockify shield icon inside the app.
 */
class BlockifyShieldTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            try {
                val prefs = BlockifyPreferences(applicationContext)
                val visible = prefs.settingsFlow.first().showShieldOrb
                withContext(Dispatchers.Main) { updateTileUi(visible) }
            } catch (_: Exception) {
                // Ignore transient DataStore/tile errors
            }
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            try {
                val prefs = BlockifyPreferences(applicationContext)
                val current = prefs.settingsFlow.first().showShieldOrb
                val next = !current
                prefs.setShowShieldOrb(next)
                withContext(Dispatchers.Main) { updateTileUi(next) }
            } catch (_: Exception) {
                // Ignore transient DataStore/tile errors
            }
        }
    }

    private fun updateTileUi(isVisible: Boolean) {
        try {
            val tile = qsTile ?: return
            tile.label = getString(R.string.qs_tile_label)
            tile.state = if (isVisible) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (isVisible) {
                    getString(R.string.qs_tile_shown)
                } else {
                    getString(R.string.qs_tile_hidden)
                }
            }
            tile.updateTile()
        } catch (_: Exception) {
            // Safe guard against DeadObjectException / OEM tile quirks
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun requestAddTile(context: Context, onResult: (String) -> Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    val manager = context.getSystemService(StatusBarManager::class.java)
                    if (manager == null) {
                        onResult("Pull down Quick Settings → Edit to add the Blockify tile")
                        return
                    }
                    val component = ComponentName(context, BlockifyShieldTileService::class.java)
                    val icon = Icon.createWithResource(context, R.drawable.ic_stat_blockify)
                    manager.requestAddTileService(
                        component,
                        context.getString(R.string.qs_tile_label),
                        icon,
                        context.mainExecutor
                    ) { result ->
                        when (result) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                onResult("Blockify tile added to Quick Settings!")
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                onResult("Blockify tile is already in Quick Settings")
                            else ->
                                onResult("Pull down Quick Settings → Edit to add Blockify")
                        }
                    }
                } catch (_: Exception) {
                    onResult("Pull down Quick Settings → Edit to add the Blockify tile")
                }
            } else {
                onResult("Pull down Quick Settings → Edit to add the Blockify tile")
            }
        }
    }
}
