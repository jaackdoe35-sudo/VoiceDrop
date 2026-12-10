package com.jaackdoe.voicedrop.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.jaackdoe.voicedrop.MainActivity

/**
 * Owns playback independently of the Compose screen. Media3 publishes the
 * platform media notification while playback is active.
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
     * Removing the app task is an explicit stop action. Moving VoiceDrop to the
     * background for split-screen is not task removal, so playback continues there.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        audioOnlyPlayer.stop()
        // Releasing the session disconnects external media controllers before
        // the service is asked to stop.
        val session = mediaSession
        mediaSession = null
        session?.release()
        stopSelf()
    }

    override fun onDestroy() {
        // Release the owned player before detaching the session from it. The
        // task-removal path may already have released the session.
        val session = mediaSession
        mediaSession = null
        audioOnlyPlayer.release()
        session?.release()
        super.onDestroy()
    }
}
