package com.example.blockify.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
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
    val title: String = "Nothing playing",
    val artist: String = "Open Spotify",
    val artworkUrl: String = "",
    val artworkBitmap: Bitmap? = null,
    val dominantDarkColor: Int = DEFAULT_CARD_COLOR,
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

    companion object {
        const val DEFAULT_CARD_COLOR: Int = 0xFF181818.toInt()
    }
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

    @Volatile
    private var cachedDarkColor: Int = NowPlayingSnapshot.DEFAULT_CARD_COLOR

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
        val sameArt = artworkUrl.isNotBlank() && artworkUrl == lastArtUrl
        val bitmap = if (sameArt) cachedBitmap else current.artworkBitmap
        val darkColor = if (sameArt) cachedDarkColor else current.dominantDarkColor
        _snapshot.value = current.copy(
            title = title.ifBlank { current.title },
            artist = artist.ifBlank { "Open Spotify" },
            artworkUrl = artworkUrl.ifBlank { current.artworkUrl },
            artworkBitmap = bitmap,
            dominantDarkColor = darkColor,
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
        val existing = cachedBitmap
        if (artworkUrl == lastArtUrl && existing != null && !existing.isRecycled) return@withContext existing
        return@withContext try {
            val conn = (URL(artworkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                doInput = true
                connect()
            }
            val rawBitmap = try {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } finally {
                conn.disconnect()
            }
            if (rawBitmap != null) {
                val maxDim = 384
                val finalBitmap = if (rawBitmap.width > maxDim || rawBitmap.height > maxDim) {
                    val ratio = minOf(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height)
                    val targetW = (rawBitmap.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (rawBitmap.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true).also {
                        if (it !== rawBitmap) rawBitmap.recycle()
                    }
                } else {
                    rawBitmap
                }
                val darkColor = extractDominantDarkColor(finalBitmap)
                lastArtUrl = artworkUrl
                cachedBitmap = finalBitmap
                cachedDarkColor = darkColor
                _snapshot.value = _snapshot.value.copy(
                    artworkBitmap = finalBitmap,
                    dominantDarkColor = darkColor
                )
                finalBitmap
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Extracts a rich, dark matte surface tone from album art so white text stays crisp and legible.
     */
    fun extractDominantDarkColor(bitmap: Bitmap): Int {
        if (bitmap.isRecycled || bitmap.width == 0 || bitmap.height == 0) {
            return NowPlayingSnapshot.DEFAULT_CARD_COLOR
        }
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var weightSum = 0L
            val hsv = FloatArray(3)
            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val p = scaled.getPixel(x, y)
                    Color.colorToHSV(p, hsv)
                    // Favor colorful mid-brightness pixels over pure white/black corners
                    val w = if (hsv[2] in 0.15f..0.92f) (1L + (hsv[1] * 4f).toLong()) else 1L
                    rSum += Color.red(p) * w
                    gSum += Color.green(p) * w
                    bSum += Color.blue(p) * w
                    weightSum += w
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            if (weightSum == 0L) return NowPlayingSnapshot.DEFAULT_CARD_COLOR
            val avgColor = Color.rgb(
                (rSum / weightSum).toInt().coerceIn(0, 255),
                (gSum / weightSum).toInt().coerceIn(0, 255),
                (bSum / weightSum).toInt().coerceIn(0, 255)
            )
            Color.colorToHSV(avgColor, hsv)
            hsv[1] = (hsv[1] * 0.78f).coerceIn(0f, 0.55f)
            hsv[2] = hsv[2].coerceIn(0.16f, 0.28f)
            Color.HSVToColor(255, hsv)
        } catch (_: Throwable) {
            NowPlayingSnapshot.DEFAULT_CARD_COLOR
        }
    }

    /**
     * Crops source bitmap to a centered square and rounds its corners so RemoteViews never shows sharp edges.
     */
    fun toRoundedBitmap(source: Bitmap, targetPx: Int = 192, radiusFraction: Float = 0.2f): Bitmap {
        val side = minOf(source.width, source.height).coerceAtLeast(1)
        val xOff = (source.width - side) / 2
        val yOff = (source.height - side) / 2
        val square = if (source.width != side || source.height != side) {
            Bitmap.createBitmap(source, xOff, yOff, side, side)
        } else {
            source
        }
        val scaled = if (square.width != targetPx || square.height != targetPx) {
            Bitmap.createScaledBitmap(square, targetPx, targetPx, true).also {
                if (it !== square && it !== source && square !== source) square.recycle()
            }
        } else {
            square
        }
        val output = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = targetPx * radiusFraction.coerceIn(0f, 0.5f)
        canvas.drawRoundRect(RectF(0f, 0f, targetPx.toFloat(), targetPx.toFloat()), radius, radius, paint)
        if (scaled !== source && scaled !== square) {
            scaled.recycle()
        }
        return output
    }

    fun formatDurationMs(ms: Long): String {
        val safeSec = (ms.coerceAtLeast(0L) / 1000L)
        val mins = safeSec / 60L
        val secs = safeSec % 60L
        return "%d:%02d".format(mins, secs)
    }
}
