package com.jaackdoe.voicedrop.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class SpeechClarityAudioProcessorTest {
    @Test
    fun disabledPresetPreservesPcmSamplesExactly() {
        val source = shortArrayOf(0, 1, -1, 1200, -2400, Short.MAX_VALUE, Short.MIN_VALUE)
        val output = processPcm16(source, enabled = false)
        assertArrayEquals(source, output)
    }

    @Test
    fun disabledPresetPreservesPcmFloatSamplesExactly() {
        val source = floatArrayOf(0f, 0.25f, -0.5f, 0.999f, -0.999f)
        val processor = SpeechClarityAudioProcessor { false }
        processor.configure(AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val input = ByteBuffer.allocateDirect(source.size * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
        source.forEach { input.putFloat(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        val actual = FloatArray(source.size) { output.float }
        processor.reset()

        assertArrayEquals(source, actual, 0f)
    }

    @Test
    fun enabledFloatPresetKeepsNonFiniteAndHotSamplesBounded() {
        val source = floatArrayOf(Float.NaN, Float.POSITIVE_INFINITY, 0.99f, -0.99f, 0.25f)
        val processor = SpeechClarityAudioProcessor { true }
        processor.configure(AudioProcessor.AudioFormat(8_000, 1, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val input = ByteBuffer.allocateDirect(source.size * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
        source.forEach { input.putFloat(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        val actual = FloatArray(output.remaining() / Float.SIZE_BYTES) { output.float }
        processor.reset()

        assertTrue("Enabled float output must be finite", actual.all { it.isFinite() })
        assertTrue("Enabled float output must remain in normalized range", actual.all { it in -1f..1f })
    }

    @Test
    fun enabledPresetReducesLowRumbleAndLiftsSpeechPresence() {
        val lowTone = sineWave(frequencyHz = 100.0, amplitude = 0.08f)
        val presenceTone = sineWave(frequencyHz = 2600.0, amplitude = 0.08f)

        val lowBypass = rms(processPcm16(lowTone, enabled = false))
        val lowEnhanced = rms(processPcm16(lowTone, enabled = true))
        val presenceBypass = rms(processPcm16(presenceTone, enabled = false))
        val presenceEnhanced = rms(processPcm16(presenceTone, enabled = true))

        assertTrue("100 Hz rumble should be attenuated", lowEnhanced < lowBypass * 0.90)
        assertTrue("Speech-presence band should receive a gentle lift", presenceEnhanced > presenceBypass * 1.05)
    }

    @Test
    fun stereoChannelsKeepIndependentFilterState() {
        val left = sineWave(frequencyHz = 100.0, amplitude = 0.08f)
        val right = sineWave(frequencyHz = 2600.0, amplitude = 0.08f)
        val interleaved = ShortArray(left.size * 2)
        for (index in left.indices) {
            interleaved[index * 2] = left[index]
            interleaved[index * 2 + 1] = right[index]
        }

        val stereoOutput = processPcm16(interleaved, enabled = true, channels = 2)
        val leftOutput = processPcm16(left, enabled = true)
        val rightOutput = processPcm16(right, enabled = true)
        assertArrayEquals(leftOutput, ShortArray(left.size) { stereoOutput[it * 2] })
        assertArrayEquals(rightOutput, ShortArray(right.size) { stereoOutput[it * 2 + 1] })
    }

    @Test
    fun enabledPresetKeepsHotPcmWithinRepresentableRange() {
        val hotTone = sineWave(frequencyHz = 2600.0, amplitude = 0.99f)
        val output = processPcm16(hotTone, enabled = true)

        assertTrue("The limiter should retain a useful output level", output.any { abs(it.toInt()) > 30_000 })
        assertTrue("Soft limiter should avoid repeated full-scale clipping", output.count { abs(it.toInt()) == Short.MAX_VALUE.toInt() } < output.size / 20)
    }

    private fun processPcm16(source: ShortArray, enabled: Boolean, channels: Int = 1): ShortArray {
        val processor = SpeechClarityAudioProcessor { enabled }
        processor.configure(AudioProcessor.AudioFormat(48_000, channels, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        val input = ByteBuffer.allocateDirect(source.size * Short.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
        source.forEach { input.putShort(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        val result = ShortArray(output.remaining() / Short.SIZE_BYTES)
        for (index in result.indices) result[index] = output.short
        processor.reset()
        return result
    }

    private fun sineWave(frequencyHz: Double, amplitude: Float): ShortArray {
        val sampleRate = 48_000.0
        return ShortArray(4_800) { index ->
            (sin(2.0 * PI * frequencyHz * index / sampleRate) * amplitude * Short.MAX_VALUE)
                .roundToInt()
                .toShort()
        }
    }

    private fun rms(samples: ShortArray): Double {
        val start = samples.size / 4
        val meanSquare = samples.drop(start).map { value ->
            val normalized = value / 32768.0
            normalized * normalized
        }.average()
        return kotlin.math.sqrt(meanSquare)
    }
}
