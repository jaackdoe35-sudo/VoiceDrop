package com.jaackdoe.voicedrop.playback

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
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
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin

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
    fun mediaControllerReceivesStandardPlaybackControlCommands() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val connected = CountDownLatch(1)

        try {
            future.addListener({ connected.countDown() }, Executor { it.run() })
            assertTrue("MediaController did not connect", connected.await(10, TimeUnit.SECONDS))
            val controller = future.get()
            instrumentation.runOnMainSync {
                assertTrue(
                    "Media session should expose play/pause control",
                    controller.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
                )
                assertTrue(
                    "Media session should expose stop control",
                    controller.isCommandAvailable(Player.COMMAND_STOP)
                )
                assertTrue(
                    "Media session should expose in-item seeking",
                    controller.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                )
            }
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(future) }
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
    fun stoppedServiceCanReconnectWithAFreshMediaSession() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val serviceIntent = Intent(context, VoiceDropPlaybackService::class.java)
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
                        .setMediaId("before-service-stop")
                        .setUri(Uri.parse("file:///voice-drop-test/before-stop.wav"))
                        .setMediaMetadata(MediaMetadata.Builder().setTitle("Before stop").build())
                        .build()
                )
                assertEquals("before-service-stop", firstController.currentMediaItem?.mediaId)
                MediaController.releaseFuture(firstFuture)
            }

            // Stop the service after releasing its last controller. Reconnecting
            // must create a clean session rather than expose stale session state.
            context.stopService(serviceIntent)
            val activityManager = context.getSystemService(ActivityManager::class.java)
            val stopDeadline = SystemClock.uptimeMillis() + 5_000L
            while (
                activityManager.getRunningServices(Int.MAX_VALUE).any {
                    it.service.className == VoiceDropPlaybackService::class.java.name
                } && SystemClock.uptimeMillis() < stopDeadline
            ) {
                SystemClock.sleep(50L)
            }
            assertTrue(
                "Playback service did not stop after its controller was released",
                activityManager.getRunningServices(Int.MAX_VALUE).none {
                    it.service.className == VoiceDropPlaybackService::class.java.name
                }
            )
            val restartedFuture = MediaController.Builder(context, token).buildAsync()
            val restartedConnected = CountDownLatch(1)
            try {
                restartedFuture.addListener({ restartedConnected.countDown() }, Executor { it.run() })
                assertTrue(
                    "Controller did not reconnect after service stop",
                    restartedConnected.await(10, TimeUnit.SECONDS)
                )
                instrumentation.runOnMainSync {
                    assertTrue(restartedFuture.get().isConnected)
                    assertEquals(null, restartedFuture.get().currentMediaItem)
                }
            } finally {
                instrumentation.runOnMainSync { MediaController.releaseFuture(restartedFuture) }
            }
        } finally {
            runCatching { context.stopService(serviceIntent) }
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
    fun controllerReconnectRestoresCurrentSessionItemDuringActivePlayback() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
        val audioFile = createReconnectWave(context.cacheDir)
        val firstFuture = MediaController.Builder(context, token).buildAsync()
        val firstConnected = CountDownLatch(1)
        val playbackStarted = CountDownLatch(1)
        var secondFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
        var firstReleased = false

        try {
            firstFuture.addListener({ firstConnected.countDown() }, Executor { it.run() })
            assertTrue("First controller did not connect", firstConnected.await(10, TimeUnit.SECONDS))
            val firstController = firstFuture.get()
            instrumentation.runOnMainSync {
                firstController.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) playbackStarted.countDown()
                    }
                })
                firstController.setMediaItem(
                    PlayerMediaItem.Builder()
                        .setMediaId("reconnect-greeting")
                        .setUri(Uri.fromFile(audioFile))
                        .setMediaMetadata(MediaMetadata.Builder().setTitle("Reconnect greeting").build())
                        .build()
                )
                firstController.prepare()
                firstController.play()
            }
            assertTrue("Synthetic greeting did not start playback", playbackStarted.await(10, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertEquals("reconnect-greeting", firstController.currentMediaItem?.mediaId)
            }
            instrumentation.runOnMainSync { MediaController.releaseFuture(firstFuture) }
            firstReleased = true

            secondFuture = MediaController.Builder(context, token).buildAsync()
            val secondConnected = CountDownLatch(1)
            secondFuture.addListener({ secondConnected.countDown() }, Executor { it.run() })
            assertTrue("Second controller did not reconnect during active playback", secondConnected.await(10, TimeUnit.SECONDS))
            val secondController = secondFuture.get()
            instrumentation.runOnMainSync {
                assertEquals("reconnect-greeting", secondController.currentMediaItem?.mediaId)
                assertEquals(
                    "Reconnect greeting",
                    secondController.currentMediaItem?.mediaMetadata?.title.toString()
                )
                assertTrue("Playback should remain active while the controller reconnects", secondController.isPlaying)
                stopAndClearPlayback(secondController)
            }
        } finally {
            instrumentation.runOnMainSync {
                secondFuture?.let { MediaController.releaseFuture(it) }
                if (!firstReleased) runCatching { MediaController.releaseFuture(firstFuture) }
            }
            audioFile.delete()
        }
    }

    private fun createReconnectWave(directory: File): File {
        val file = File(directory, "voicedrop-controller-reconnect.wav")
        val sampleRate = 16_000
        val durationMs = 20_000
        val dataSize = sampleRate * 2 * durationMs / 1000
        FileOutputStream(file).use { out ->
            fun writeInt(value: Int) {
                out.write(value and 0xff)
                out.write(value shr 8 and 0xff)
                out.write(value shr 16 and 0xff)
                out.write(value shr 24 and 0xff)
            }
            fun writeShort(value: Int) {
                out.write(value and 0xff)
                out.write(value shr 8 and 0xff)
            }
            out.write("RIFF".toByteArray())
            writeInt(36 + dataSize)
            out.write("WAVE".toByteArray())
            out.write("fmt ".toByteArray())
            writeInt(16)
            writeShort(1)
            writeShort(1)
            writeInt(sampleRate)
            writeInt(sampleRate * 2)
            writeShort(2)
            writeShort(16)
            out.write("data".toByteArray())
            writeInt(dataSize)
            repeat(dataSize / 2) { index ->
                val sample = (sin(2.0 * PI * 440.0 * index / sampleRate) * 5_000).toInt()
                writeShort(sample)
            }
        }
        return file
    }
}
