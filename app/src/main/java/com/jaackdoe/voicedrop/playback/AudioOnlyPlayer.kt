package com.jaackdoe.voicedrop.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

/** Shared Media3 player for audio and video, retained by the playback service. */
class AudioOnlyPlayer(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .setAudioAttributes(AudioAttributes.DEFAULT, true)
        .setHandleAudioBecomingNoisy(true)
        .build()
        .apply {
            trackSelectionParameters = audioOnlyTrackSelectionParameters(trackSelectionParameters)
        }

    fun play(file: File) {
        player.setMediaItem(PlayerMediaItem.fromUri(Uri.fromFile(file)))
        player.prepare()
        player.playWhenReady = true
    }

    fun pause() = player.pause()
    fun resume() = player.play()

    fun stop() {
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
    }

    fun release() = player.release()
}

/** Legacy policy helper retained for compatibility tests; the app does not apply it. */
internal fun audioOnlyTrackSelectionParameters(
    parameters: TrackSelectionParameters
): TrackSelectionParameters = parameters.buildUpon()
    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
    .build()
