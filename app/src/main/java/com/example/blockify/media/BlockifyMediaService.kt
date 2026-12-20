package com.example.blockify.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.blockify.MainActivity
import com.example.blockify.R
import com.example.blockify.data.AppThemeId
import com.example.blockify.widgets.BlockifyWidgetUpdater
import com.example.blockify.widgets.WidgetActionReceiver

/**
 * Premium foreground Media Notification Player backed by native MediaSession & MediaStyle.
 * Shows the live SONG COVER IMAGE only (never the app icon), track title, artist,
 * active theme accent, Blockify shield/mute status, seek bar, and live Prev/Play-Pause/Next controls.
 */
class BlockifyMediaService : Service() {

    private lateinit var mediaSession: MediaSession
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createChannel()

        mediaSession = MediaSession(this, "BlockifyMediaSession").apply {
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
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val snapshot = PlaybackBus.snapshot.value
        updateMediaSession(snapshot)
        val notification = buildNotification(snapshot)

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
        } catch (_: Exception) {
            try {
                notificationManager.notify(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
                // Gracefully skip if notification permission is denied or restricted
            }
        }

        BlockifyWidgetUpdater.updateAll(this, snapshot)
        return START_STICKY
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
            .putString(MediaMetadata.METADATA_KEY_ARTIST, buildArtistSubtext(snapshot))
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "Spotify Web")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snapshot.durationMs)

        // Only supply the real song cover bitmap — never fall back to the app icon!
        snapshot.artworkBitmap?.takeIf { !it.isRecycled }?.let { art ->
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
        }
        mediaSession.setMetadata(metaBuilder.build())
    }

    private fun buildArtistSubtext(snapshot: NowPlayingSnapshot): String {
        return when {
            snapshot.isAdMuted -> "Ad muted"
            snapshot.blockedCount > 0 -> "${snapshot.artist} • ${snapshot.blockedCount} blocked"
            else -> snapshot.artist
        }
    }

    private fun buildNotification(snapshot: NowPlayingSnapshot): Notification {
        val theme = AppThemeId.fromId(snapshot.themeId)
        val accentColor = try {
            Color.parseColor(theme.accentHex)
        } catch (_: Exception) {
            0xFFA8F5C8.toInt()
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = actionPendingIntent(WidgetActionReceiver.ACTION_PREV, 101)
        val playPausePending = actionPendingIntent(WidgetActionReceiver.ACTION_PLAY_PAUSE, 102)
        val nextPending = actionPendingIntent(WidgetActionReceiver.ACTION_NEXT, 103)

        val playPauseIcon = if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        val playPauseLabel = if (snapshot.isPlaying) "Pause" else "Play"

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_blockify)
            .setContentTitle(snapshot.title)
            .setContentText(buildArtistSubtext(snapshot))
            .setSubText(if (snapshot.isShieldActive) "Ad-Free" else "Paused")
            .setColor(accentColor)
            .setColorized(true)
            .setContentIntent(openPending)
            .setOngoing(snapshot.isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(Notification.Action.Builder(R.drawable.ic_widget_prev, "Previous", prevPending).build())
            .addAction(Notification.Action.Builder(playPauseIcon, playPauseLabel, playPausePending).build())
            .addAction(Notification.Action.Builder(R.drawable.ic_widget_next, "Next", nextPending).build())
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )

        // Only display song cover image, never the app icon
        snapshot.artworkBitmap?.takeIf { !it.isRecycled }?.let { art ->
            builder.setLargeIcon(art)
        }
        return builder.build()
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, WidgetActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        notificationManager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        mediaSession.isActive = false
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "blockify_media_channel"
        const val NOTIFICATION_ID = 4401
        const val ACTION_UPDATE = "com.example.blockify.ACTION_MEDIA_UPDATE"
        const val ACTION_STOP = "com.example.blockify.ACTION_MEDIA_STOP"

        fun sync(context: Context) {
            val intent = Intent(context, BlockifyMediaService::class.java).apply {
                action = ACTION_UPDATE
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Safe fallback if Android restricts FGS start
            }
        }
    }
}
