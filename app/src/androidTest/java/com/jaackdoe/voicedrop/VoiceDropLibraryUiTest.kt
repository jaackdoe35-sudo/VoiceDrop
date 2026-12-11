package com.jaackdoe.voicedrop

import android.net.Uri
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.view.WindowInsets
import android.util.Log
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.data.TestMediaProvider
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
            preferences.edit().putString("selected_media_id", imported.id).commit()
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("remember-me").fetchSemanticsNodes().size == 2
            }
            composeRule.onAllNodesWithText("remember-me").assertCountEquals(2)
        } finally {
            preferences.edit().remove("selected_media_id").commit()
            repository.delete(imported)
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
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("welcome-greeting").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithText("welcome-greeting").assertCountEquals(1)
            composeRule.onNodeWithText("Search greetings").performTextInput("not-found")
            composeRule.onAllNodesWithText("No greetings match these filters.").assertCountEquals(1)
            composeRule.onNodeWithText("Search greetings").performTextClearance()
            val setCategory = composeRule.onNodeWithText("Set category")
            Log.d("VoiceDropCategoryProbe", "before original-sequence click imeVisible=${imeVisible()}")
            composeRule.onRoot(useUnmergedTree = true).printToLog("VoiceDropBeforeCategoryScroll")
            setCategory.performScrollTo()
            composeRule.onNodeWithTag("media-actions-${imported.id}", useUnmergedTree = true).performScrollToNode(hasText("Set category"))
            composeRule.onRoot(useUnmergedTree = true).printToLog("VoiceDropAfterCategoryScroll")
            setCategory.assertIsDisplayed()
            setCategory.performClick()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Assign a category to welcome-greeting")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Category name").performTextInput("Sales")
            composeRule.onNodeWithText("Assign category").performClick()
            composeRule.waitUntil(5_000) {
                repository.items().any { it.id == imported.id && it.category == "Sales" }
            }
            assertTrue(repository.items().any { it.id == imported.id && it.category == "Sales" })
            composeRule.onNodeWithText("Sales").assertIsDisplayed()
        } finally {
            repository.delete(imported)
            runCatching { repository.deleteCategory("Sales") }
        }
    }
    private fun imeVisible(): Boolean {
        var visible = false
        composeRule.activity.runOnUiThread {
            visible = composeRule.activity.window.decorView.rootWindowInsets
                ?.isVisible(WindowInsets.Type.ime()) == true
        }
        return visible
    }

    private fun dismissImeAndWait() {
        composeRule.activity.runOnUiThread {
            val imm = composeRule.activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(composeRule.activity.window.decorView.windowToken, 0)
        }
        composeRule.waitUntil(5_000) { !imeVisible() }
    }

    @Test
    fun setCategoryButtonOpensDialogWithoutSearchKeyboard() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "direct-category-check.mp3")
                .appendQueryParameter("mime", "audio/mpeg")
                .appendQueryParameter("data", Base64.encodeToString(byteArrayOf(1, 2, 3), Base64.NO_WRAP))
                .build()
        )

        try {
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("direct-category-check").fetchSemanticsNodes().isNotEmpty()
            }
            val button = composeRule.onNodeWithText("Set category")
            Log.d("VoiceDropCategoryProbe", "direct click imeVisible=${imeVisible()}")
            composeRule.onRoot(useUnmergedTree = true).printToLog("VoiceDropDirectBeforeScroll")
            button.performScrollTo()
            composeRule.onNodeWithTag("media-actions-${imported.id}", useUnmergedTree = true).performScrollToNode(hasText("Set category"))
            composeRule.onRoot(useUnmergedTree = true).printToLog("VoiceDropDirectAfterScroll")
            button.assertIsDisplayed()
            button.performClick()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Assign a category to direct-category-check")
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            repository.delete(imported)
        }
    }

    @Test
    fun setCategoryButtonOpensDialogAfterSearchWhenImeIsDismissed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "keyboard-category-check.mp3")
                .appendQueryParameter("mime", "audio/mpeg")
                .appendQueryParameter("data", Base64.encodeToString(byteArrayOf(1, 2, 3), Base64.NO_WRAP))
                .build()
        )

        try {
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("keyboard-category-check").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Search greetings").performTextInput("not-found")
            composeRule.onNodeWithText("Search greetings").performTextClearance()
            Log.d("VoiceDropCategoryProbe", "before explicit IME dismiss imeVisible=${imeVisible()}")
            dismissImeAndWait()
            val button = composeRule.onNodeWithText("Set category")
            Log.d("VoiceDropCategoryProbe", "after explicit IME dismiss imeVisible=${imeVisible()}")
            composeRule.onRoot(useUnmergedTree = true).printToLog("VoiceDropImeBeforeScroll")
            button.performScrollTo()
            composeRule.onNodeWithTag("media-actions-${imported.id}", useUnmergedTree = true).performScrollToNode(hasText("Set category"))
            composeRule.onRoot(useUnmergedTree = true).printToLog("VoiceDropImeAfterScroll")
            button.assertIsDisplayed()
            button.performClick()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Assign a category to keyboard-category-check")
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } finally {
            repository.delete(imported)
        }
    }

    @Test(timeout = 30_000)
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
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Media file missing · re-import to play")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithText("Media file missing · re-import to play").assertCountEquals(1)
            composeRule.onNodeWithText("Play").assertIsNotEnabled()
} finally {
            repository.delete(imported)
        }
    }

}
