package com.jaackdoe.voicedrop.playback

import android.content.ComponentName
import android.content.Intent
import android.media.AudioFocusRequest
import android.media.AudioManager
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
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class PlaybackLifecycleIntegrationTest {
    @Test
    fun mediaSessionPublishesPlaybackCommandsAndAppOpeningIntent() {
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
                    "Media session must expose play/pause commands",
                    controller.isCommandAvailable(Player.COMMAND_PLAY_PAUSE)
                )
                assertTrue(
                    "Media session must expose stop",
                    controller.isCommandAvailable(Player.COMMAND_STOP)
                )
                assertTrue(
                    "Media session must expose seeking",
                    controller.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                )
                val sessionActivity = controller.sessionActivity
                assertNotNull("System media notification must include an app-opening intent", sessionActivity)
                assertEquals(context.packageName, sessionActivity?.creatorPackage)
            }
        } finally {
            instrumentation.runOnMainSync { MediaController.releaseFuture(future) }
        }
    }

    @Test
    fun controllerReconnectDuringPlaybackRetainsTheCurrentSessionItem() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val token = SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
        val audioFile = createWave(context.cacheDir, "voicedrop-controller-reconnect.wav", durationMs = 20_000)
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
                MediaController.releaseFuture(firstFuture)
            }
            firstReleased = true

            secondFuture = MediaController.Builder(context, token).buildAsync()
            val secondConnected = CountDownLatch(1)
            secondFuture.addListener({ secondConnected.countDown() }, Executor { it.run() })
            assertTrue(
                "Second controller did not reconnect while playback continued",
                secondConnected.await(10, TimeUnit.SECONDS)
            )
            val secondController = secondFuture.get()
            instrumentation.runOnMainSync {
                assertEquals("reconnect-greeting", secondController.currentMediaItem?.mediaId)
                assertEquals(
                    "Reconnect greeting",
                    secondController.currentMediaItem?.mediaMetadata?.title.toString()
                )
                assertTrue("Service playback should continue while the Activity controller reconnects", secondController.isPlaying)
                secondController.pause()
                secondController.stop()
                secondController.clearMediaItems()
            }
        } finally {
            instrumentation.runOnMainSync {
                secondFuture?.let { MediaController.releaseFuture(it) }
                if (!firstReleased) runCatching { MediaController.releaseFuture(firstFuture) }
            }
            audioFile.delete()
        }
    }

    @Test
    fun transientAudioFocusLossSuppressesPlaybackAndFocusGainResumesIt() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = createWave(context.cacheDir, "voicedrop-audio-focus.wav", durationMs = 8_000)
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val firstStarted = CountDownLatch(1)
        val focusLost = CountDownLatch(1)
        val focusRegained = CountDownLatch(1)
        val resumed = CountDownLatch(1)
        val focusWasLost = AtomicBoolean(false)
        val focusResult = AtomicInteger(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val audioManager = context.getSystemService(AudioManager::class.java)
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
                focusResult.set(audioManager.requestAudioFocus(focusRequest))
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

            instrumentation.runOnMainSync { audioManager.abandonAudioFocusRequest(focusRequest) }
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
                instrumentation.runOnMainSync { audioManager.abandonAudioFocusRequest(focusRequest) }
            }
            instrumentation.runOnMainSync { wrapper.getAndSet(null)?.release() }
            file.delete()
        }
    }

    @Test
    fun headsetDisconnectBroadcastPausesPlayback() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = createWave(context.cacheDir, "voicedrop-noisy-route.wav", durationMs = 20_000)
        val wrapper = AtomicReference<AudioOnlyPlayer?>()
        val started = CountDownLatch(1)
        val paused = CountDownLatch(1)
        val playbackHasStarted = AtomicBoolean(false)

        try {
            instrumentation.runOnMainSync {
                val player = AudioOnlyPlayer(context)
                wrapper.set(player)
                player.player.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) {
                            playbackHasStarted.set(true)
                            started.countDown()
                        } else if (playbackHasStarted.get()) {
                            paused.countDown()
                        }
                    }
                })
                player.play(file)
            }
            assertTrue("Synthetic playback did not start", started.await(10, TimeUnit.SECONDS))

            // Media3's noisy-route receiver handles the same broadcast emitted by
            // Android when a wired or Bluetooth output route disconnects.
            context.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))

            assertTrue(
                "Playback did not pause after the audio route became noisy",
                paused.await(5, TimeUnit.SECONDS)
            )
            instrumentation.runOnMainSync {
                assertTrue(
                    "Noisy-route handling must clear playWhenReady",
                    wrapper.get()?.player?.playWhenReady == false
                )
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

        FileOutputStream(file).use { output ->
            fun writeInt(value: Int) {
                output.write(value and 0xff)
                output.write(value shr 8 and 0xff)
                output.write(value shr 16 and 0xff)
                output.write(value shr 24 and 0xff)
            }
            fun writeShort(value: Int) {
                output.write(value and 0xff)
                output.write(value shr 8 and 0xff)
            }

            output.write("RIFF".toByteArray())
            writeInt(36 + dataSize)
            output.write("WAVE".toByteArray())
            output.write("fmt ".toByteArray())
            writeInt(16)
            writeShort(1)
            writeShort(channels)
            writeInt(sampleRate)
            writeInt(sampleRate * channels * bitsPerSample / 8)
            writeShort(channels * bitsPerSample / 8)
            writeShort(bitsPerSample)
            output.write("data".toByteArray())
            writeInt(dataSize)
            repeat(dataSize / 2) { index ->
                val sample = (sin(2.0 * PI * 440.0 * index / sampleRate) * 5_000).toInt()
                writeShort(sample)
            }
        }
        return file
    }
}
