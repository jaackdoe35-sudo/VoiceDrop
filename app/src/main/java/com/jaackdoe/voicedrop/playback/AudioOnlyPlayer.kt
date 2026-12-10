package com.jaackdoe.voicedrop.playback

import androidx.annotation.OptIn
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.Player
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
            enableAudioOutputPlaybackParams: Boolean
        ): AudioSink? {
            // The PCM processor chain is installed and float output is disabled.
            // No audio-offload preference is enabled for this player.
            return DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(false)
                .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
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

    fun stop() = stopAndClearPlayback(player)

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
    trackIndices: List<Int>
): TrackSelectionParameters {
    require(
        trackIndices.isNotEmpty() &&
            trackIndices.distinct().size == trackIndices.size &&
            trackIndices.all { it in 0 until group.length }
    ) { "Audio track selection must contain valid, unique indices." }
    return parameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        .addOverride(TrackSelectionOverride(group, trackIndices))
        .build()
}

/** True only when the current timeline exposes at least one supported audio track. */
@OptIn(UnstableApi::class)
internal fun hasPlayableAudioTrack(tracks: Tracks): Boolean = tracks.groups.any { group ->
    group.type == C.TRACK_TYPE_AUDIO && (0 until group.length).any { group.isTrackSupported(it) }
}
/** A prepared or ended source without a supported audio track must be rejected. */
internal fun shouldRejectMediaWithoutPlayableAudio(
    playbackState: Int,
    tracks: Tracks
): Boolean = (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) &&
    !hasPlayableAudioTrack(tracks)

/** Clears both the play request and queued item when stop is explicit. */
internal fun stopAndClearPlayback(player: Player) {
    player.pause()
    player.stop()
    player.clearMediaItems()
}
