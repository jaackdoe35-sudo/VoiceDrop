package com.jaackdoe.voicedrop.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.common.util.UnstableApi
import java.io.File

/**
 * Audio-only playback policy. No video surface is ever attached and video tracks
 * are disabled before a media item is prepared.
 */
@OptIn(UnstableApi::class)
class AudioOnlyPlayer(context: Context) {
    private val speechClarityProcessor = SpeechClarityAudioProcessor()
    private val renderersFactory = object : DefaultRenderersFactory(context.applicationContext) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
            enableOffload: Boolean
        ): AudioSink? {
            // The processor chain requires PCM. Float output and offload are disabled
            // so the optional speech preset is always applied when the user enables it.
            return DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setOffloadMode(DefaultAudioSink.OFFLOAD_MODE_DISABLED)
                .setAudioProcessors(arrayOf(speechClarityProcessor))
                .build()
        }
    }

    init {
        SpeechClaritySettings.load(context)
    }

    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext, renderersFactory)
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
        player.stop()
        player.clearMediaItems()
    }

    fun release() = player.release()
}

/** Shared, directly testable policy: video tracks must never be selected. */
internal fun audioOnlyTrackSelectionParameters(
    parameters: TrackSelectionParameters
): TrackSelectionParameters = parameters.buildUpon()
    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
    .build()

/** Returns parameters selecting exactly one supported track from an audio group. */
@OptIn(UnstableApi::class)
internal fun audioTrackSelectionParameters(
    parameters: TrackSelectionParameters,
    group: TrackGroup,
    trackIndex: Int
): TrackSelectionParameters {
    require(trackIndex in 0 until group.length) { "Audio track index is outside the group." }
    return parameters.buildUpon()
        .setOverrideForType(TrackSelectionOverride(group, listOf(trackIndex)))
        .build()
}

/** True only when the current timeline exposes at least one supported audio track. */
@OptIn(UnstableApi::class)
internal fun hasPlayableAudioTrack(tracks: Tracks): Boolean = tracks.groups.any { group ->
    group.type == C.TRACK_TYPE_AUDIO && (0 until group.length).any { group.isTrackSupported(it) }
}
