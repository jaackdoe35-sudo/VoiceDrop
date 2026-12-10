package com.jaackdoe.voicedrop

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectedPlaybackTargetTest {
    @Test
    fun selectingDifferentGreetingLoadsItInsteadOfResumingOldItem() {
        assertTrue(
            shouldLoadSelectedMedia(
                currentMediaId = "greeting-a",
                selectedMediaId = "greeting-b",
                playbackState = Player.STATE_READY
            )
        )
    }

    @Test
    fun sameReadyGreetingCanResumeWithoutReloading() {
        assertFalse(
            shouldLoadSelectedMedia(
                currentMediaId = "greeting-a",
                selectedMediaId = "greeting-a",
                playbackState = Player.STATE_READY
            )
        )
    }

    @Test
    fun idleOrEndedSelectedGreetingIsReloaded() {
        assertTrue(shouldLoadSelectedMedia(null, "greeting-a", Player.STATE_IDLE))
        assertTrue(shouldLoadSelectedMedia("greeting-a", "greeting-a", Player.STATE_ENDED))
    }
}
