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

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // PiP actions arrive as service PendingIntents. Handle them here rather than
        // binding a MediaController from a BroadcastReceiver, which Android forbids.
        val result = super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_PIP_PLAY -> audioOnlyPlayer.player.play()
            ACTION_PIP_PAUSE -> audioOnlyPlayer.player.pause()
        }
        return result
    }

    // Keep Media3's default task-removal policy: ongoing foreground playback is
    // retained; inactive playback is stopped by MediaSessionService itself.

    companion object {
        const val ACTION_PIP_PLAY = "com.jaackdoe.voicedrop.action.PIP_PLAY"
        const val ACTION_PIP_PAUSE = "com.jaackdoe.voicedrop.action.PIP_PAUSE"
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

