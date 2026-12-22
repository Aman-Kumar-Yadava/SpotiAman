package com.example.blockify.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class MediaCommand {
    data object Play : MediaCommand()
    data object Pause : MediaCommand()
    data object PlayPause : MediaCommand()
    data object Next : MediaCommand()
    data object Previous : MediaCommand()
    data object ToggleShield : MediaCommand()
    data class SeekTo(val positionMs: Long) : MediaCommand()
}

data class AlbumPalette(
    val darkColor: Int = NowPlayingSnapshot.DEFAULT_CARD_COLOR,
    val midColor: Int = NowPlayingSnapshot.DEFAULT_MID_COLOR,
    val accentColor: Int = NowPlayingSnapshot.DEFAULT_ACCENT_COLOR
)

data class NowPlayingSnapshot(
    val title: String = "Nothing playing",
    val artist: String = "Open Spotify",
    val artworkUrl: String = "",
    val artworkBitmap: Bitmap? = null,
    val dominantDarkColor: Int = DEFAULT_CARD_COLOR,
    val dominantMidColor: Int = DEFAULT_MID_COLOR,
    val accentColor: Int = DEFAULT_ACCENT_COLOR,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val blockedCount: Int = 0,
    val isShieldActive: Boolean = true,
    val isAdMuted: Boolean = false,
    val themeId: String = "pixel",
    val wavePhase: Float = 0f
) {
    val progressPercent: Int
        get() = if (durationMs > 0L) ((positionMs * 100L) / durationMs).toInt().coerceIn(0, 100) else 0

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    companion object {
        const val DEFAULT_CARD_COLOR: Int = 0xFF12151C.toInt()
        const val DEFAULT_MID_COLOR: Int = 0xFF1D2830.toInt()
        const val DEFAULT_ACCENT_COLOR: Int = 0xFF1ED760.toInt()
    }
}

object PlaybackBus {

    private const val PREFS_NAME = "spotiaman_now_playing"
    private const val ART_FILE_NAME = "now_playing_art.jpg"

    private val _snapshot = MutableStateFlow(NowPlayingSnapshot())
    val snapshot: StateFlow<NowPlayingSnapshot> = _snapshot.asStateFlow()

    private val _commands = MutableSharedFlow<MediaCommand>(extraBufferCapacity = 16)
    val commands: SharedFlow<MediaCommand> = _commands.asSharedFlow()

    private val _refreshRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val refreshRequests: SharedFlow<Unit> = _refreshRequests.asSharedFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var hydratedFromDisk = false

    @Volatile
    private var lastArtUrl: String = ""

    @Volatile
    private var cachedBitmap: Bitmap? = null

    @Volatile
    private var cachedPalette: AlbumPalette = AlbumPalette()

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var mediaExecutor: ((MediaCommand) -> Boolean)? = null

    /**
     * Registers a direct process-wide executor bound to the live Spotify WebView so
     * notification, lockscreen, Bluetooth, and widget controls execute immediately
     * on the main thread even when the Activity is stopped or in the background.
     */
    fun attachMediaExecutor(executor: (MediaCommand) -> Boolean) {
        mediaExecutor = executor
    }

    fun detachMediaExecutor(executor: (MediaCommand) -> Boolean) {
        if (mediaExecutor === executor) {
            mediaExecutor = null
        }
    }

    /** Executes a metadata refresh request directly without waiting for Compose frame ticks. */
    @Volatile
    private var refreshExecutor: (() -> Unit)? = null

    fun attachRefreshExecutor(executor: () -> Unit) {
        refreshExecutor = executor
    }

    fun detachRefreshExecutor(executor: () -> Unit) {
        if (refreshExecutor === executor) {
            refreshExecutor = null
        }
    }

    /**
     * Hydrates the latest persisted song metadata & cached album cover so newly placed widgets
     * and the notification player always stay in sync—even after process death.
     */
    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (hydratedFromDisk) return
        synchronized(this) {
            if (hydratedFromDisk) return
            hydratedFromDisk = true
            try {
                val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val title = prefs.getString("title", null) ?: "Nothing playing"
                val artist = prefs.getString("artist", null) ?: "Open Spotify"
                val artUrl = prefs.getString("art_url", "") ?: ""
                val isPlaying = prefs.getBoolean("is_playing", false)
                val posMs = prefs.getLong("pos_ms", 0L)
                val durMs = prefs.getLong("dur_ms", 0L)
                val dark = prefs.getInt("dark_color", NowPlayingSnapshot.DEFAULT_CARD_COLOR)
                val mid = prefs.getInt("mid_color", NowPlayingSnapshot.DEFAULT_MID_COLOR)
                val accent = prefs.getInt("accent_color", NowPlayingSnapshot.DEFAULT_ACCENT_COLOR)

                val artFile = File(ctx.filesDir, ART_FILE_NAME)
                val loadedArt = if (artFile.exists() && artFile.length() > 0L) {
                    runCatching { BitmapFactory.decodeFile(artFile.absolutePath) }.getOrNull()
                } else {
                    null
                }
                if (loadedArt != null) {
                    cachedBitmap = loadedArt
                    lastArtUrl = artUrl
                }
                cachedPalette = AlbumPalette(dark, mid, accent)

                // Only apply persisted values if live data hasn't arrived yet
                val current = _snapshot.value
                if (current.title == "Nothing playing" && title != "Nothing playing") {
                    _snapshot.value = current.copy(
                        title = title,
                        artist = artist,
                        artworkUrl = artUrl,
                        artworkBitmap = loadedArt ?: current.artworkBitmap,
                        dominantDarkColor = dark,
                        dominantMidColor = mid,
                        accentColor = accent,
                        isPlaying = isPlaying,
                        positionMs = posMs,
                        durationMs = durMs
                    )
                }
            } catch (_: Throwable) {
                // Safe fallback if storage is unavailable
            }
        }
    }

    fun dispatch(command: MediaCommand) {
        // Optimistic immediate state update so notification, lockscreen, and widgets respond instantly
        when (command) {
            MediaCommand.Play -> applyOptimisticPlayback(isPlaying = true)
            MediaCommand.Pause -> applyOptimisticPlayback(isPlaying = false)
            MediaCommand.PlayPause -> applyOptimisticPlayback(isPlaying = !_snapshot.value.isPlaying)
            is MediaCommand.SeekTo -> applyOptimisticSeek(command.positionMs)
            MediaCommand.Next, MediaCommand.Previous, MediaCommand.ToggleShield -> Unit
        }

        // Always emit for listeners (e.g. ViewModel ToggleShield)
        _commands.tryEmit(command)

        // Bypass paused Compose LaunchedEffect / stopped View queues by executing directly on Main Looper
        if (command != MediaCommand.ToggleShield) {
            val exec = mediaExecutor
            if (exec != null) {
                val runCmd = Runnable { runCatching { exec(command) } }
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    runCmd.run()
                } else {
                    mainHandler.post(runCmd)
                }
            }
        }
    }

    private fun applyOptimisticPlayback(isPlaying: Boolean) {
        val current = _snapshot.value
        if (current.isPlaying == isPlaying) return
        val updated = current.copy(isPlaying = isPlaying)
        _snapshot.value = updated
        persistMetadata(updated)
    }

    private fun applyOptimisticSeek(positionMs: Long) {
        val current = _snapshot.value
        val clamped = if (current.durationMs > 0L) {
            positionMs.coerceIn(0L, current.durationMs)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        val updated = current.copy(positionMs = clamped)
        _snapshot.value = updated
        persistMetadata(updated)
    }

    fun requestRefresh() {
        _refreshRequests.tryEmit(Unit)
        val exec = refreshExecutor ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching { exec() }
        } else {
            mainHandler.post { runCatching { exec() } }
        }
    }

    fun advanceWavePhase(step: Float = 0.55f) {
        val current = _snapshot.value
        val nextPhase = (current.wavePhase + step) % (Math.PI * 2.0).toFloat()
        val nextPos = if (current.isPlaying && current.durationMs > 0L) {
            (current.positionMs + 500L).coerceAtMost(current.durationMs)
        } else {
            current.positionMs
        }
        _snapshot.value = current.copy(wavePhase = nextPhase, positionMs = nextPos)
    }

    fun advancePosition(deltaMs: Long) {
        val current = _snapshot.value
        if (!current.isPlaying || current.durationMs <= 0L) return
        val nextPos = (current.positionMs + deltaMs).coerceAtMost(current.durationMs)
        if (nextPos != current.positionMs) {
            _snapshot.value = current.copy(positionMs = nextPos)
        }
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
        val cleanTitle = title.trim().ifBlank { current.title }
        val cleanArtist = artist.trim().ifBlank { "Open Spotify" }
        val sameArt = artworkUrl.isNotBlank() && artworkUrl == lastArtUrl
        val bitmap = if (sameArt) cachedBitmap else current.artworkBitmap
        val palette = if (sameArt) cachedPalette else AlbumPalette(
            current.dominantDarkColor,
            current.dominantMidColor,
            current.accentColor
        )
        val updated = current.copy(
            title = cleanTitle,
            artist = cleanArtist,
            artworkUrl = artworkUrl.ifBlank { current.artworkUrl },
            artworkBitmap = bitmap,
            dominantDarkColor = palette.darkColor,
            dominantMidColor = palette.midColor,
            accentColor = palette.accentColor,
            isPlaying = isPlaying,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L)
        )
        _snapshot.value = updated
        persistMetadata(updated)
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

    private fun persistMetadata(snapshot: NowPlayingSnapshot) {
        val ctx = appContext ?: return
        try {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString("title", snapshot.title)
                .putString("artist", snapshot.artist)
                .putString("art_url", snapshot.artworkUrl)
                .putBoolean("is_playing", snapshot.isPlaying)
                .putLong("pos_ms", snapshot.positionMs)
                .putLong("dur_ms", snapshot.durationMs)
                .putInt("dark_color", snapshot.dominantDarkColor)
                .putInt("mid_color", snapshot.dominantMidColor)
                .putInt("accent_color", snapshot.accentColor)
                .apply()
        } catch (_: Throwable) {
            // Non-critical cache write
        }
    }

    private fun persistArtworkBitmap(bitmap: Bitmap) {
        val ctx = appContext ?: return
        try {
            val file = File(ctx.filesDir, ART_FILE_NAME)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } catch (_: Throwable) {
            // Non-critical cache write
        }
    }

    suspend fun loadArtworkIfNeeded(artworkUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        if (artworkUrl.isBlank() || !artworkUrl.startsWith("http")) return@withContext null
        val existing = cachedBitmap
        if (artworkUrl == lastArtUrl && existing != null && !existing.isRecycled) return@withContext existing
        return@withContext try {
            val conn = (URL(artworkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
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
                val palette = extractAlbumPalette(finalBitmap)
                lastArtUrl = artworkUrl
                cachedBitmap = finalBitmap
                cachedPalette = palette
                val updated = _snapshot.value.copy(
                    artworkBitmap = finalBitmap,
                    dominantDarkColor = palette.darkColor,
                    dominantMidColor = palette.midColor,
                    accentColor = palette.accentColor
                )
                _snapshot.value = updated
                persistMetadata(updated)
                persistArtworkBitmap(finalBitmap)
                finalBitmap
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Extracts a rich 3-stop palette from album artwork:
     * - darkColor: deep matte gradient anchor
     * - midColor: saturated jewel tone for diagonal depth
     * - accentColor: luminous highlight for wave flow & progress glow
     */
    fun extractAlbumPalette(bitmap: Bitmap): AlbumPalette {
        if (bitmap.isRecycled || bitmap.width == 0 || bitmap.height == 0) {
            return AlbumPalette()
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
                    val w = if (hsv[2] in 0.16f..0.92f) (1L + (hsv[1] * 5f).toLong()) else 1L
                    rSum += Color.red(p) * w
                    gSum += Color.green(p) * w
                    bSum += Color.blue(p) * w
                    weightSum += w
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            if (weightSum == 0L) return AlbumPalette()

            val avgColor = Color.rgb(
                (rSum / weightSum).toInt().coerceIn(0, 255),
                (gSum / weightSum).toInt().coerceIn(0, 255),
                (bSum / weightSum).toInt().coerceIn(0, 255)
            )
            Color.colorToHSV(avgColor, hsv)
            val baseHue = hsv[0]
            val baseSat = hsv[1]

            val dark = Color.HSVToColor(255, floatArrayOf(baseHue, (baseSat * 0.72f).coerceIn(0.10f, 0.55f), 0.12f))
            val mid = Color.HSVToColor(255, floatArrayOf((baseHue + 14f) % 360f, (baseSat * 0.85f).coerceIn(0.18f, 0.65f), 0.25f))
            val accent = Color.HSVToColor(255, floatArrayOf((baseHue + 8f) % 360f, baseSat.coerceIn(0.45f, 0.88f), 0.92f))
            AlbumPalette(darkColor = dark, midColor = mid, accentColor = accent)
        } catch (_: Throwable) {
            AlbumPalette()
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
