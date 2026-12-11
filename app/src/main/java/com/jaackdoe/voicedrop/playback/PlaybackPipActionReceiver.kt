package com.jaackdoe.voicedrop.playback

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import java.util.concurrent.Executor

/**
 * Handles the system PiP window's audio controls through the existing media session.
 * This does not create or render a video surface.
 */
class PlaybackPipActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_PLAY && action != ACTION_PAUSE) return

        val pendingResult = goAsync()
        val token = SessionToken(
            context,
            ComponentName(context, VoiceDropPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                when (action) {
                    ACTION_PLAY -> controller.play()
                    ACTION_PAUSE -> controller.pause()
                }
            } catch (_: Exception) {
                // The media session may be shutting down; the next app interaction reconnects.
            } finally {
                MediaController.releaseFuture(future)
                pendingResult.finish()
            }
        }, Executor { command -> Handler(Looper.getMainLooper()).post(command) })
    }

    companion object {
        const val ACTION_PLAY = "com.jaackdoe.voicedrop.action.PIP_PLAY"
        const val ACTION_PAUSE = "com.jaackdoe.voicedrop.action.PIP_PAUSE"
    }
}
