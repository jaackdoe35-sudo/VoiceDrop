package com.jaackdoe.voicedrop.playback

import android.content.ComponentName
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
}
