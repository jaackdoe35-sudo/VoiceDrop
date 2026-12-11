package com.jaackdoe.voicedrop.playback

import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import com.jaackdoe.voicedrop.AudioTrackOption
import com.jaackdoe.voicedrop.audioTrackOptionsFrom
import com.jaackdoe.voicedrop.selectAudioTrackParameters
import com.jaackdoe.voicedrop.shouldRejectMediaWithoutPlayableAudio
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

    @Test
    fun malformedAudioProducesPlaybackErrorAndCanBeClearedSafely() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = File(context.cacheDir, "voicedrop-malformed-audio.mp3").apply {
            writeBytes(byteArrayOf(0x56, 0x44, 0x52, 0x50, 0x00, 0x01, 0x02, 0x03))
        }
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val error = CountDownLatch(1)
        val failure = AtomicReference<PlaybackException?>()

        try {
            instrumentation.runOnMainSync {
                val audioOnly = AudioOnlyPlayer(context)
                wrapper.set(audioOnly)
                audioOnly.player.addListener(object : Player.Listener {
                    override fun onPlayerError(playbackError: PlaybackException) {
                        failure.set(playbackError)
                        error.countDown()
                    }
                })
                audioOnly.play(file)
            }

            assertTrue("Malformed media did not produce a playback error", error.await(10, TimeUnit.SECONDS))
            assertNotNull("Playback error details should be retained", failure.get())
            instrumentation.runOnMainSync {
                val audioOnly = checkNotNull(wrapper.get())
                val player = audioOnly.player
                audioOnly.stop()
                assertEquals(Player.STATE_IDLE, player.playbackState)
                assertEquals(0, player.mediaItemCount)
                assertFalse("The failed item must not leave play requested", player.playWhenReady)
            }
        } finally {
            instrumentation.runOnMainSync { wrapper.getAndSet(null)?.release() }
            file.delete()
        }
    }

    @Test
    fun multiAudioVideoContainerExposesBothAudioTracksAndNoSelectedVideo() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = copyTestAsset(instrumentation.context, "media/multi_audio_tracks.mp4")
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val observed = AtomicReference<Tracks?>()
        val options = AtomicReference<List<AudioTrackOption>>(emptyList())
        val ready = CountDownLatch(1)
        val failure = AtomicReference<PlaybackException?>()

        try {
            instrumentation.runOnMainSync {
                val audioOnly = AudioOnlyPlayer(context)
                wrapper.set(audioOnly)
                audioOnly.player.addListener(object : Player.Listener {
                    override fun onTracksChanged(tracks: Tracks) {
                        observed.set(tracks)
                        val choices = audioTrackOptionsFrom(tracks)
                        options.set(choices)
                        if (choices.size >= 2) {
                            audioOnly.pause()
                            ready.countDown()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        failure.set(error)
                        ready.countDown()
                    }
                })
                audioOnly.play(file)
            }

            assertTrue("Two supported audio tracks were not exposed", ready.await(15, TimeUnit.SECONDS))
            assertTrue("Decoder failed: ${failure.get()?.errorCodeName}", failure.get() == null)
            val tracks = checkNotNull(observed.get())
            val choices = options.get()
            assertEquals("Expected two separately selectable audio groups", 2, choices.size)
            assertFalse(
                "Video must remain disabled",
                tracks.groups.any { group ->
                    group.type == C.TRACK_TYPE_VIDEO &&
                        (0 until group.length).any { group.isTrackSelected(it) }
                }
            )

            instrumentation.runOnMainSync {
                val player = checkNotNull(wrapper.get()).player
                val selected = selectAudioTrackParameters(player.trackSelectionParameters, choices.last())
                assertEquals(1, selected.overrides.size)
                assertEquals(
                    choices.last().group.mediaTrackGroup,
                    selected.overrides.values.single().mediaTrackGroup
                )
            }
        } finally {
            instrumentation.runOnMainSync { wrapper.getAndSet(null)?.release() }
            file.delete()
        }
    }

    @Test
    fun videoOnlyContainerHasNoPlayableAudioTrack() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = copyTestAsset(instrumentation.context, "media/video_without_audio.mp4")
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val observed = AtomicReference<Tracks?>()
        val observedState = java.util.concurrent.atomic.AtomicInteger(Player.STATE_IDLE)
        val ready = CountDownLatch(1)
        val failure = AtomicReference<PlaybackException?>()

        try {
            instrumentation.runOnMainSync {
                val audioOnly = AudioOnlyPlayer(context)
                wrapper.set(audioOnly)
                audioOnly.player.addListener(object : Player.Listener {
                    private fun inspectTracks() {
                        val state = audioOnly.player.playbackState
                        observed.set(audioOnly.player.currentTracks)
                        observedState.set(state)
                        if (state == Player.STATE_READY || state == Player.STATE_ENDED) {
                            audioOnly.pause()
                            ready.countDown()
                        }
                    }

                    override fun onTracksChanged(tracks: Tracks) = inspectTracks()
                    override fun onPlaybackStateChanged(playbackState: Int) = inspectTracks()
                    override fun onPlayerError(error: PlaybackException) {
                        failure.set(error)
                        ready.countDown()
                    }
                })
                audioOnly.play(file)
            }

            assertTrue("Video-only fixture did not reach a prepared/ended/error state", ready.await(15, TimeUnit.SECONDS))
            assertTrue("Video-only fixture unexpectedly failed to parse: ${failure.get()?.errorCodeName}", failure.get() == null)
            val tracks = checkNotNull(observed.get())
            val finalState = observedState.get()
            assertTrue(
                "Video-only source should finish preparation or end without audio",
                finalState == Player.STATE_READY || finalState == Player.STATE_ENDED
            )
            assertTrue("Fixture should expose a video track group", tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO })
            assertTrue("Fixture must not expose audio choices", audioTrackOptionsFrom(tracks).isEmpty())
            assertTrue(
                "A prepared or ended video-only source must be rejected as lacking playable audio",
                shouldRejectMediaWithoutPlayableAudio(finalState, tracks)
            )
        } finally {
            instrumentation.runOnMainSync { wrapper.getAndSet(null)?.release() }
            file.delete()
        }
    }

    private fun copyTestAsset(context: android.content.Context, assetPath: String): File {
        val cacheDirectory = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
            .apply { mkdirs() }
        val file = File(cacheDirectory, assetPath.substringAfterLast('/'))
        context.assets.open(assetPath).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file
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
