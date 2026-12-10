package com.jaackdoe.voicedrop.playback

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Owns playback independently of the Compose screen. Media3 promotes this service
 * while playback is active and supplies the platform media notification.
 */
class VoiceDropPlaybackService : MediaSessionService() {
    private lateinit var audioOnlyPlayer: AudioOnlyPlayer
    private lateinit var mediaSession: MediaSession

    override fun onCreate() {
        super.onCreate()
        audioOnlyPlayer = AudioOnlyPlayer(this)
        mediaSession = MediaSession.Builder(this, audioOnlyPlayer.player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        clearPlaybackForTaskRemoval(audioOnlyPlayer.player)
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        audioOnlyPlayer.release()
        mediaSession.release()
        super.onDestroy()
    }
}


/** Ensures a dismissed app task cannot leave its media session playing indefinitely. */
internal fun clearPlaybackForTaskRemoval(player: Player) {
    player.stop()
    player.clearMediaItems()
}
