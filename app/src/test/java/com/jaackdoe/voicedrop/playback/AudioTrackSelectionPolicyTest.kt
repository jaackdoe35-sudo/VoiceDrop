package com.jaackdoe.voicedrop.playback

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.jaackdoe.voicedrop.audioTrackOptionsFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

@OptIn(UnstableApi::class)
class AudioTrackSelectionPolicyTest {
    @Test
    fun eachLogicalLanguageGroupIsPresentedOnceWithAllSupportedRepresentations() {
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
        assertTrue("The active language group should be marked selected", options.first().selected)
        assertFalse("The inactive language group must not be marked selected", options.last().selected)
    }

    @Test
    fun unsupportedAudioGroupsAreNotOfferedAndDoNotCountAsPlayable() {
        val unsupportedAudio = group(
            TrackGroup("unsupported", audioFormat(language = "en", label = "English")),
            support = intArrayOf(C.FORMAT_UNSUPPORTED_TYPE),
            selected = booleanArrayOf(false)
        )
        val tracks = Tracks(listOf(unsupportedAudio))

        assertTrue(audioTrackOptionsFrom(tracks).isEmpty())
        assertFalse(hasPlayableAudioTrack(tracks))
        assertFalse(hasPlayableAudioTrack(Tracks.EMPTY))
    }

    @Test
    fun selectingAnAudioGroupReplacesPreviousAudioOverrideButKeepsAdaptiveIndices() {
        val oldGroup = TrackGroup("old", audioFormat(language = "fr", label = "French"))
        val newGroup = TrackGroup(
            "new",
            audioFormat(language = "en", label = "English", bitrate = 64_000),
            audioFormat(language = "en", label = "English", bitrate = 96_000)
        )
        val selectedOption = audioTrackOptionsFrom(
            Tracks(
                listOf(
                    group(
                        newGroup,
                        support = intArrayOf(C.FORMAT_HANDLED, C.FORMAT_HANDLED),
                        selected = booleanArrayOf(false, false)
                    )
                )
            )
        ).single()
        val startingParameters = TrackSelectionParameters.DEFAULT.buildUpon()
            .addOverride(TrackSelectionOverride(oldGroup, listOf(0)))
            .build()

        val result = audioTrackSelectionParameters(
            startingParameters,
            selectedOption.group.mediaTrackGroup,
            selectedOption.trackIndices
        )

        assertEquals("Only the selected audio group should remain overridden", 1, result.overrides.size)
        val override = result.overrides.values.single()
        assertEquals(newGroup, override.mediaTrackGroup)
        assertEquals(listOf(0, 1), override.trackIndices)
    }

    @Test
    fun emptyDuplicateOrOutOfRangeTrackIndicesAreRejected() {
        val group = TrackGroup("english", audioFormat(language = "en", label = "English"))

        assertThrows(IllegalArgumentException::class.java) {
            audioTrackSelectionParameters(TrackSelectionParameters.DEFAULT, group, emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            audioTrackSelectionParameters(TrackSelectionParameters.DEFAULT, group, listOf(0, 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            audioTrackSelectionParameters(TrackSelectionParameters.DEFAULT, group, listOf(1))
        }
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
