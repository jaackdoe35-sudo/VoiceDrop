package com.jaackdoe.voicedrop

import android.net.Uri
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.data.TestMediaProvider
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceDropLibraryUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test(timeout = 180_000)
    fun librarySearchAndCategoryAssignmentAreAvailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val uri = Uri.Builder()
            .scheme("content")
            .authority(TestMediaProvider.AUTHORITY)
            .appendPath("fixture")
            .appendQueryParameter("name", "welcome-greeting.mp3")
            .appendQueryParameter("mime", "audio/mpeg")
            .appendQueryParameter("data", Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP))
            .build()
        val imported = repository.import(uri)

        try {
            // Use Compose's isolated host so this library test never starts MainActivity
            // or its playback-service lifecycle. Service behavior has separate tests.
            composeRule.setContent {
                VoiceDropTheme {
                    VoiceDropApp(connectPlaybackController = false)
                }
            }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("welcome-greeting").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithText("Playback connection: Playback lifecycle unavailable.").assertCountEquals(0)
            composeRule.onNodeWithText("welcome-greeting").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Search greetings").performTextInput("not-found")
            composeRule.onNodeWithText("No greetings match these filters.").assertIsDisplayed()
            composeRule.onNodeWithText("Search greetings").performTextClearance()
            composeRule.onNodeWithText("☆").performClick()
            composeRule.onNodeWithText("★").assertIsDisplayed()
            composeRule.onNodeWithText("☆ Favorites").performClick()
            composeRule.onNodeWithText("welcome-greeting").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("★ Favorites on").performClick()
            composeRule.onNodeWithText("Sort: recent").performClick()
            composeRule.onNodeWithText("Title").performClick()
            composeRule.onNodeWithText("Sort: title").assertIsDisplayed()
            composeRule.onNodeWithText("Category name").performTextInput("Sales")
            composeRule.onNodeWithText("Set category").performClick()
            composeRule.onNodeWithText("Sales").assertIsDisplayed()
            composeRule.onNodeWithText("Manage categories").performClick()
            composeRule.onNodeWithTag("rename-category-Sales").assertIsDisplayed()
            composeRule.onNodeWithTag("delete-category-Sales").assertIsDisplayed()
            composeRule.onNodeWithTag("rename-category-Sales").performClick()
            composeRule.onNodeWithText("New category name").performTextClearance()
            composeRule.onNodeWithText("New category name").performTextInput("Announcements")
            composeRule.onNodeWithText("Apply rename").performClick()
            composeRule.onNodeWithText("Announcements").assertIsDisplayed()
            composeRule.onNodeWithTag("delete-category-Announcements").performClick()
            composeRule.onAllNodesWithText("Announcements").assertCountEquals(0)
        } finally {
            repository.delete(imported)
        }
    }
}
