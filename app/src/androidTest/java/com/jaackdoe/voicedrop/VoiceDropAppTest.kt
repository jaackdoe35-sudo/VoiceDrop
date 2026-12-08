package com.jaackdoe.voicedrop

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceDropAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyLibraryScreenShowsExpectedContent() {
        composeRule.setContent { VoiceDropTheme { VoiceDropApp() } }
        composeRule.onNodeWithText("VoiceDrop").assertIsDisplayed()
        composeRule.onNodeWithText("Your greeting library").assertIsDisplayed()
        composeRule.onNodeWithText("Your library is empty").assertIsDisplayed()
    }
}
