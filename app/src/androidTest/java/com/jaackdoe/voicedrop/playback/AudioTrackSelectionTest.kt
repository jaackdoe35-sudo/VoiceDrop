package com.jaackdoe.voicedrop.playback

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.jaackdoe.voicedrop.audioTrackOptionsFrom
import com.jaackdoe.voicedrop.selectAudioTrackParameters
import com.jaackdoe.voicedrop.shouldRejectMediaWithoutPlayableAudio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class AudioTrackSelectionTest {
    @Test
    fun eachSupportedLogicalAudioGroupIsPresentedAsOneChoice() {
        val english = group(
            TrackGroup(
                "english",
                audioFormat(language = "en", label = "English", bitrate = 64_000),
                audioFormat(language = "en", label = "English", bitrate = 96_000)
            ),
            support = intArrayOf(C.FORMAT_HANDLED, C.FORMAT_HANDLED),
            selected = booleanArrayOf(false, true)
        )
        val video = group(
            TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()),
            support = intArrayOf(C.FORMAT_HANDLED),
            selected = booleanArrayOf(false)
        )
        val spanish = group(
            TrackGroup("spanish", audioFormat(language = "es", label = "Spanish")),
            support = intArrayOf(C.FORMAT_HANDLED),
            selected = booleanArrayOf(false)
        )

        val options = audioTrackOptionsFrom(Tracks(listOf(english, video, spanish)))

        assertEquals("One choice per logical audio group", 2, options.size)
        assertEquals(listOf("English", "Spanish"), options.map { it.title })
        assertEquals(listOf(listOf(0, 1), listOf(0)), options.map { it.trackIndices })
        assertTrue("Selected state should reflect the active group", options.first().selected)
        assertFalse("Unselected language should not appear selected", options.last().selected)
    }

    @Test
    fun selectingOneLanguageClearsPreviousAudioOverrides() {
        val oldGroup = TrackGroup("old", audioFormat(language = "fr", label = "French"))
        val newGroup = TrackGroup("new", audioFormat(language = "en", label = "English"))
        val option = audioTrackOptionsFrom(
            Tracks(listOf(group(newGroup, intArrayOf(C.FORMAT_HANDLED), booleanArrayOf(false))))
        ).single()
        val startingParameters = TrackSelectionParameters.DEFAULT.buildUpon()
            .addOverride(TrackSelectionOverride(oldGroup, 0))
            .build()

        val selectedParameters = selectAudioTrackParameters(startingParameters, option)

        assertEquals("Only the requested audio group should remain overridden", 1, selectedParameters.overrides.size)
        val override = selectedParameters.overrides.values.single()
        assertEquals(newGroup, override.mediaTrackGroup)
        assertEquals(listOf(0), override.trackIndices)
    }

    @Test
    fun unsupportedAudioAndVideoOnlySourcesAreRejectedOnlyAfterPreparation() {
        val unsupportedAudio = group(
            TrackGroup("unsupported-audio", audioFormat(language = "en", label = "English")),
            support = intArrayOf(C.FORMAT_UNSUPPORTED_TYPE),
            selected = booleanArrayOf(false)
        )
        val video = group(
            TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()),
            support = intArrayOf(C.FORMAT_HANDLED),
            selected = booleanArrayOf(false)
        )
        val tracks = Tracks(listOf(unsupportedAudio, video))

        assertTrue(audioTrackOptionsFrom(tracks).isEmpty())
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_READY, tracks))
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_ENDED, tracks))
        assertFalse(shouldRejectMediaWithoutPlayableAudio(Player.STATE_BUFFERING, tracks))
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_READY, Tracks.EMPTY))
        assertTrue(shouldRejectMediaWithoutPlayableAudio(Player.STATE_ENDED, Tracks.EMPTY))
    }

    private fun audioFormat(language: String, label: String, bitrate: Int = 64_000): Format =
        Format.Builder()
            .setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setLanguage(language)
            .setLabel(label)
            .setAverageBitrate(bitrate)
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
