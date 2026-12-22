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
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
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
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        PlaybackBus.init(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(this, notificationManager)

        val mediaButtonReceiver = ComponentName(this, WidgetActionReceiver::class.java)
        val mediaButtonIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
            component = mediaButtonReceiver
        }
        val mediaButtonPending = PendingIntent.getBroadcast(
            this,
            199,
            mediaButtonIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession(this, "SpotiAmanMediaSession").apply {
            setPlaybackToLocal(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { setMediaButtonBroadcastReceiver(mediaButtonReceiver) }
            } else {
                @Suppress("DEPRECATION")
                runCatching { setMediaButtonReceiver(mediaButtonPending) }
            }
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = dispatchAndRefresh(MediaCommand.Play)
                override fun onPause() = dispatchAndRefresh(MediaCommand.Pause)
                override fun onStop() = dispatchAndRefresh(MediaCommand.Pause)
                override fun onSkipToNext() = dispatchAndRefresh(MediaCommand.Next)
                override fun onSkipToPrevious() = dispatchAndRefresh(MediaCommand.Previous)
                override fun onSeekTo(pos: Long) = dispatchAndRefresh(MediaCommand.SeekTo(pos))
                override fun onFastForward() =
                    dispatchAndRefresh(MediaCommand.SeekTo(PlaybackBus.snapshot.value.positionMs + 10_000L))
                override fun onRewind() =
                    dispatchAndRefresh(MediaCommand.SeekTo((PlaybackBus.snapshot.value.positionMs - 10_000L).coerceAtLeast(0L)))
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (keyEvent?.action != KeyEvent.ACTION_DOWN) return super.onMediaButtonEvent(mediaButtonIntent)
                    return when (keyEvent.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PLAY -> { dispatchAndRefresh(MediaCommand.Play); true }
                        KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_STOP -> { dispatchAndRefresh(MediaCommand.Pause); true }
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> { dispatchAndRefresh(MediaCommand.PlayPause); true }
                        KeyEvent.KEYCODE_MEDIA_NEXT -> { dispatchAndRefresh(MediaCommand.Next); true }
                        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { dispatchAndRefresh(MediaCommand.Previous); true }
                        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { onFastForward(); true }
                        KeyEvent.KEYCODE_MEDIA_REWIND -> { onRewind(); true }
                        else -> super.onMediaButtonEvent(mediaButtonIntent)
                    }
                }
            })
            isActive = true
        }
    }

    private fun dispatchAndRefresh(command: MediaCommand) {
        PlaybackBus.dispatch(command)
        val snap = PlaybackBus.snapshot.value
        updateMediaSession(snap)
        updateWakeLock(snap.isPlaying)
        if (canPostNotifications(this)) {
            runCatching {
                notificationManager.notify(
                    NOTIFICATION_ID,
                    buildNotification(this, snap)
                )
            }
        }
        BlockifyWidgetUpdater.updateAll(this, snap)
        manageWaveLoop(snap.isPlaying)
    }

    private fun updateWakeLock(isPlaying: Boolean) {
        try {
            if (isPlaying) {
                if (wakeLock == null) {
                    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                    wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SpotiAman:PlaybackWakeLock")
                        ?.apply { setReferenceCounted(false) }
                }
                if (wakeLock?.isHeld == false) {
                    wakeLock?.acquire(4 * 60 * 60 * 1000L)
                }
            } else {
                if (wakeLock?.isHeld == true) {
                    wakeLock?.release()
                }
            }
        } catch (_: Exception) {
            // Safe fallback if OEM restricts wake locks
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
        val notification = buildNotification(this, snapshot)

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
        updateWakeLock(snapshot.isPlaying)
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
                delay(2500L)
                val snap = PlaybackBus.snapshot.value
                if (!snap.isPlaying) break
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                val interactive = pm?.isInteractive ?: true
                if (interactive && hasAnyPinnedWidget(this@BlockifyMediaService)) {
                    PlaybackBus.advancePosition(2500L)
                    BlockifyWidgetUpdater.updateProgressOnly(this@BlockifyMediaService, PlaybackBus.snapshot.value)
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
        val speed = if (snapshot.isPlaying) 1f else 0f
        val playbackState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_STOP or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_SEEK_TO or
                    PlaybackState.ACTION_FAST_FORWARD or
                    PlaybackState.ACTION_REWIND
            )
            .setState(stateCode, snapshot.positionMs, speed, SystemClock.elapsedRealtime())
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
        updateWakeLock(false)
        serviceScope.cancel()
        mediaSession.isActive = false
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "spotiaman_media_player_v3"
        private const val PREV_CHANNEL_ID = "spotiaman_media_player_v2"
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
            runCatching { manager.deleteNotificationChannel(PREV_CHANNEL_ID) }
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
            snapshot: NowPlayingSnapshot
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
            val playPauseActionName = if (snapshot.isPlaying) {
                WidgetActionReceiver.ACTION_PAUSE
            } else {
                WidgetActionReceiver.ACTION_PLAY
            }
            val playPausePending = actionPendingIntent(context, playPauseActionName, 102)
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

            // Intentionally omit setMediaSession() on MediaStyle so Android 11–16 SystemUI keeps
            // these controls as a regular notification in the shade (and on the lock screen via
            // VISIBILITY_PUBLIC) instead of moving them exclusively into the QS/lock-screen carousel.
            // The active MediaSession on this service still handles Bluetooth & headset controls.
            val style = Notification.MediaStyle()
                .setShowActionsInCompactView(0, 1, 2)

            val builder = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_music)
                .setContentTitle(snapshot.title)
                .setContentText(snapshot.artist)
                .setCategory(Notification.CATEGORY_TRANSPORT)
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

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            }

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
                    val notification = buildNotification(appCtx, PlaybackBus.snapshot.value)
                    manager.notify(NOTIFICATION_ID, notification)
                } catch (_: Exception) {
                    // Gracefully skip if system blocks notification
                }
            }
        }
    }
}
