package com.jaackdoe.voicedrop.playback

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

    override fun onDestroy() {
        audioOnlyPlayer.release()
        mediaSession.release()
        super.onDestroy()
    }
}
