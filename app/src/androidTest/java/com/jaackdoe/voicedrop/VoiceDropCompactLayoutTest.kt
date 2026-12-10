package com.jaackdoe.voicedrop

import android.content.res.Configuration
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.data.TestMediaProvider
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import org.junit.Assert.assertEquals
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

    @Test(timeout = 60_000)
    fun compactCategoryAssignmentDialogCanAssignAReachableLibraryItem() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val uri = Uri.Builder()
            .scheme("content")
            .authority(TestMediaProvider.AUTHORITY)
            .appendPath("fixture")
            .appendQueryParameter("name", "compact-greeting.mp3")
            .appendQueryParameter("mime", "audio/mpeg")
            .appendQueryParameter(
                "data",
                Base64.encodeToString(byteArrayOf(5, 6, 7, 8), Base64.NO_WRAP)
            )
            .build()
        val imported = repository.import(uri)

        try {
            val compactConfiguration = Configuration().apply {
                screenWidthDp = 360
                screenHeightDp = 540
            }
            composeRule.setContent {
                CompositionLocalProvider(LocalConfiguration provides compactConfiguration) {
                    VoiceDropTheme { VoiceDropApp(connectPlaybackController = false) }
                }
            }

            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Set category").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(
                "library-item-actions-${imported.id}",
                useUnmergedTree = true
            ).performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy ->
                scrollBy(1_000f, 0f)
            }
            val assignCategoryButton = composeRule.onNodeWithTag("set-category-${imported.id}")
            assignCategoryButton.performScrollTo()
            assignCategoryButton.assertIsDisplayed()
            assignCategoryButton.performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithTag(
                    "assign-category-heading",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty() &&
                    composeRule.onAllNodesWithTag(
                        "assign-category-name",
                        useUnmergedTree = true
                    ).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("assign-category-name")
                .performScrollTo()
                .assertIsDisplayed()
                .performTextInput("Alerts")
            composeRule.onNodeWithTag("assign-category-confirm").performClick()

            composeRule.waitUntil(5_000) {
                repository.items().singleOrNull()?.category == "Alerts"
            }
            assertEquals("Alerts", repository.items().single().category)
        } finally {
            repository.delete(imported)
        }
    }

}
