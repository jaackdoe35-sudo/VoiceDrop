package com.jaackdoe.voicedrop

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceDropCompactLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactSplitScreenKeepsMediaSelectionAndPlayerVisible() {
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
        composeRule.onNodeWithText("Choose audio or video").assertIsDisplayed()
        composeRule.onNodeWithText("No media selected").assertIsDisplayed()
        composeRule.onNodeWithText("Select a file above").assertIsDisplayed()
    }
}
