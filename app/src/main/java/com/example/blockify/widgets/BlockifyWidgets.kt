package com.example.blockify.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.example.blockify.MainActivity
import com.example.blockify.R
import com.example.blockify.data.AppThemeId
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

    fun updateAll(context: Context, snapshot: NowPlayingSnapshot = PlaybackBus.snapshot.value) {
        try {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val theme = AppThemeId.fromId(snapshot.themeId)
            val accent = try {
                Color.parseColor(theme.accentHex)
            } catch (_: Exception) {
                0xFFA8F5C8.toInt()
            }

            updateProvider(context, manager, MiniPlayerWidget::class.java) {
                buildMiniPlayerViews(context, snapshot, accent)
            }
            updateProvider(context, manager, MusicBarWidget::class.java) {
                buildMusicBarViews(context, snapshot, accent)
            }
            updateProvider(context, manager, NowPlayingCardWidget::class.java) {
                buildNowPlayingViews(context, snapshot, accent)
            }
            updateProvider(context, manager, AdShieldStatsWidget::class.java) {
                buildAdShieldViews(context, snapshot, accent)
            }
            updateProvider(context, manager, ControlPillWidget::class.java) {
                buildControlPillViews(context, snapshot, accent)
            }
        } catch (_: Exception) {
            // Safe fallback if launcher widget binder is unavailable
        }
    }

    private fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        cls: Class<out AppWidgetProvider>,
        builder: () -> RemoteViews
    ) {
        try {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                val views = builder()
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        } catch (_: Exception) {
            // Avoid crashing if a single widget instance fails IPC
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

    /**
     * Always binds the real song cover bitmap (never the app icon).
     * Uses a minimal vinyl disc silhouette until a track cover loads.
     */
    private fun bindArtwork(views: RemoteViews, snapshot: NowPlayingSnapshot) {
        val bmp = snapshot.artworkBitmap
        if (bmp != null && !bmp.isRecycled) {
            views.setImageViewBitmap(R.id.widget_art, bmp)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.ic_cover_placeholder)
        }
    }

    private fun buildMiniPlayerViews(
        context: Context,
        snapshot: NowPlayingSnapshot,
        accent: Int
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_mini_player).apply {
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, if (snapshot.isAdMuted) "Ad muted" else snapshot.artist)
            setImageViewResource(
                R.id.widget_btn_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorStateList(R.id.widget_btn_play_pause, "setBackgroundTintList", ColorStateList.valueOf(accent))
            }
            bindArtwork(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 201)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_next,
                actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 202)
            )
        }
    }

    private fun buildMusicBarViews(
        context: Context,
        snapshot: NowPlayingSnapshot,
        accent: Int
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_music_bar).apply {
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, if (snapshot.isAdMuted) "Ad muted" else snapshot.artist)
            setTextViewText(R.id.widget_shield_badge, snapshot.blockedCount.toString())
            setTextColor(R.id.widget_shield_badge, accent)
            setImageViewResource(
                R.id.widget_btn_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorStateList(R.id.widget_btn_play_pause, "setBackgroundTintList", ColorStateList.valueOf(accent))
            }
            bindArtwork(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(
                R.id.widget_btn_prev,
                actionIntent(context, WidgetActionReceiver.ACTION_PREV, 211)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 212)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_next,
                actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 213)
            )
        }
    }

    private fun buildNowPlayingViews(
        context: Context,
        snapshot: NowPlayingSnapshot,
        accent: Int
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_now_playing_card).apply {
            val badge = when {
                snapshot.isAdMuted -> "AD BREAK MUTED"
                snapshot.isShieldActive -> "AD-FREE • ${snapshot.blockedCount} BLOCKED"
                else -> "SHIELD PAUSED"
            }
            setTextViewText(R.id.widget_shield_badge, badge)
            setTextColor(R.id.widget_shield_badge, accent)
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_artist, snapshot.artist)
            setProgressBar(R.id.widget_progress, 100, snapshot.progressPercent, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorStateList(R.id.widget_progress, "setProgressTintList", ColorStateList.valueOf(accent))
            }
            setImageViewResource(
                R.id.widget_btn_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorStateList(R.id.widget_btn_play_pause, "setBackgroundTintList", ColorStateList.valueOf(accent))
            }
            bindArtwork(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(
                R.id.widget_btn_prev,
                actionIntent(context, WidgetActionReceiver.ACTION_PREV, 221)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 222)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_next,
                actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 223)
            )
        }
    }

    private fun buildAdShieldViews(
        context: Context,
        snapshot: NowPlayingSnapshot,
        accent: Int
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_ad_shield_stats).apply {
            bindArtwork(this, snapshot)
            setTextViewText(R.id.widget_title, snapshot.title.ifBlank { "Ad Shield" })
            setTextViewText(R.id.widget_blocked_count, snapshot.blockedCount.toString())
            setTextColor(R.id.widget_blocked_count, accent)
            setTextViewText(R.id.widget_shield_status, if (snapshot.isShieldActive) "ON" else "OFF")
            setTextColor(R.id.widget_shield_status, accent)
            setTextViewText(
                R.id.widget_btn_toggle_shield,
                if (snapshot.isShieldActive) "Shield Active" else "Shield Paused"
            )
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(
                R.id.widget_btn_toggle_shield,
                actionIntent(context, WidgetActionReceiver.ACTION_TOGGLE_SHIELD, 231)
            )
        }
    }

    private fun buildControlPillViews(
        context: Context,
        snapshot: NowPlayingSnapshot,
        accent: Int
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.widget_control_pill).apply {
            setImageViewResource(
                R.id.widget_btn_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorStateList(R.id.widget_btn_play_pause, "setBackgroundTintList", ColorStateList.valueOf(accent))
            }
            bindArtwork(this, snapshot)
            setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            setOnClickPendingIntent(
                R.id.widget_btn_prev,
                actionIntent(context, WidgetActionReceiver.ACTION_PREV, 241)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 242)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_next,
                actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 243)
            )
        }
    }
}

class MiniPlayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BlockifyWidgetUpdater.updateAll(context)
    }
}

class MusicBarWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BlockifyWidgetUpdater.updateAll(context)
    }
}

class NowPlayingCardWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BlockifyWidgetUpdater.updateAll(context)
    }
}

class AdShieldStatsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BlockifyWidgetUpdater.updateAll(context)
    }
}

class ControlPillWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        BlockifyWidgetUpdater.updateAll(context)
    }
}
