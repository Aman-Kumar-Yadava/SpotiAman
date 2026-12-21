package com.example.blockify.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.blockify.MainActivity
import com.example.blockify.R
import com.example.blockify.media.MediaCommand
import com.example.blockify.media.NowPlayingSnapshot
import com.example.blockify.media.PlaybackBus

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PLAY_PAUSE -> PlaybackBus.dispatch(MediaCommand.PlayPause)
            ACTION_NEXT -> PlaybackBus.dispatch(MediaCommand.Next)
            ACTION_PREV -> PlaybackBus.dispatch(MediaCommand.Previous)
            ACTION_TOGGLE_SHIELD -> PlaybackBus.dispatch(MediaCommand.ToggleShield)
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.blockify.ACTION_PLAY_PAUSE"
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

    fun updateAll(context: Context, snapshot: NowPlayingSnapshot = PlaybackBus.snapshot.value) {
        try {
            val manager = AppWidgetManager.getInstance(context) ?: return
            updateProvider(context, manager, MiniPlayerWidget::class.java, snapshot)
            updateProvider(context, manager, MusicBarWidget::class.java, snapshot)
            updateProvider(context, manager, NowPlayingCardWidget::class.java, snapshot)
            updateProvider(context, manager, AdShieldStatsWidget::class.java, snapshot)
            updateProvider(context, manager, ControlPillWidget::class.java, snapshot)
        } catch (_: Exception) {
            // Safe fallback if launcher widget binder is unavailable
        }
    }

    fun updateSingle(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        cls: Class<out AppWidgetProvider>,
        snapshot: NowPlayingSnapshot = PlaybackBus.snapshot.value
    ) {
        try {
            val options = manager.getAppWidgetOptions(appWidgetId)
            val views = buildViewsForProvider(context, cls, snapshot, options)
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
                cachedArtRounded = PlaybackBus.toRoundedBitmap(src, targetPx = 192, radiusFraction = 0.18f)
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
                radiusFraction = if (circle) 0.5f else 0.18f
            )
            raw.recycle()
            if (circle) cachedPlaceholderCircle = out else cachedPlaceholderRounded = out
            out
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyCardStyle(views: RemoteViews, snapshot: NowPlayingSnapshot) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                R.id.widget_root,
                "setBackgroundTintList",
                ColorStateList.valueOf(snapshot.dominantDarkColor)
            )
        }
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
            applyCardStyle(this, snapshot)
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
            applyCardStyle(this, snapshot)
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 201))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 202))
        }
    }

    private fun buildMusicBarViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_music_bar).apply {
            applyCardStyle(this, snapshot)
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 211))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 212))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 213))
        }
    }

    private fun buildNowPlayingViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_now_playing_card).apply {
            applyCardStyle(this, snapshot)
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setProgressBar(R.id.widget_progress, 100, snapshot.progressPercent, false)
            setTextViewText(R.id.widget_time_elapsed, PlaybackBus.formatDurationMs(snapshot.positionMs))
            setTextViewText(R.id.widget_time_total, PlaybackBus.formatDurationMs(snapshot.durationMs))
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 221))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 222))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 223))
        }
    }

    private fun buildAlbumTileViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_ad_shield_stats).apply {
            applyCardStyle(this, snapshot)
            bindArtwork(context, this, snapshot)
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 231))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 232))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 233))
        }
    }

    private fun buildControlPillViews(context: Context, snapshot: NowPlayingSnapshot): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_control_pill).apply {
            applyCardStyle(this, snapshot)
            setImageViewResource(R.id.widget_btn_play_pause, playIcon(snapshot))
            bindArtwork(context, this, snapshot, circle = true)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(R.id.widget_btn_prev, actionIntent(context, WidgetActionReceiver.ACTION_PREV, 241))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 242))
            setOnClickPendingIntent(R.id.widget_btn_next, actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 243))
        }
    }
}

class MiniPlayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class MusicBarWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class NowPlayingCardWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class AdShieldStatsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}

class ControlPillWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { BlockifyWidgetUpdater.updateSingle(context, manager, it, javaClass) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        BlockifyWidgetUpdater.updateSingle(context, manager, appWidgetId, javaClass)
    }
}
