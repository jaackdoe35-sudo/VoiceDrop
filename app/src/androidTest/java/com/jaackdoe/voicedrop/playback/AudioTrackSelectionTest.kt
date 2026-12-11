package com.jaackdoe.voicedrop.playback

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.jaackdoe.voicedrop.hasPlayableAudioTrack
import com.jaackdoe.voicedrop.shouldRejectMediaWithoutPlayableAudio
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class AudioTrackAvailabilityTest {
    @Test
    fun detectsPlayableAudioAndIgnoresVideoTracks() {
        val audio = group(
            TrackGroup(audioFormat()),
            support = intArrayOf(C.FORMAT_HANDLED),
            selected = booleanArrayOf(true)
        )
        val video = group(
            TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()),
            support = intArrayOf(C.FORMAT_HANDLED),
            selected = booleanArrayOf(false)
        )
        val tracks = Tracks(listOf(audio, video))

        assertTrue(hasPlayableAudioTrack(tracks))
        assertFalse(
            "Video must not be selected for playback",
            tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && (0 until it.length).any(it::isTrackSelected) }
        )
    }

    @Test
    fun rejectsUnsupportedAudioAndVideoOnlySourcesAfterPreparation() {
        val unsupportedAudio = group(
            TrackGroup(audioFormat()),
            support = intArrayOf(C.FORMAT_UNSUPPORTED_TYPE),
            selected = booleanArrayOf(false)
        )
        val video = group(
            TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()),
            support = intArrayOf(C.FORMAT_HANDLED),
            selected = booleanArrayOf(false)
        )
        val tracks = Tracks(listOf(unsupportedAudio, video))

        assertFalse(hasPlayableAudioTrack(tracks))
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_READY, tracks))
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_ENDED, tracks))
        assertFalse(shouldRejectMediaWithoutPlayableAudio(Player.STATE_BUFFERING, tracks))
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_READY, Tracks.EMPTY))
    }

    private fun audioFormat(): Format =
        Format.Builder()
            .setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setLanguage("en")
            .build()

    private fun group(
        mediaTrackGroup: TrackGroup,
        support: IntArray,
        selected: BooleanArray
    ): Tracks.Group = Tracks.Group(
        mediaTrackGroup,
        /* adaptiveSupported = */ support.size > 1,
        support,
        selected
    )
}
