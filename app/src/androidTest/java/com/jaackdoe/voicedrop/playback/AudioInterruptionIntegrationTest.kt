package com.jaackdoe.voicedrop.playback

import android.content.Intent
import android.media.AudioManager
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.sin

/**
 * Emulator integration checks for Media3's platform audio-focus and noisy-route
 * handling. These do not replace physical headset/interruption acceptance.
 */
@RunWith(AndroidJUnit4::class)
class AudioInterruptionIntegrationTest {
    @Test
    fun secondPlayerTakesFocusAndFirstPlayerResumesWhenFocusReturns() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = createWave(context.cacheDir, "audio-focus-transition.wav", durationMs = 8_000)
        val first = AtomicReference<AudioOnlyPlayer?>()
        val second = AtomicReference<AudioOnlyPlayer?>()
        val firstStarted = CountDownLatch(1)
        val focusLost = CountDownLatch(1)
        val focusRegained = CountDownLatch(1)
        val failure = AtomicReference<String?>()

        try {
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                first.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) firstStarted.countDown()
                    }

                    override fun onPlaybackSuppressionReasonChanged(reason: Int) {
                        when (reason) {
                            Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS ->
                                focusLost.countDown()
                            Player.PLAYBACK_SUPPRESSION_REASON_NONE -> {
                                if (focusLost.count == 0L) focusRegained.countDown()
                            }
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        failure.set(error.errorCodeName)
                    }
                })
                player.play(file)
            }

            assertTrue("First player did not begin playback", firstStarted.await(10, TimeUnit.SECONDS))
            assertTrue("First player failed: ${failure.get()}", failure.get() == null)

            val secondStarted = CountDownLatch(1)
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                second.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) secondStarted.countDown()
                    }
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        failure.set(error.errorCodeName)
                    }
                })
                player.play(file)
            }

            assertTrue("Second player did not begin playback", secondStarted.await(10, TimeUnit.SECONDS))
            assertTrue("Second player failed: ${failure.get()}", failure.get() == null)
            assertTrue(
                "Starting a second media player did not trigger transient audio-focus loss",
                focusLost.await(5, TimeUnit.SECONDS)
            )

            instrumentation.runOnMainSync {
                second.getAndSet(null)?.release()
            }

            assertTrue(
                "First player did not receive audio-focus gain after the second player released focus",
                focusRegained.await(5, TimeUnit.SECONDS)
            )
            instrumentation.runOnMainSync {
                assertTrue("First player did not resume after audio-focus gain", first.get()?.player?.isPlaying == true)
            }
        } finally {
            instrumentation.runOnMainSync {
                second.getAndSet(null)?.release()
                first.getAndSet(null)?.release()
            }
            file.delete()
        }
    }

    @Test
    fun becomingNoisyBroadcastPausesActivePlayback() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = createWave(context.cacheDir, "noisy-route-transition.wav", durationMs = 8_000)
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val started = CountDownLatch(1)
        val paused = CountDownLatch(1)
        val failure = AtomicReference<String?>()

        try {
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                wrapper.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) started.countDown() else if (started.count == 0L) paused.countDown()
                    }
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        failure.set(error.errorCodeName)
                    }
                })
                player.play(file)
            }

            assertTrue("Player did not begin playback", started.await(10, TimeUnit.SECONDS))
            assertTrue("Player failed: ${failure.get()}", failure.get() == null)

            context.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))

            assertTrue(
                "Audio becoming noisy did not pause playback",
                paused.await(5, TimeUnit.SECONDS)
            )
            instrumentation.runOnMainSync {
                val player = checkNotNull(wrapper.get()).player
                assertFalse("Noisy-route handling must clear playWhenReady", player.playWhenReady)
                assertFalse("Noisy-route handling must leave the player paused", player.isPlaying)
            }
        } finally {
            instrumentation.runOnMainSync { wrapper.getAndSet(null)?.release() }
            file.delete()
        }
    }

    private fun createWave(directory: File, name: String, durationMs: Int): File {
        val file = File(directory, name)
        val sampleRate = 16_000
        val channels = 1
        val bitsPerSample = 16
        val dataSize = sampleRate * channels * (bitsPerSample / 8) * durationMs / 1000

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
            writeShort(channels)
            writeInt(sampleRate)
            writeInt(sampleRate * channels * bitsPerSample / 8)
            writeShort(channels * bitsPerSample / 8)
            writeShort(bitsPerSample)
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
