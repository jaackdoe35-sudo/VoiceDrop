package com.jaackdoe.voicedrop

import android.net.Uri
import android.util.Base64
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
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
class VoiceDropActivityLifecycleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun activityRecreationRestoresSelectedGreetingWithoutStartingPlayback() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = MediaLibraryRepository(context)
        val preferences = context.getSharedPreferences("playback_state", 0)
        val imported = repository.import(
            Uri.Builder()
                .scheme("content")
                .authority(TestMediaProvider.AUTHORITY)
                .appendPath("fixture")
                .appendQueryParameter("name", "activity-recreation-greeting.wav")
                .appendQueryParameter("mime", "audio/wav")
                .appendQueryParameter(
                    "data",
                    Base64.encodeToString(byteArrayOf(1, 2, 3, 4), Base64.NO_WRAP)
                )
                .build()
        )

        try {
            preferences.edit().putString("selected_media_id", imported.id).commit()
            composeRule.activityRule.scenario.recreate()

            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText(imported.title).fetchSemanticsNodes().size == 2
            }
            composeRule.onAllNodesWithText(imported.title).assertCountEquals(2)
            composeRule.onNodeWithText("Ready to play").assertIsDisplayed()
            composeRule.onNodeWithText("Play").assertIsDisplayed()
        } finally {
            preferences.edit().remove("selected_media_id").commit()
            repository.delete(imported)
        }
    }
}
