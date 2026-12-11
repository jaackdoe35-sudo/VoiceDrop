package com.jaackdoe.voicedrop.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.jaackdoe.voicedrop.MainActivity

/**
 * Owns playback independently of the Compose screen. Media3 promotes this service
 * while playback is active and supplies the platform media notification.
 */
class VoiceDropPlaybackService : MediaSessionService() {
    private lateinit var audioOnlyPlayer: AudioOnlyPlayer
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        audioOnlyPlayer = AudioOnlyPlayer(this)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, audioOnlyPlayer.player)
            .setSessionActivity(openAppIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    // Keep Media3's default task-removal policy: ongoing foreground playback is
    // retained; inactive playback is stopped by MediaSessionService itself.

    override fun onDestroy() {
        // The player is owned by this service. The session may already have been
        // released by onTaskRemoved; otherwise detach it after releasing the player.
        audioOnlyPlayer.release()
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}

