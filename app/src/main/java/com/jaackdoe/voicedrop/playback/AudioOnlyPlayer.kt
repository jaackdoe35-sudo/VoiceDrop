package com.jaackdoe.voicedrop.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

/** Audio-only player: video tracks are disabled and no video surface is attached. */
class AudioOnlyPlayer(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build().apply {
        trackSelectionParameters = trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()
    }

    fun play(file: File) {
        player.setMediaItem(PlayerMediaItem.fromUri(Uri.fromFile(file)))
        player.prepare()
        player.playWhenReady = true
    }

    fun pause() = player.pause()
    fun resume() = player.play()
    fun stop() { player.stop(); player.clearMediaItems() }
    fun release() = player.release()
}
