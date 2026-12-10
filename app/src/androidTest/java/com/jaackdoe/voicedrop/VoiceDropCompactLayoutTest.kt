package com.jaackdoe.voicedrop

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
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
    fun compactSplitScreenWindowKeepsImportActionVisible() {
        val compactConfiguration = Configuration().apply {
            screenWidthDp = 360
            screenHeightDp = 540
        }

        composeRule.setContent {
            CompositionLocalProvider(LocalConfiguration provides compactConfiguration) {
                VoiceDropTheme { VoiceDropApp(connectPlaybackController = false) }
            }
        }

        composeRule.onAllNodesWithText("Playback connection: Playback lifecycle unavailable.").assertCountEquals(0)
        composeRule.onNodeWithText("VoiceDrop").assertIsDisplayed()
        composeRule.onNodeWithText("Import audio or video").assertIsDisplayed()
        composeRule.onNodeWithText("Play selected").assertIsDisplayed()
        composeRule.onNodeWithText("Experimental speech EQ").assertIsDisplayed()
        composeRule.onNodeWithTag("playback-seek-slider").assertIsDisplayed()
        composeRule.onNodeWithTag("playback-volume-slider").assertIsDisplayed()
        composeRule.onAllNodesWithText("Your greeting library").assertCountEquals(0)
    }
}
