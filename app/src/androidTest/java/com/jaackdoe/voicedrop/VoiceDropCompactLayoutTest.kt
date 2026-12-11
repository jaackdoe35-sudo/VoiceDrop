package com.jaackdoe.voicedrop

import android.content.res.Configuration
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.data.TestMediaProvider
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceDropCompactLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactSplitScreenWindowKeepsImportActionVisible() {
        val compactConfiguration = Configuration().apply {
            screenWidthDp = 360
            screenHeightDp = 540
        }

        composeRule.setContent {
            CompositionLocalProvider(LocalConfiguration provides compactConfiguration) {
                VoiceDropTheme { VoiceDropApp() }
            }
        }

        composeRule.onNodeWithText("VoiceDrop").assertIsDisplayed()
        composeRule.onNodeWithText("Import audio or video").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Your greeting library").fetchSemanticsNodes().isEmpty())
    }
    @Test
    fun compactWindowKeepsPlayerActionsVisibleAndMovesVolumeToDialog() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val preferences = context.getSharedPreferences("playback_state", 0)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "compact-layout-greeting.wav")
                .appendQueryParameter("mime", "audio/wav")
                .appendQueryParameter(
                    "data",
                    Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP)
                )
                .build()
        )
        preferences.edit().putString("selected_media_id", imported.id).commit()
        val compactConfiguration = Configuration().apply {
            screenWidthDp = 360
            screenHeightDp = 540
        }

        try {
            composeRule.setContent {
                CompositionLocalProvider(LocalConfiguration provides compactConfiguration) {
                    VoiceDropTheme { VoiceDropApp() }
                }
            }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Play selected").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Import audio or video").assertIsDisplayed()
            composeRule.onNodeWithText("Play selected").assertIsDisplayed()
            composeRule.onNodeWithText("Volume").assertIsDisplayed()

            composeRule.onNodeWithText("Volume").performClick()
            composeRule.onNodeWithText("Playback volume").assertIsDisplayed()
            composeRule.onNodeWithText("Done").assertIsDisplayed()
        } finally {
            preferences.edit().remove("selected_media_id").commit()
            repository.delete(imported)
        }
    }

}
