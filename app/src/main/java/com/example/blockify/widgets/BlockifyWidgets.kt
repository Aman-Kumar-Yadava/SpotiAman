package com.example.blockify.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.KeyEvent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.blockify.MainActivity
import com.example.blockify.R
import com.example.blockify.media.BlockifyMediaService
import com.example.blockify.media.MediaCommand
import com.example.blockify.media.NowPlayingSnapshot
import com.example.blockify.media.PlaybackBus

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PlaybackBus.init(context)
        val cmd: MediaCommand? = when (intent.action) {
            ACTION_PLAY_PAUSE -> MediaCommand.PlayPause
            ACTION_PLAY -> MediaCommand.Play
            ACTION_PAUSE -> MediaCommand.Pause
            ACTION_NEXT -> MediaCommand.Next
            ACTION_PREV -> MediaCommand.Previous
            ACTION_TOGGLE_SHIELD -> MediaCommand.ToggleShield
            Intent.ACTION_MEDIA_BUTTON -> {
                @Suppress("DEPRECATION")
                val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                }
                if (keyEvent?.action != KeyEvent.ACTION_DOWN) return
                when (keyEvent.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY -> MediaCommand.Play
                    KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_STOP -> MediaCommand.Pause
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> MediaCommand.PlayPause
                    KeyEvent.KEYCODE_MEDIA_NEXT -> MediaCommand.Next
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> MediaCommand.Previous
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD ->
                        MediaCommand.SeekTo(PlaybackBus.snapshot.value.positionMs + 10_000L)
                    KeyEvent.KEYCODE_MEDIA_REWIND ->
                        MediaCommand.SeekTo((PlaybackBus.snapshot.value.positionMs - 10_000L).coerceAtLeast(0L))
                    else -> null
                }
            }
            else -> null
        }
        cmd ?: return
        PlaybackBus.dispatch(cmd)
        if (cmd != MediaCommand.ToggleShield) {
            BlockifyMediaService.sync(context)
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.blockify.ACTION_PLAY_PAUSE"
        const val ACTION_PLAY = "com.example.blockify.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.blockify.ACTION_PAUSE"
        const val ACTION_NEXT = "com.example.blockify.ACTION_NEXT"
        const val ACTION_PREV = "com.example.blockify.ACTION_PREV"
        const val ACTION_TOGGLE_SHIELD = "com.example.blockify.ACTION_TOGGLE_SHIELD"
    }
}

object BlockifyWidgetUpdater {

    @Volatile
    private var cachedPlaceholderRounded: Bitmap? = null

    @Volatile
    private var cachedPlaceholderCircle: Bitmap? = null

    @Volatile
    private var lastArtSourceRef: Bitmap? = null

    @Volatile
    private var cachedArtRounded: Bitmap? = null

    @Volatile
    private var cachedArtCircle: Bitmap? = null

    fun updateAll(context: Context, snapshot: NowPlayingSnapshot? = null) {
        try {
            PlaybackBus.init(context)
            val effective = snapshot ?: PlaybackBus.snapshot.value
            val manager = AppWidgetManager.getInstance(context) ?: return
            updateProvider(context, manager, MiniPlayerWidget::class.java, effective)
            updateProvider(context, manager, MusicBarWidget::class.java, effective)
            updateProvider(context, manager, NowPlayingCardWidget::class.java, effective)
            updateProvider(context, manager, AdShieldStatsWidget::class.java, effective)
            updateProvider(context, manager, ControlPillWidget::class.java, effective)
        } catch (_: Exception) {
            // Safe fallback if launcher widget binder is unavailable
        }
    }

    /**
     * Lightweight Binder-friendly tick updating only elapsed time & progress bar on
     * NowPlayingCardWidget while ViewFlipper drives animations natively in the launcher.
     */
    fun updateProgressOnly(context: Context, snapshot: NowPlayingSnapshot) {
        try {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, NowPlayingCardWidget::class.java))
            if (ids.isEmpty()) return
            val partial = RemoteViews(context.packageName, R.layout.widget_now_playing_card).apply {
                setProgressBar(R.id.widget_progress, 100, snapshot.progressPercent, false)
                setTextViewText(R.id.widget_time_elapsed, PlaybackBus.formatDurationMs(snapshot.positionMs))
                setTextViewText(R.id.widget_time_total, PlaybackBus.formatDurationMs(snapshot.durationMs))
            }
            manager.partiallyUpdateAppWidget(ids, partial)
        } catch (_: Exception) {
            // Avoid crashing if launcher rejects partial update
        }
    }

    fun updateSingle(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        cls: Class<out AppWidgetProvider>,
        snapshot: NowPlayingSnapshot? = null
    ) {
        try {
            PlaybackBus.init(context)
            val effective = snapshot ?: PlaybackBus.snapshot.value
            val options = manager.getAppWidgetOptions(appWidgetId)
            val views = buildViewsForProvider(context, cls, effective, options)
            manager.updateAppWidget(appWidgetId, views)
        } catch (_: Exception) {
            // Avoid crashing if a single widget instance fails IPC
        }
    }

    private fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        cls: Class<out AppWidgetProvider>,
        snapshot: NowPlayingSnapshot
    ) {
        try {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            ids.forEach { id ->
                updateSingle(context, manager, id, cls, snapshot)
            }
        } catch (_: Exception) {
            // Avoid crashing if a single widget provider fails IPC
        }
    }

    private fun buildViewsForProvider(
        context: Context,
        cls: Class<out AppWidgetProvider>,
        snapshot: NowPlayingSnapshot,
        options: Bundle?
    ): RemoteViews {
        val compact = buildMiniCompactViews(context, snapshot)
        val mini = buildMiniPlayerViews(context, snapshot)
        val bar = buildMusicBarViews(context, snapshot)
        val tile = buildAlbumTileViews(context, snapshot)
        val card = buildNowPlayingViews(context, snapshot)
        val pill = buildControlPillViews(context, snapshot)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mapping = when (cls) {
                ControlPillWidget::class.java -> mapOf(
                    SizeF(110f, 48f) to compact,
                    SizeF(165f, 48f) to pill
                )
                MiniPlayerWidget::class.java -> mapOf(
                    SizeF(110f, 48f) to compact,
                    SizeF(155f, 48f) to mini,
                    SizeF(250f, 48f) to bar,
                    SizeF(130f, 120f) to tile,
                    SizeF(240f, 126f) to card
                )
                MusicBarWidget::class.java -> mapOf(
                    SizeF(110f, 48f) to compact,
                    SizeF(155f, 48f) to mini,
                    SizeF(220f, 48f) to bar,
                    SizeF(240f, 126f) to card
                )
                AdShieldStatsWidget::class.java -> mapOf(
                    SizeF(110f, 48f) to compact,
                    SizeF(160f, 48f) to mini,
                    SizeF(240f, 48f) to bar,
                    SizeF(110f, 110f) to tile,
                    SizeF(240f, 126f) to card
                )
                else -> mapOf( // NowPlayingCardWidget
                    SizeF(110f, 48f) to compact,
                    SizeF(160f, 48f) to mini,
                    SizeF(220f, 48f) to bar,
                    SizeF(120f, 115f) to tile,
                    SizeF(220f, 124f) to card
                )
            }
            return RemoteViews(mapping)
        }

        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        return when (cls) {
            ControlPillWidget::class.java -> if (minW in 1..155) compact else pill
            MiniPlayerWidget::class.java -> when {
                minH >= 120 && minW >= 230 -> card
                minH >= 115 -> tile
                minW >= 245 -> bar
                minW in 1..145 -> compact
                else -> mini
            }
            MusicBarWidget::class.java -> when {
                minH >= 120 && minW >= 220 -> card
                minW in 1..145 -> compact
                minW in 146..219 -> mini
                else -> bar
            }
            AdShieldStatsWidget::class.java -> when {
                minH in 1..95 && minW >= 220 -> bar
                minH in 1..95 -> mini
                minW >= 230 -> card
                else -> tile
            }
            else -> when {
                minH in 1..95 && minW >= 220 -> bar
                minH in 1..95 && minW in 1..150 -> compact
                minH in 1..95 -> mini
                minW in 1..195 -> tile
                else -> card
            }
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(context: Context, action: String, code: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getRoundedArtwork(context: Context, snapshot: NowPlayingSnapshot, circle: Boolean): Bitmap? {
        val src = snapshot.artworkBitmap
        if (src != null && !src.isRecycled) {
            if (src !== lastArtSourceRef || cachedArtRounded == null || cachedArtCircle == null ||
                cachedArtRounded?.isRecycled == true || cachedArtCircle?.isRecycled == true
            ) {
                lastArtSourceRef = src
                cachedArtRounded = PlaybackBus.toRoundedBitmap(src, targetPx = 192, radiusFraction = 0.20f)
                cachedArtCircle = PlaybackBus.toRoundedBitmap(src, targetPx = 144, radiusFraction = 0.5f)
            }
            return if (circle) cachedArtCircle else cachedArtRounded
        }

        val cached = if (circle) cachedPlaceholderCircle else cachedPlaceholderRounded
        if (cached != null && !cached.isRecycled) return cached

        return try {
            val d = ContextCompat.getDrawable(context, R.drawable.ic_cover_placeholder) ?: return null
            val raw = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(raw)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            val out = PlaybackBus.toRoundedBitmap(
                raw,
                targetPx = if (circle) 144 else 160,
                radiusFraction = if (circle) 0.5f else 0.20f
            )
            raw.recycle()
            if (circle) cachedPlaceholderCircle = out else cachedPlaceholderRounded = out
            out
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyGradientBackdrop(
        views: RemoteViews,
        snapshot: NowPlayingSnapshot,
        widthPx: Int,
        heightPx: Int,
        radiusPx: Float,
        cacheSlot: String
    ) {
        val bg = WidgetVisuals.renderGradientCard(
            widthPx = widthPx,
            heightPx = heightPx,
            radiusPx = radiusPx,
            darkColor = snapshot.dominantDarkColor,
            midColor = snapshot.dominantMidColor,
            accentColor = snapshot.accentColor,
            isPlaying = snapshot.isPlaying,
            cacheSlot = cacheSlot
        )
        views.setImageViewBitmap(R.id.widget_bg, bg)
    }

    private fun bindWaveBars(views: RemoteViews, snapshot: NowPlayingSnapshot) {
        views.setViewVisibility(R.id.widget_wave_flipper, if (snapshot.isPlaying) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_wave_static, if (snapshot.isPlaying) View.GONE else View.VISIBLE)
    }

    private fun bindArtwork(context: Context, views: RemoteViews, snapshot: NowPlayingSnapshot, circle: Boolean = false) {
        val bmp = getRoundedArtwork(context, snapshot, circle)
        if (bmp != null && !bmp.isRecycled) {
            views.setImageViewBitmap(R.id.widget_art, bmp)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.ic_cover_placeholder)
        }
    }

    private fun playIcon(snapshot: NowPlayingSnapshot): Int =
        if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play

    private fun buildMiniCompactViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_mini_compact).apply {
            applyGradientBackdrop(this, snapshot, 360, 140, 48f, "card")
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 201))
        }
    }

    private fun buildMiniPlayerViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_mini_player).apply {
            applyGradientBackdrop(this, snapshot, 460, 140, 48f, "card")
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            bindWaveBars(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 201))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 202))
        }
    }

    private fun buildMusicBarViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_music_bar).apply {
            applyGradientBackdrop(this, snapshot, 680, 148, 48f, "card")
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            bindWaveBars(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 211))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 212))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 213))
        }
    }

    private fun buildNowPlayingViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_now_playing_card).apply {
            applyGradientBackdrop(this, snapshot, 680, 340, 48f, "card")
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setViewVisibility(R.id.widget_wave_ribbon_flipper, if (snapshot.isPlaying) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_wave_ribbon_static, if (snapshot.isPlaying) View.GONE else View.VISIBLE)
            setProgressBar(R.id.widget_progress, 100, snapshot.progressPercent, false)
            setTextViewText(R.id.widget_time_elapsed, PlaybackBus.formatDurationMs(snapshot.positionMs))
            setTextViewText(R.id.widget_time_total, PlaybackBus.formatDurationMs(snapshot.durationMs))
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            bindWaveBars(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 221))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 222))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 223))
        }
    }

    private fun buildAlbumTileViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_ad_shield_stats).apply {
            applyGradientBackdrop(this, snapshot, 340, 340, 48f, "tile")
            bindArtwork(context, this, snapshot)
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            bindWaveBars(this, snapshot)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 231))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 232))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 233))
        }
    }

    private fun buildControlPillViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_control_pill).apply {
            applyGradientBackdrop(this, snapshot, 520, 140, 70f, "pill")
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot, circle = true)
            bindWaveBars(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 241))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 242))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 243))
        }
    }
}

private fun syncOnWidgetEvent(context: Context) {
    PlaybackBus.init(context)
    PlaybackBus.requestRefresh()
    BlockifyMediaService.sync(context)
}

class MiniPlayerWidget : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        syncOnWidgetEvent(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        syncOnWidgetEvent(context)
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PlaybackBus.init(context)
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class MusicBarWidget : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        syncOnWidgetEvent(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        syncOnWidgetEvent(context)
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PlaybackBus.init(context)
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class NowPlayingCardWidget : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        syncOnWidgetEvent(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        syncOnWidgetEvent(context)
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PlaybackBus.init(context)
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class AdShieldStatsWidget : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        syncOnWidgetEvent(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        syncOnWidgetEvent(context)
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PlaybackBus.init(context)
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class ControlPillWidget : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        syncOnWidgetEvent(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        syncOnWidgetEvent(context)
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PlaybackBus.init(context)
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}
