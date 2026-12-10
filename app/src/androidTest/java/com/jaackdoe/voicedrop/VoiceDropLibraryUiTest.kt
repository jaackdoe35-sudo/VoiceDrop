package com.jaackdoe.voicedrop

import android.net.Uri
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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
class VoiceDropLibraryUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test(timeout = 60_000)
    fun librarySearchSortingAndCategoryManagementAreAvailable() {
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
        // Prepare category state directly; the screen test focuses on the user-facing
        // search/sort/category controls rather than scrolling a LazyColumn item.
        repository.assignCategory(imported, "Sales")

        try {
            composeRule.setContent {
                VoiceDropTheme {
                    VoiceDropApp(connectPlaybackController = false)
                }
            }

            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Search greetings").fetchSemanticsNodes().isNotEmpty()
            }

            composeRule.onNodeWithText("Search greetings").assertIsDisplayed()
            composeRule.onNodeWithText("Search greetings").performTextInput("not-found")
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("No greetings match these filters.")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Search greetings").performTextClearance()

            composeRule.onNodeWithText("☆ Favorites").performClick()
            composeRule.onNodeWithText("★ Favorites on").assertIsDisplayed()
            composeRule.onNodeWithText("★ Favorites on").performClick()

            composeRule.onNodeWithText("Sort: recent").performClick()
            composeRule.onNodeWithText("Title").performClick()
            composeRule.onNodeWithText("Sort: title").assertIsDisplayed()

            composeRule.onNodeWithText("Manage categories").performClick()
            composeRule.onNodeWithTag("rename-category-Sales").assertIsDisplayed()
            composeRule.onNodeWithTag("delete-category-Sales").assertIsDisplayed()

            composeRule.onNodeWithTag("rename-category-Sales").performClick()
            composeRule.onNodeWithText("New category name").performTextClearance()
            composeRule.onNodeWithText("New category name").performTextInput("Announcements")
            composeRule.onNodeWithText("Apply rename").performClick()
            composeRule.onNodeWithTag("rename-category-Announcements").assertIsDisplayed()

            composeRule.onNodeWithTag("delete-category-Announcements").performClick()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Announcements").fetchSemanticsNodes().isEmpty()
            }
            composeRule.onNodeWithText("Close").performClick()
            assertEquals("Uncategorized", repository.items().single().category)
        } finally {
            repository.delete(imported)
        }
    }
}
