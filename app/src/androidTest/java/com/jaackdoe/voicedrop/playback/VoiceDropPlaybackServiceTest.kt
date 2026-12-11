package com.jaackdoe.voicedrop.playback

import android.content.ComponentName
import android.app.ActivityManager
import android.content.Intent
import android.net.Uri
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

            context.stopService(serviceIntent)
            val activityManager = context.getSystemService(ActivityManager::class.java)
            val stopDeadline = android.os.SystemClock.uptimeMillis() + 5_000L
            while (
                activityManager.getRunningServices(Int.MAX_VALUE).any {
                    it.service.className == VoiceDropPlaybackService::class.java.name
                } && android.os.SystemClock.uptimeMillis() < stopDeadline
            ) {
                android.os.SystemClock.sleep(50L)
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
    fun taskRemovalPolicyStopsAndClearsTheActiveMediaItem() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        instrumentation.runOnMainSync {
            val player = androidx.media3.exoplayer.ExoPlayer.Builder(context).build()
            try {
                player.setMediaItem(
                    androidx.media3.common.MediaItem.fromUri(
                        android.net.Uri.parse("file:///unused/voicedrop-task-removal-test.wav")
                    )
                )
                assertEquals(1, player.mediaItemCount)
                player.playWhenReady = true
                assertTrue("Test setup should model active playback intent", player.playWhenReady)

                clearPlaybackForTaskRemoval(player)

                assertEquals("Task removal must clear the playback timeline", 0, player.mediaItemCount)
                assertEquals("Task removal must leave the player idle", androidx.media3.common.Player.STATE_IDLE, player.playbackState)
                assertFalse("Task removal must not leave playback requested", player.playWhenReady)
            } finally {
                player.release()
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
}
