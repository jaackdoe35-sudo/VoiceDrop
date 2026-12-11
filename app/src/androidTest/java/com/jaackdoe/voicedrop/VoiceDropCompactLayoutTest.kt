package com.jaackdoe.voicedrop

import android.content.res.Configuration
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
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

    @Test
    fun shortAvailableViewportUsesCompactPlayerEvenWhenDeviceConfigurationIsTall() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val preferences = context.getSharedPreferences("playback_state", 0)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "constrained-viewport-greeting.wav")
                .appendQueryParameter("mime", "audio/wav")
                .appendQueryParameter(
                    "data",
                    Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP)
                )
                .build()
        )
        preferences.edit().putString("selected_media_id", imported.id).commit()
        val tallDeviceConfiguration = Configuration().apply {
            screenWidthDp = 400
            screenHeightDp = 900
        }

        try {
            composeRule.setContent {
                CompositionLocalProvider(LocalConfiguration provides tallDeviceConfiguration) {
                    VoiceDropTheme {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxWidth().height(500.dp)) {
                                VoiceDropApp()
                            }
                        }
                    }
                }
            }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Play selected").fetchSemanticsNodes().isNotEmpty()
            }

            composeRule.onNodeWithText("Import audio or video").assertIsDisplayed()
            composeRule.onNodeWithText("Play selected").assertIsDisplayed()
            composeRule.onNodeWithText("Volume").assertIsDisplayed()
            assertTrue(
                "The full-height playback volume slider must be replaced in a short available viewport",
                composeRule.onAllNodesWithText("Playback volume").fetchSemanticsNodes().isEmpty()
            )

            composeRule.onNodeWithText("Volume").performClick()
            composeRule.onNodeWithText("Playback volume").assertIsDisplayed()
        } finally {
            preferences.edit().remove("selected_media_id").commit()
            repository.delete(imported)
        }
    }

}
