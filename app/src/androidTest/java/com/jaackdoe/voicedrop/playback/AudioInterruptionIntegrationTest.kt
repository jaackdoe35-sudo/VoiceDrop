package com.jaackdoe.voicedrop.playback

import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.sin

/**
 * Emulator integration check for Media3 transient audio-focus handling.
 * Protected noisy-route events cannot be safely synthesized by this app-level
 * test; headset-removal behavior remains a physical-device acceptance check.
 */
@RunWith(AndroidJUnit4::class)
class AudioFocusIntegrationTest {
    @Test
    fun transientAudioFocusLossSuppressesPlaybackAndGainResumesIt() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = createWave(context.cacheDir, "audio-focus-transition.wav", durationMs = 8_000)
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val firstStarted = CountDownLatch(1)
        val focusLost = CountDownLatch(1)
        val focusRegained = CountDownLatch(1)
        val resumed = CountDownLatch(1)
        val focusWasLost = AtomicBoolean(false)
        val focusResult = AtomicInteger(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val focusManager = context.getSystemService(AudioManager::class.java)
        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setOnAudioFocusChangeListener { }
            .build()

        try {
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                wrapper.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying && !focusWasLost.get()) firstStarted.countDown()
                        if (isPlaying && focusWasLost.get()) resumed.countDown()
                    }

                    override fun onPlaybackSuppressionReasonChanged(reason: Int) {
                        if (reason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                            focusWasLost.set(true)
                            focusLost.countDown()
                        } else if (
                            reason == Player.PLAYBACK_SUPPRESSION_REASON_NONE &&
                            focusWasLost.get()
                        ) {
                            focusRegained.countDown()
                        }
                    }
                })
                player.play(file)
            }

            assertTrue("Player did not begin playback", firstStarted.await(10, TimeUnit.SECONDS))

            instrumentation.runOnMainSync {
                focusResult.set(focusManager.requestAudioFocus(focusRequest))
            }
            assertEquals(
                "Transient interruption did not obtain audio focus",
                AudioManager.AUDIOFOCUS_REQUEST_GRANTED,
                focusResult.get()
            )
            assertTrue(
                "Transient audio-focus loss did not suppress playback",
                focusLost.await(5, TimeUnit.SECONDS)
            )

            instrumentation.runOnMainSync {
                focusManager.abandonAudioFocusRequest(focusRequest)
            }
            assertTrue(
                "Player did not leave transient suppression after focus gain",
                focusRegained.await(5, TimeUnit.SECONDS)
            )
            assertTrue(
                "Player did not resume after transient focus was abandoned",
                resumed.await(5, TimeUnit.SECONDS)
            )
            instrumentation.runOnMainSync {
                assertTrue("Player should be playing after focus gain", wrapper.get()?.player?.isPlaying == true)
            }
        } finally {
            if (focusResult.get() == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                instrumentation.runOnMainSync {
                    focusManager.abandonAudioFocusRequest(focusRequest)
                }
            }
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
