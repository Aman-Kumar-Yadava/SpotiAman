package com.example.blockify

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blockify.ui.BlockifyApp
import com.example.blockify.ui.BlockifyViewModel
import com.example.blockify.ui.theme.BlockifyTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BlockifyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        viewModel.applyPendingCloakOnStart(this)
        handleIncomingIntent(intent)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            BlockifyTheme(themeId = uiState.selectedTheme) {
                BlockifyApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshShieldOrb()
        com.example.blockify.media.PlaybackBus.requestRefresh()
        if (com.example.blockify.media.BlockifyMediaService.canPostNotifications(this)) {
            com.example.blockify.media.BlockifyMediaService.sync(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val resolved = parseSpotifyDeepLink(intent.data) ?: return
        viewModel.queueDeepLinkUrl(resolved)
    }

    companion object {
        fun parseSpotifyDeepLink(uri: Uri?): String? {
            if (uri == null) return null
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme == "http" || scheme == "https") {
                val host = uri.host?.lowercase() ?: return null
                return when (host) {
                    "open.spotify.com", "www.open.spotify.com", "play.spotify.com", "spotify.link" ->
                        uri.toString().replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
                    else -> null
                }
            }
            if (scheme == "spotify") {
                val raw = uri.toString().removePrefix("spotify:").trimStart('/')
                if (raw.isBlank()) return "https://open.spotify.com/"
                val segments = raw.split(':').filter { it.isNotBlank() }
                val validId = Regex("""^[A-Za-z0-9_-]{1,128}$""")
                return when {
                    segments.size >= 4 && segments[0].equals("user", ignoreCase = true) &&
                        segments[2].equals("playlist", ignoreCase = true) &&
                        validId.matches(segments[3]) ->
                        "https://open.spotify.com/playlist/${segments[3]}"
                    segments.size >= 2 -> {
                        val type = segments[0].lowercase()
                        val id = segments[1]
                        val allowed = setOf("track", "album", "playlist", "artist", "show", "episode", "search", "collection")
                        when {
                            type == "search" -> "https://open.spotify.com/search/${Uri.encode(id)}"
                            type in allowed && validId.matches(id) -> "https://open.spotify.com/$type/$id"
                            else -> "https://open.spotify.com/"
                        }
                    }
                    else -> "https://open.spotify.com/"
                }
            }
            return null
        }
    }
}

