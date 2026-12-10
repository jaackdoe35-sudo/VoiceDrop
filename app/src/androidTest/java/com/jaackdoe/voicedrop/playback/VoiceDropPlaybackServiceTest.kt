package com.jaackdoe.voicedrop.playback

import android.content.ComponentName
import android.net.Uri
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class VoiceDropPlaybackServiceTest {
    @Test
    fun mediaControllerCanConnectToPlaybackSession() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val connected = CountDownLatch(1)

        try {
            future.addListener({ connected.countDown() }, Executor { it.run() })
            assertTrue(
                "MediaController did not connect to VoiceDropPlaybackService",
                connected.await(10, TimeUnit.SECONDS)
            )
            assertTrue("MediaController should be connected", future.get().isConnected)
        } finally {
            instrumentation.runOnMainSync {
                MediaController.releaseFuture(future)
            }
        }
    }
    @Test
    fun controllerCanReconnectAfterPreviousSessionIsReleased() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))

        val firstFuture = MediaController.Builder(context, token).buildAsync()
        val firstConnected = CountDownLatch(1)
        try {
            firstFuture.addListener({ firstConnected.countDown() }, Executor { it.run() })
            assertTrue("First controller did not connect", firstConnected.await(10, TimeUnit.SECONDS))
            assertTrue(firstFuture.get().isConnected)
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(firstFuture) }
        }

        val secondFuture = MediaController.Builder(context, token).buildAsync()
        val secondConnected = CountDownLatch(1)
        try {
            secondFuture.addListener({ secondConnected.countDown() }, Executor { it.run() })
            assertTrue("Controller did not reconnect after release", secondConnected.await(10, TimeUnit.SECONDS))
            assertTrue(secondFuture.get().isConnected)
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(secondFuture) }
        }
    }

    @Test
    fun mediaSessionPublishesGreetingIdAndTitle() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val connected = CountDownLatch(1)
        val itemTransition = CountDownLatch(1)

        try {
            future.addListener({ connected.countDown() }, Executor { it.run() })
            assertTrue("MediaController did not connect", connected.await(10, TimeUnit.SECONDS))
            val controller = future.get()
            instrumentation.runOnMainSync {
                controller.addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: PlayerMediaItem?, reason: Int) {
                        if (mediaItem?.mediaId == "greeting-fixture") itemTransition.countDown()
                    }
                })
                controller.setMediaItem(
                    PlayerMediaItem.Builder()
                        .setMediaId("greeting-fixture")
                        .setUri(Uri.parse("file:///voice-drop-test/greeting.wav"))
                        .setMediaMetadata(MediaMetadata.Builder().setTitle("Test greeting").build())
                        .build()
                )
                if (controller.currentMediaItem?.mediaId == "greeting-fixture") {
                    itemTransition.countDown()
                }
            }
            assertTrue("Media session did not publish the selected greeting", itemTransition.await(5, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertEquals("greeting-fixture", controller.currentMediaItem?.mediaId)
                assertEquals("Test greeting", controller.currentMediaItem?.mediaMetadata?.title.toString())
                assertNotNull("Media session should publish its app-opening notification intent", controller.sessionActivity)
                assertEquals(context.packageName, controller.sessionActivity?.creatorPackage)
            }
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(future) }
        }
    }


    @Test
    fun controllerReconnectRestoresCurrentSessionItem() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
        val firstFuture = MediaController.Builder(context, token).buildAsync()
        val firstConnected = CountDownLatch(1)

        try {
            firstFuture.addListener({ firstConnected.countDown() }, Executor { it.run() })
            assertTrue("First controller did not connect", firstConnected.await(10, TimeUnit.SECONDS))
            val firstController = firstFuture.get()
            instrumentation.runOnMainSync {
                firstController.setMediaItem(
                    PlayerMediaItem.Builder()
                        .setMediaId("reconnect-greeting")
                        .setUri(Uri.parse("file:///voice-drop-test/reconnect.wav"))
                        .setMediaMetadata(MediaMetadata.Builder().setTitle("Reconnect greeting").build())
                        .build()
                )
                firstController.prepare()
            }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                assertEquals("reconnect-greeting", firstController.currentMediaItem?.mediaId)
            }
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(firstFuture) }
        }

        val secondFuture = MediaController.Builder(context, token).buildAsync()
        val secondConnected = CountDownLatch(1)
        try {
            secondFuture.addListener({ secondConnected.countDown() }, Executor { it.run() })
            assertTrue("Second controller did not reconnect", secondConnected.await(10, TimeUnit.SECONDS))
            val secondController = secondFuture.get()
            instrumentation.runOnMainSync {
                assertEquals("reconnect-greeting", secondController.currentMediaItem?.mediaId)
                assertEquals(
                    "Reconnect greeting",
                    secondController.currentMediaItem?.mediaMetadata?.title.toString()
                )
            }
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(secondFuture) }
        }
    }

}
