package com.jaackdoe.voicedrop.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class AudioOnlyTrackPolicyTest {
    @Test
    fun disablesVideoWithoutDisablingAudio() {
        val result = audioOnlyTrackSelectionParameters(TrackSelectionParameters.DEFAULT)

        assertTrue(C.TRACK_TYPE_VIDEO in result.disabledTrackTypes)
        assertFalse(C.TRACK_TYPE_AUDIO in result.disabledTrackTypes)
    }

    @Test
    fun preservesOtherTrackSelectionSettings() {
        val original = TrackSelectionParameters.DEFAULT
            .buildUpon()
            .setPreferredAudioLanguage("en")
            .build()

        val result = audioOnlyTrackSelectionParameters(original)

        assertTrue(C.TRACK_TYPE_VIDEO in result.disabledTrackTypes)
        assertTrue(result.preferredAudioLanguages.contains("en"))
    }
}
