package com.example.blockify.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed class MediaCommand {
    data object PlayPause : MediaCommand()
    data object Next : MediaCommand()
    data object Previous : MediaCommand()
    data object ToggleShield : MediaCommand()
    data class SeekTo(val positionMs: Long) : MediaCommand()
}

data class NowPlayingSnapshot(
    val title: String = "Spotify Web",
    val artist: String = "Ready to play",
    val artworkUrl: String = "",
    val artworkBitmap: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val blockedCount: Int = 0,
    val isShieldActive: Boolean = true,
    val isAdMuted: Boolean = false,
    val themeId: String = "pixel"
) {
    val progressPercent: Int
        get() = if (durationMs > 0L) ((positionMs * 100L) / durationMs).toInt().coerceIn(0, 100) else 0
}

object PlaybackBus {

    private val _snapshot = MutableStateFlow(NowPlayingSnapshot())
    val snapshot: StateFlow<NowPlayingSnapshot> = _snapshot.asStateFlow()

    private val _commands = MutableSharedFlow<MediaCommand>(extraBufferCapacity = 16)
    val commands: SharedFlow<MediaCommand> = _commands.asSharedFlow()

    @Volatile
    private var lastArtUrl: String = ""

    @Volatile
    private var cachedBitmap: Bitmap? = null

    fun dispatch(command: MediaCommand) {
        _commands.tryEmit(command)
    }

    fun updateMetadata(
        title: String,
        artist: String,
        artworkUrl: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        val current = _snapshot.value
        val bitmap = if (artworkUrl.isNotBlank() && artworkUrl == lastArtUrl) cachedBitmap else current.artworkBitmap
        _snapshot.value = current.copy(
            title = title.ifBlank { current.title },
            artist = artist.ifBlank { "Spotify Web" },
            artworkUrl = artworkUrl.ifBlank { current.artworkUrl },
            artworkBitmap = bitmap,
            isPlaying = isPlaying,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L)
        )
    }

    fun updateShieldStats(
        blockedCount: Int,
        isShieldActive: Boolean,
        isAdMuted: Boolean,
        themeId: String = _snapshot.value.themeId
    ) {
        _snapshot.value = _snapshot.value.copy(
            blockedCount = blockedCount,
            isShieldActive = isShieldActive,
            isAdMuted = isAdMuted,
            themeId = themeId
        )
    }

    suspend fun loadArtworkIfNeeded(artworkUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        if (artworkUrl.isBlank() || !artworkUrl.startsWith("http")) return@withContext null
        if (artworkUrl == lastArtUrl && cachedBitmap != null) return@withContext cachedBitmap
        return@withContext try {
            val conn = (URL(artworkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                doInput = true
                connect()
            }
            val bitmap = conn.inputStream.use { BitmapFactory.decodeStream(it) }
            conn.disconnect()
            if (bitmap != null) {
                lastArtUrl = artworkUrl
                cachedBitmap = bitmap
                _snapshot.value = _snapshot.value.copy(artworkBitmap = bitmap)
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }
}
