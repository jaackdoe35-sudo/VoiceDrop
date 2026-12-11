package com.jaackdoe.voicedrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectedPlaybackTargetTest {
    @Test
    fun selectionIsCurrentOnlyWhenItMatchesTheMediaSessionItem() {
        assertTrue(isSelectedMediaCurrent("greeting-a", "greeting-a"))
        assertFalse(isSelectedMediaCurrent("greeting-b", "greeting-a"))
    }

    @Test
    fun missingSelectionOrCurrentItemIsNeverTreatedAsPlaying() {
        assertFalse(isSelectedMediaCurrent(null, "greeting-a"))
        assertFalse(isSelectedMediaCurrent("greeting-a", null))
        assertFalse(isSelectedMediaCurrent(null, null))
    }
}
