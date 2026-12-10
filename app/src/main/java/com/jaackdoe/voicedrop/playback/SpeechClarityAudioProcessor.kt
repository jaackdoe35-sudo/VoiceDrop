package com.jaackdoe.voicedrop.playback

import androidx.media3.common.C
import androidx.media3.common.UnstableApi
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Optional speech-oriented playback EQ.
 *
 * The preset gently attenuates low-frequency rumble and adds a small presence lift.
 * It does not denoise, remove room echo, or control the phone microphone. It is OFF
 * by default and remains user-selectable because the acoustic result is device- and
 * room-dependent.
 */
@UnstableApi
internal class SpeechClarityAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var enabled: Boolean = false

    private var channelCount = 0
    private var highPass: Biquad? = null
    private var presence: Biquad? = null

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (
            inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.sampleRate <= 0 || inputAudioFormat.channelCount <= 0) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }

        channelCount = inputAudioFormat.channelCount
        val sampleRate = inputAudioFormat.sampleRate.toDouble()
        highPass = Biquad.highPass(sampleRate, minOf(90.0, sampleRate * 0.12), 0.707)
        presence = Biquad.peaking(sampleRate, minOf(2600.0, sampleRate * 0.32), 0.85, 1.5)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val encoding = inputAudioFormat.encoding
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val byteCount = inputBuffer.remaining()
        check(byteCount % bytesPerSample == 0) { "PCM input buffer is not sample-aligned." }

        val input = inputBuffer.order(ByteOrder.nativeOrder())
        val output = replaceOutputBuffer(byteCount).order(ByteOrder.nativeOrder())
        var channel = 0

        while (input.hasRemaining()) {
            if (!enabled) {
                // Preserve the source bit-for-bit while the experimental preset is off.
                if (encoding == C.ENCODING_PCM_FLOAT) output.putFloat(input.float)
                else output.putShort(input.short)
            } else {
                val source = if (encoding == C.ENCODING_PCM_FLOAT) {
                    input.float
                } else {
                    input.short / 32768f
                }
                val finiteSource = if (source.isFinite()) source else 0f
                val filtered = presence?.process(highPass?.process(finiteSource, channel) ?: finiteSource, channel)
                    ?: finiteSource
                val limited = softLimit(filtered)

                if (encoding == C.ENCODING_PCM_FLOAT) {
                    output.putFloat(limited.coerceIn(-1f, 1f))
                } else {
                    val pcm = (limited.coerceIn(-1f, 0.9999695f) * 32768f)
                        .roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    output.putShort(pcm.toShort())
                }
            }
            channel = (channel + 1) % channelCount
        }

        output.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        highPass?.reset()
        presence?.reset()
    }

    override fun onReset() {
        channelCount = 0
        highPass = null
        presence = null
    }

    private fun softLimit(sample: Float): Float {
        val magnitude = abs(sample)
        if (magnitude <= LIMIT_THRESHOLD) return sample
        val limited = LIMIT_THRESHOLD + (1f - LIMIT_THRESHOLD) *
            tanh(((magnitude - LIMIT_THRESHOLD) / (1f - LIMIT_THRESHOLD)).toDouble()).toFloat()
        return if (sample < 0f) -limited else limited
    }

    private class Biquad(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float,
        channels: Int
    ) {
        private val z1 = FloatArray(channels)
        private val z2 = FloatArray(channels)

        fun process(sample: Float, channel: Int): Float {
            val result = b0 * sample + z1[channel]
            z1[channel] = b1 * sample - a1 * result + z2[channel]
            z2[channel] = b2 * sample - a2 * result
            return result
        }

        fun reset() {
            z1.fill(0f)
            z2.fill(0f)
        }

        companion object {
            fun highPass(sampleRate: Double, frequency: Double, q: Double): Biquad {
                val omega = 2.0 * PI * frequency / sampleRate
                val cosine = cos(omega)
                val alpha = sin(omega) / (2.0 * q)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = (((1.0 + cosine) / 2.0) / a0).toFloat(),
                    b1 = (-(1.0 + cosine) / a0).toFloat(),
                    b2 = (((1.0 + cosine) / 2.0) / a0).toFloat(),
                    a1 = ((-2.0 * cosine) / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat(),
                    channels = activeChannelCount
                )
            }

            fun peaking(sampleRate: Double, frequency: Double, q: Double, gainDb: Double): Biquad {
                val amplitude = 10.0.pow(gainDb / 40.0)
                val omega = 2.0 * PI * frequency / sampleRate
                val cosine = cos(omega)
                val alpha = sin(omega) / (2.0 * q)
                val a0 = 1.0 + alpha / amplitude
                return Biquad(
                    b0 = ((1.0 + alpha * amplitude) / a0).toFloat(),
                    b1 = ((-2.0 * cosine) / a0).toFloat(),
                    b2 = ((1.0 - alpha * amplitude) / a0).toFloat(),
                    a1 = ((-2.0 * cosine) / a0).toFloat(),
                    a2 = ((1.0 - alpha / amplitude) / a0).toFloat(),
                    channels = activeChannelCount
                )
            }

            // Set immediately before coefficient creation to keep channel state isolated.
            var activeChannelCount: Int = 1
        }
    }

    private companion object {
        const val LIMIT_THRESHOLD = 0.92f
    }
}
