package com.example.blockify.media

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.blockify.MainActivity
import com.example.blockify.R
import com.example.blockify.widgets.AdShieldStatsWidget
import com.example.blockify.widgets.BlockifyWidgetUpdater
import com.example.blockify.widgets.ControlPillWidget
import com.example.blockify.widgets.MiniPlayerWidget
import com.example.blockify.widgets.MusicBarWidget
import com.example.blockify.widgets.NowPlayingCardWidget
import com.example.blockify.widgets.WidgetActionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Native Android MediaStyle foreground Notification Player backed by MediaSession.
 * Displays strictly song information: cover art, title, artist, album-art gradient tint,
 * live seek bar (native squiggly wave flow on Android 13+), and crisp white playback controls.
 * Also drives the battery-friendly wave-flow animation on pinned home screen widgets while playing.
 */
class BlockifyMediaService : Service() {

    private lateinit var mediaSession: MediaSession
    private lateinit var notificationManager: NotificationManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var waveLoopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        PlaybackBus.init(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(this, notificationManager)

        mediaSession = MediaSession(this, "SpotiAmanMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = PlaybackBus.dispatch(MediaCommand.PlayPause)
                override fun onPause() = PlaybackBus.dispatch(MediaCommand.PlayPause)
                override fun onSkipToNext() = PlaybackBus.dispatch(MediaCommand.Next)
                override fun onSkipToPrevious() = PlaybackBus.dispatch(MediaCommand.Previous)
                override fun onSeekTo(pos: Long) = PlaybackBus.dispatch(MediaCommand.SeekTo(pos))
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopWaveLoop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        PlaybackBus.init(this)
        val snapshot = PlaybackBus.snapshot.value
        updateMediaSession(snapshot)
        val notification = buildNotification(this, snapshot, mediaSession.sessionToken)

        var startedForeground = false
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            startedForeground = true
        } catch (_: Exception) {
            // Fall through to standard notify below
        }

        if (!startedForeground && canPostNotifications(this)) {
            try {
                notificationManager.notify(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
                // Gracefully skip if notification permission is denied
            }
        }

        BlockifyWidgetUpdater.updateAll(this, snapshot)
        manageWaveLoop(snapshot.isPlaying)
        return START_STICKY
    }

    private fun manageWaveLoop(isPlaying: Boolean) {
        if (!isPlaying) {
            stopWaveLoop()
            return
        }
        if (waveLoopJob?.isActive == true) return
        waveLoopJob = serviceScope.launch {
            while (isActive) {
                delay(550L)
                val snap = PlaybackBus.snapshot.value
                if (!snap.isPlaying) break
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val interactive = pm?.isInteractive ?: true
                if (interactive && hasAnyPinnedWidget(this@BlockifyMediaService)) {
                    PlaybackBus.advanceWavePhase(0.62f)
                    val updated = PlaybackBus.snapshot.value
                    BlockifyWidgetUpdater.updateAll(this@BlockifyMediaService, updated)
                }
            }
        }
    }

    private fun stopWaveLoop() {
        waveLoopJob?.cancel()
        waveLoopJob = null
    }

    private fun updateMediaSession(snapshot: NowPlayingSnapshot) {
        val stateCode = if (snapshot.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val playbackState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_SEEK_TO
            )
            .setState(stateCode, snapshot.positionMs, if (snapshot.isPlaying) 1f else 0f)
            .build()
        mediaSession.setPlaybackState(playbackState)

        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snapshot.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, snapshot.artist)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snapshot.durationMs)

        snapshot.artworkBitmap?.takeIf { !it.isRecycled }?.let { art ->
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
        }
        mediaSession.setMetadata(metaBuilder.build())
    }

    override fun onDestroy() {
        stopWaveLoop()
        serviceScope.cancel()
        mediaSession.isActive = false
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "spotiaman_media_player_v2"
        private const val LEGACY_CHANNEL_ID = "blockify_media_channel"
        const val NOTIFICATION_ID = 4401
        const val ACTION_UPDATE = "com.example.blockify.ACTION_MEDIA_UPDATE"
        const val ACTION_STOP = "com.example.blockify.ACTION_MEDIA_STOP"

        fun canPostNotifications(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        private fun ensureChannel(context: Context, manager: NotificationManager) {
            runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }

        private fun buildNotification(
            context: Context,
            snapshot: NowPlayingSnapshot,
            sessionToken: MediaSession.Token?
        ): Notification {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val prevPending = actionPendingIntent(context, WidgetActionReceiver.ACTION_PREV, 101)
            val playPausePending = actionPendingIntent(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 102)
            val nextPending = actionPendingIntent(context, WidgetActionReceiver.ACTION_NEXT, 103)

            val playPauseIconRes = if (snapshot.isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            val playPauseLabel = if (snapshot.isPlaying) "Pause" else "Play"

            val prevAction = Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_widget_prev),
                "Previous",
                prevPending
            ).build()

            val playPauseAction = Notification.Action.Builder(
                Icon.createWithResource(context, playPauseIconRes),
                playPauseLabel,
                playPausePending
            ).build()

            val nextAction = Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_widget_next),
                "Next",
                nextPending
            ).build()

            val style = Notification.MediaStyle()
                .setShowActionsInCompactView(0, 1, 2)
            if (sessionToken != null) {
                style.setMediaSession(sessionToken)
            }

            val builder = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_music)
                .setContentTitle(snapshot.title)
                .setContentText(snapshot.artist)
                .setColor(snapshot.dominantMidColor)
                .setColorized(true)
                .setContentIntent(openPending)
                .setOngoing(snapshot.isPlaying)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(prevAction)
                .addAction(playPauseAction)
                .addAction(nextAction)
                .setStyle(style)

            if (snapshot.durationMs > 0L) {
                builder.setSubText(
                    "${PlaybackBus.formatDurationMs(snapshot.positionMs)} / ${PlaybackBus.formatDurationMs(snapshot.durationMs)}"
                )
            }

            snapshot.artworkBitmap?.takeIf { !it.isRecycled }?.let { art ->
                builder.setLargeIcon(art)
            }
            return builder.build()
        }

        private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, WidgetActionReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun hasAnyPinnedWidget(context: Context): Boolean {
            return try {
                val mgr = AppWidgetManager.getInstance(context) ?: return false
                val classes = arrayOf(
                    MiniPlayerWidget::class.java,
                    MusicBarWidget::class.java,
                    NowPlayingCardWidget::class.java,
                    AdShieldStatsWidget::class.java,
                    ControlPillWidget::class.java
                )
                classes.any { cls ->
                    mgr.getAppWidgetIds(ComponentName(context, cls)).isNotEmpty()
                }
            } catch (_: Exception) {
                false
            }
        }

        fun sync(context: Context) {
            val appCtx = context.applicationContext
            PlaybackBus.init(appCtx)
            val intent = Intent(appCtx, BlockifyMediaService::class.java).apply {
                action = ACTION_UPDATE
            }
            var started = false
            try {
                ContextCompat.startForegroundService(appCtx, intent)
                started = true
            } catch (_: Exception) {
                // Android 12+ may restrict startForegroundService in some states; fall back to direct notify
            }
            if (!started && canPostNotifications(appCtx)) {
                try {
                    val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    ensureChannel(appCtx, manager)
                    val notification = buildNotification(appCtx, PlaybackBus.snapshot.value, null)
                    manager.notify(NOTIFICATION_ID, notification)
                } catch (_: Exception) {
                    // Gracefully skip if system blocks notification
                }
            }
        }
    }
}
