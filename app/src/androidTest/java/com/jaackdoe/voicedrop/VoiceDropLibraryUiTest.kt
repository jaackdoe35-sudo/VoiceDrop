package com.jaackdoe.voicedrop

import android.net.Uri
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.data.TestMediaProvider
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceDropLibraryUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun emptyLibraryCanCreateStandaloneCategory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val categoryName = "Standalone-${System.currentTimeMillis()}"

        try {
            composeRule.setContent { VoiceDropTheme { VoiceDropApp() } }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Manage categories").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Manage categories").performClick()
            composeRule.onNodeWithText("New category").performClick()
            composeRule.onNodeWithText("New category name").performTextInput(categoryName)
            composeRule.onNodeWithText("Create category").performClick()
            composeRule.waitUntil(5_000) {
                repository.categories().contains(categoryName)
            }
            assertTrue(repository.categories().contains(categoryName))
            composeRule.onNodeWithText("Manage categories").performClick()
            composeRule.onNodeWithText(categoryName).assertIsDisplayed()
        } finally {
            runCatching { repository.deleteCategory(categoryName) }
        }
    }


    @Test
    fun selectedGreetingIsRestoredAfterTheComposableIsRecreated() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val preferences = context.getSharedPreferences("playback_state", 0)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "remember-me.mp3")
                .appendQueryParameter("mime", "audio/mpeg")
                .appendQueryParameter("data", Base64.encodeToString(byteArrayOf(7, 8, 9), Base64.NO_WRAP))
                .build()
        )

        try {
            composeRule.setContent { VoiceDropTheme { VoiceDropApp() } }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("remember-me").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("remember-me").performClick()
            composeRule.waitUntil(5_000) {
                preferences.getString("selected_media_id", null) == imported.id
            }

            // Recomposition with a fresh VoiceDropApp instance simulates an Activity
            // recreation in the same process; selection must be read from local prefs.
            composeRule.setContent { VoiceDropTheme { VoiceDropApp() } }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("remember-me").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Selected · not currently playing").assertIsDisplayed()
        } finally {
            repository.delete(imported)
            preferences.edit().remove("selected_media_id").apply()
        }
    }

    @Test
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
            composeRule.setContent { VoiceDropTheme { VoiceDropApp() } }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("welcome-greeting").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("welcome-greeting").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Search greetings").performTextInput("not-found")
            composeRule.onNodeWithText("No greetings match these filters.").assertIsDisplayed()
            composeRule.onNodeWithText("Search greetings").performTextClearance()
            composeRule.onNodeWithText("Category name").performTextInput("Sales")
            composeRule.activityRule.scenario.onActivity { activity ->
                activity.currentFocus?.clearFocus()
                val inputMethodManager = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                inputMethodManager.hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Set category").performScrollTo().performClick()
            composeRule.onNodeWithText("Sales").assertIsDisplayed()
            composeRule.onNodeWithText("Manage categories").performClick()
            composeRule.onNodeWithText("Rename").assertIsDisplayed()
            composeRule.onNodeWithText("Delete").assertIsDisplayed()
        } finally {
            repository.delete(imported)
            runCatching { repository.deleteCategory("Sales") }
        }
    }
    @Test
    fun missingImportedFileIsShownAndCannotBePlayed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "missing-greeting.wav")
                .appendQueryParameter("mime", "audio/wav")
                .appendQueryParameter("data", Base64.encodeToString(byteArrayOf(1, 2, 3), Base64.NO_WRAP))
                .build()
        )
        repository.fileFor(imported).delete()

        try {
            composeRule.setContent { VoiceDropTheme { VoiceDropApp() } }
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Media file missing · re-import to play")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Media file missing · re-import to play")
                .performScrollTo()
                .assertIsDisplayed()
            composeRule.onNodeWithText("Play").assertIsNotEnabled()
            composeRule.onNodeWithText("This imported file is missing. Remove it from the library or import it again.")
                .assertIsDisplayed()
        } finally {
            repository.delete(imported)
        }
    }

}
