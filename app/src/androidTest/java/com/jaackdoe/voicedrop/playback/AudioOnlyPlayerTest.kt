package com.jaackdoe.voicedrop.playback

import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class AudioOnlyPlayerTest {
    @Test
    fun decodesPcmWaveAndExposesAudioWithoutVideoTracks() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = File(context.cacheDir, "voicedrop-audio-only-test.wav")
        writePcmWave(file, durationMs = 700)

        val audioOnly = AtomicReference<AudioOnlyPlayer?>()
        val ready = CountDownLatch(1)
        val failure = AtomicReference<PlaybackException?>()
        val trackSnapshot = AtomicReference<Triple<Boolean, Boolean, Boolean>?>()

        try {
            // ExoPlayer binds its application looper at construction and must only
            // be accessed from that same thread. The app uses the main looper.
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                audioOnly.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                            ready.countDown()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        failure.set(error)
                        ready.countDown()
                    }
                })
                player.play(file)
            }

            assertTrue("Player did not become ready", ready.await(10, TimeUnit.SECONDS))
            assertTrue("Decoder failed: ${failure.get()?.errorCodeName}", failure.get() == null)

            instrumentation.runOnMainSync {
                val player = checkNotNull(audioOnly.get()).player
                val tracks = player.currentTracks
                trackSnapshot.set(
                    Triple(
                        tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO },
                        tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO },
                        player.audioFormat != null
                    )
                )
            }

            val snapshot = checkNotNull(trackSnapshot.get())
            assertTrue("No audio track was selected", snapshot.first)
            assertFalse("A video track was selected", snapshot.second)
            assertNotNull("No decoded audio format was exposed", snapshot.third.takeIf { it })
        } finally {
            instrumentation.runOnMainSync {
                audioOnly.getAndSet(null)?.release()
            }
            file.delete()
        }
    }

    @Test
    fun pauseResumeAndStopUpdatePlayerState() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = File(context.cacheDir, "voicedrop-controls-test.wav")
        writePcmWave(file, durationMs = 3_000)

        val audioOnly = AtomicReference<AudioOnlyPlayer?>()
        val ready = CountDownLatch(1)
        val failure = AtomicReference<PlaybackException?>()
        try {
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                audioOnly.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) ready.countDown()
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        failure.set(error)
                        ready.countDown()
                    }
                })
                player.play(file)
            }
            assertTrue("Player did not become ready", ready.await(10, TimeUnit.SECONDS))
            assertTrue("Playback error: ${failure.get()?.errorCodeName}", failure.get() == null)
            instrumentation.runOnMainSync {
                val wrapper = checkNotNull(audioOnly.get())
                val player = wrapper.player
                wrapper.pause()
                assertFalse("Pause should clear playWhenReady", player.playWhenReady)
                wrapper.resume()
                assertTrue("Resume should set playWhenReady", player.playWhenReady)
                wrapper.stop()
                assertEquals(Player.STATE_IDLE, player.playbackState)
                assertEquals(0, player.mediaItemCount)
            }
        } finally {
            instrumentation.runOnMainSync { audioOnly.getAndSet(null)?.release() }
            file.delete()
        }
    }
    private fun writePcmWave(file: File, durationMs: Int) {
        val sampleRate = 16_000
        val channels = 1
        val bitsPerSample = 16
        val dataSize = sampleRate * channels * (bitsPerSample / 8) * durationMs / 1000
        FileOutputStream(file).use { out ->
            fun writeInt(value: Int) {
                out.write(value and 0xff); out.write(value shr 8 and 0xff)
                out.write(value shr 16 and 0xff); out.write(value shr 24 and 0xff)
            }
            fun writeShort(value: Int) {
                out.write(value and 0xff); out.write(value shr 8 and 0xff)
            }
            out.write("RIFF".toByteArray()); writeInt(36 + dataSize)
            out.write("WAVE".toByteArray()); out.write("fmt ".toByteArray())
            writeInt(16); writeShort(1); writeShort(channels); writeInt(sampleRate)
            writeInt(sampleRate * channels * bitsPerSample / 8)
            writeShort(channels * bitsPerSample / 8); writeShort(bitsPerSample)
            out.write("data".toByteArray()); writeInt(dataSize)
            repeat(dataSize / 2) { index ->
                val sample = (kotlin.math.sin(2.0 * Math.PI * 440.0 * index / sampleRate) * 5000).toInt()
                writeShort(sample)
            }
        }
    }
}
