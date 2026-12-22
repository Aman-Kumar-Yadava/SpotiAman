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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android Quick Settings Tile ("SpotiAman") in the notification panel.
 * Tapping toggles visibility of the top-right floating shield icon inside the app.
 */
class BlockifyShieldTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val ctx = applicationContext
        tileIoScope.launch {
            try {
                val visible = BlockifyPreferences(ctx).settingsFlow.first().showShieldOrb
                withContext(Dispatchers.Main) { updateTileUi(visible) }
            } catch (_: Exception) {
                // Ignore transient DataStore/tile errors
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val ctx = applicationContext
        tileIoScope.launch {
            try {
                // Atomic flip on a process-wide scope so TileService.onDestroy() can never cancel the write.
                val next = withContext(NonCancellable) {
                    BlockifyPreferences(ctx).toggleShowShieldOrb()
                }
                _orbVisibilityChanges.tryEmit(next)
                withContext(Dispatchers.Main) {
                    if (qsTile != null) {
                        updateTileUi(next)
                    } else {
                        requestTileSync(ctx)
                    }
                }
            } catch (_: Exception) {
                // Ignore transient DataStore/tile errors
            }
        }
    }

    private fun updateTileUi(isVisible: Boolean) {
        try {
            val tile = qsTile ?: return
            tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_blockify)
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

    companion object {
        private val tileIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val _orbVisibilityChanges = MutableSharedFlow<Boolean>(
            replay = 0,
            extraBufferCapacity = 8
        )
        val orbVisibilityChanges = _orbVisibilityChanges.asSharedFlow()

        fun requestTileSync(context: Context) {
            try {
                val component = ComponentName(context, BlockifyShieldTileService::class.java)
                requestListeningState(context.applicationContext, component)
            } catch (_: Exception) {
                // Safe guard if system UI does not accept listening requests
            }
        }

        fun requestAddTile(context: Context, onResult: (String) -> Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    val manager = context.getSystemService(StatusBarManager::class.java)
                    if (manager == null) {
                        onResult("Pull down Quick Settings → Edit to add the SpotiAman tile")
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
                                onResult("SpotiAman tile added to Quick Settings!")
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                onResult("SpotiAman tile is already in Quick Settings")
                            else ->
                                onResult("Pull down Quick Settings → Edit to add SpotiAman")
                        }
                    }
                } catch (_: Exception) {
                    onResult("Pull down Quick Settings → Edit to add the SpotiAman tile")
                }
            } else {
                onResult("Pull down Quick Settings → Edit to add the SpotiAman tile")
            }
        }
    }
}
