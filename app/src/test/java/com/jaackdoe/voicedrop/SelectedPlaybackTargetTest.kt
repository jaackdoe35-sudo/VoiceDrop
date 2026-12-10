package com.jaackdoe.voicedrop

import androidx.media3.common.Player
import com.jaackdoe.voicedrop.data.MediaItem
import com.jaackdoe.voicedrop.data.MediaKind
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
    @Test
    fun restoredSessionMediaIdResolvesOnlyAfterLibraryIsLoaded() {
        val greeting = MediaItem(
            id = "greeting-a",
            title = "Welcome",
            fileName = "welcome.mp3",
            storedName = "00000000-0000-0000-0000-000000000001.mp3",
            mimeType = "audio/mpeg",
            kind = MediaKind.AUDIO
        )

        assertTrue(selectedLibraryIdForMedia("greeting-a", emptyList()) == null)
        assertTrue(selectedLibraryIdForMedia("missing", listOf(greeting)) == null)
        assertTrue(selectedLibraryIdForMedia("greeting-a", listOf(greeting)) == "greeting-a")
        assertTrue(selectedLibraryIdForMedia(null, listOf(greeting)) == null)
    }

}
