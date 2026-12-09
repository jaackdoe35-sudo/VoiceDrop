package com.jaackdoe.voicedrop.playback

import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class AudioOnlyPlayerTest {
    @Test
    fun decodesPcmWaveAndExposesAudioWithoutVideoTracks() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "voicedrop-audio-only-test.wav")
        writePcmWave(file, durationMs = 700)

        val audioOnly = AudioOnlyPlayer(context)
        val ready = CountDownLatch(1)
        val failure = arrayOfNulls<PlaybackException>(1)
        audioOnly.player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) ready.countDown()
            }
            override fun onPlayerError(error: PlaybackException) {
                failure[0] = error
                ready.countDown()
            }
        })

        try {
            audioOnly.play(file)
            assertTrue("Player did not become ready", ready.await(10, TimeUnit.SECONDS))
            assertTrue("Decoder failed: ${failure[0]?.errorCodeName}", failure[0] == null)
            assertTrue(audioOnly.player.currentTracks.groups.any { it.type == C.TRACK_TYPE_AUDIO })
            assertFalse(audioOnly.player.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO })
            assertNotNull(audioOnly.player.audioFormat)
        } finally {
            audioOnly.release()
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
