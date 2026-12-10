package com.jaackdoe.voicedrop.playback

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpeechClaritySettingsTest {
    @Test
    fun speechClarityDefaultsOffAndPersistsUserChoice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("playback_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        assertFalse(SpeechClaritySettings.load(context))
        SpeechClaritySettings.setEnabled(context, true)
        assertTrue(SpeechClaritySettings.load(context))
        SpeechClaritySettings.setEnabled(context, false)
        assertFalse(SpeechClaritySettings.load(context))
    }
}
