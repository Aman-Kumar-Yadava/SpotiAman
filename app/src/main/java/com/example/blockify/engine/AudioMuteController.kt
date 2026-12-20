package com.example.blockify.engine

import android.content.Context
import android.media.AudioManager

/**
 * Safely mutes/unmutes the media stream when Blockify detects an audio ad break,
 * preserving and restoring the user's exact previous music volume.
 */
class AudioMuteController(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Volatile
    private var isMutedByUs: Boolean = false

    @Volatile
    private var savedVolume: Int = -1

    @Synchronized
    fun muteForAd() {
        if (isMutedByUs) return
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (current > 0) {
            savedVolume = current
            try {
                audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_MUTE,
                    0
                )
                isMutedByUs = true
            } catch (_: SecurityException) {
                // Ignore if device restricts stream muting (e.g., DND policy)
            }
        }
    }

    @Synchronized
    fun unmuteAfterAd() {
        if (!isMutedByUs) return
        try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_UNMUTE,
                0
            )
            if (savedVolume > 0) {
                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                audioManager.setStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    savedVolume.coerceIn(0, max),
                    0
                )
            }
        } catch (_: SecurityException) {
            // Safe fallback
        } finally {
            isMutedByUs = false
            savedVolume = -1
        }
    }

    fun release() {
        unmuteAfterAd()
    }
}
