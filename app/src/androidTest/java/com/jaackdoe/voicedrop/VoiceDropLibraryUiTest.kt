package com.jaackdoe.voicedrop

import android.net.Uri
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.data.TestMediaProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VoiceDropLibraryUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun fixture(name: String, mime: String): Uri =
        Uri.Builder()
            .scheme("content")
            .authority(TestMediaProvider.AUTHORITY)
            .appendPath("fixture")
            .appendQueryParameter("name", name)
            .appendQueryParameter("mime", mime)
            .appendQueryParameter(
                "data",
                Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP)
            )
            .build()

    @Test
    fun importedAudioAppearsInSimpleMediaList() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(fixture("welcome-greeting.mp3", "audio/mpeg"))

        try {
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("welcome-greeting").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("welcome-greeting").assertIsDisplayed()
            composeRule.onNodeWithText("Audio").assertIsDisplayed()
            composeRule.onNodeWithText("Play").assertIsDisplayed()
            composeRule.onNodeWithText("Choose audio or video").assertIsDisplayed()
        } finally {
            repository.delete(imported)
        }
    }

    @Test
    fun importedVideoIsLabelledAsAudioOnlyAndHasNoVideoPreview() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(fixture("video-soundtrack.mp4", "video/mp4"))

        try {
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("video-soundtrack").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("video-soundtrack").assertIsDisplayed()
            composeRule.onNodeWithText("Video · audio only").assertIsDisplayed()
            assert(
                composeRule.onAllNodesWithText("Video preview").fetchSemanticsNodes().isEmpty()
            )
        } finally {
            repository.delete(imported)
        }
    }

    @Test
    fun selectedMediaIsRestoredAfterActivityRecreation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val preferences = context.getSharedPreferences("playback_state", 0)
        val imported = repository.import(fixture("remember-me.mp3", "audio/mpeg"))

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
    fun missingImportedFileCannotBePlayed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(fixture("missing-greeting.wav", "audio/wav"))
        repository.fileFor(imported).delete()

        try {
            composeRule.activityRule.scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("File missing · choose it again to import")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("File missing · choose it again to import").assertIsDisplayed()
            composeRule.onNodeWithText("Play").assertIsNotEnabled()
        } finally {
            repository.delete(imported)
        }
    }
}
