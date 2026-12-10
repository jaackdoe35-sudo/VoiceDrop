package com.jaackdoe.voicedrop.playback

import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(UnstableApi::class)
class AudioTrackSelectionPolicyInstrumentedTest {
    @Test
    fun selectsOnlyRequestedAudioTrack() {
        val english = Format.Builder()
            .setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setLanguage("en")
            .build()
        val french = Format.Builder()
            .setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setLanguage("fr")
            .build()
        val group = TrackGroup("voice-languages", english, french)

        val selected = audioTrackSelectionParameters(
            TrackSelectionParameters.DEFAULT,
            group,
            trackIndices = listOf(1)
        )
        val override = selected.overrides[group]

        assertNotNull(override)
        assertEquals(listOf(1), override?.trackIndices)
    }

    @Test
    fun rejectsOutOfRangeTrackIndex() {
        val format = Format.Builder().setSampleMimeType(MimeTypes.AUDIO_AAC).build()
        val group = TrackGroup("single-audio-track", format)

        assertThrows(IllegalArgumentException::class.java) {
            audioTrackSelectionParameters(TrackSelectionParameters.DEFAULT, group, listOf(1))
        }
    }
}
