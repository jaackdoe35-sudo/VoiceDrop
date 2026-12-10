package com.jaackdoe.voicedrop.playback

import androidx.media3.common.Tracks
import org.junit.Assert.assertFalse
import org.junit.Test

class AudioTrackSelectionPolicyTest {
    @Test
    fun emptyTrackListDoesNotCountAsPlayableAudio() {
        assertFalse(hasPlayableAudioTrack(Tracks.EMPTY))
    }
}
