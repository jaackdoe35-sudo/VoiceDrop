package com.jaackdoe.voicedrop.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.Player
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

    /**
     * Removing the task is an explicit stop action. Moving VoiceDrop to the background
     * for split-screen is not task removal, so ordinary background playback continues.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        clearPlaybackForTaskRemoval(audioOnlyPlayer.player)
        // System media controllers may still be bound. Release the session first so
        // they are disconnected before the service is asked to stop.
        val session = mediaSession
        mediaSession = null
        session?.release()
        stopSelf()
    }

    override fun onDestroy() {
        // The player is owned by this service. The session may already have been
        // released by onTaskRemoved; otherwise detach it after releasing the player.
        audioOnlyPlayer.release()
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}

/** Ensures a dismissed app task cannot leave its media session playing indefinitely. */
internal fun clearPlaybackForTaskRemoval(player: Player) {
    player.playWhenReady = false
    player.stop()
    player.clearMediaItems()
}
