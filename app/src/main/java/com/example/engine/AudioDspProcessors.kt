package com.example.engine

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lightweight mobile-friendly voice noise reduction DSP:
 * 1) First-order high-pass filter (~95 Hz) removes mic rumble, wind, and AC hum.
 * 2) Smooth soft-knee noise gate attenuates background hiss during quiet gaps without cutting speech.
 */
@OptIn(UnstableApi::class)
class NoiseReductionAudioProcessor(
    private val strength: Float = 0.55f
) : BaseAudioProcessor() {

    private var prevIn = FloatArray(2)
    private var prevOut = FloatArray(2)
    private var envelope = 0f
    private var gateGain = 1f

    @Throws(UnhandledAudioFormatException::class)
    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        val ch = inputAudioFormat.channelCount.coerceAtLeast(1)
        prevIn = FloatArray(ch)
        prevOut = FloatArray(ch)
        return inputAudioFormat
    }

    override fun onFlush() {
        prevIn.fill(0f)
        prevOut.fill(0f)
        envelope = 0f
        gateGain = 1f
    }

    override fun onReset() {
        onFlush()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val clampedStrength = strength.coerceIn(0f, 1f)
        if (clampedStrength < 0.05f) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val hpAlpha = 0.986f
        val threshold = 0.008f + clampedStrength * 0.028f
        val floorGain = (1f - clampedStrength * 0.80f).coerceIn(0.15f, 1f)

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                var frameCh = 0
                var framePeak = 0f
                while (inputBuffer.remaining() >= 2) {
                    val raw = inputBuffer.short.toFloat() / 32768f
                    val hp = hpAlpha * (prevOut[frameCh] + raw - prevIn[frameCh])
                    prevIn[frameCh] = raw
                    prevOut[frameCh] = hp

                    val absHp = abs(hp)
                    if (absHp > framePeak) framePeak = absHp

                    val processed = (hp * gateGain).coerceIn(-1f, 1f)
                    val outShort = (processed * 32767f).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    outputBuffer.putShort(outShort.toShort())

                    frameCh++
                    if (frameCh >= channels) {
                        val envCoeff = if (framePeak > envelope) 0.08f else 0.002f
                        envelope += (framePeak - envelope) * envCoeff
                        val targetGate = if (envelope >= threshold) {
                            1f
                        } else {
                            val ratio = (envelope / threshold).coerceIn(0f, 1f)
                            floorGain + (1f - floorGain) * ratio * ratio
                        }
                        val gateCoeff = if (targetGate > gateGain) 0.03f else 0.004f
                        gateGain += (targetGate - gateGain) * gateCoeff
                        frameCh = 0
                        framePeak = 0f
                    }
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                var frameCh = 0
                var framePeak = 0f
                while (inputBuffer.remaining() >= 4) {
                    val raw = inputBuffer.float
                    val hp = hpAlpha * (prevOut[frameCh] + raw - prevIn[frameCh])
                    prevIn[frameCh] = raw
                    prevOut[frameCh] = hp

                    val absHp = abs(hp)
                    if (absHp > framePeak) framePeak = absHp

                    outputBuffer.putFloat((hp * gateGain).coerceIn(-1f, 1f))

                    frameCh++
                    if (frameCh >= channels) {
                        val envCoeff = if (framePeak > envelope) 0.08f else 0.002f
                        envelope += (framePeak - envelope) * envCoeff
                        val targetGate = if (envelope >= threshold) {
                            1f
                        } else {
                            val ratio = (envelope / threshold).coerceIn(0f, 1f)
                            floorGain + (1f - floorGain) * ratio * ratio
                        }
                        val gateCoeff = if (targetGate > gateGain) 0.03f else 0.004f
                        gateGain += (targetGate - gateGain) * gateCoeff
                        frameCh = 0
                        framePeak = 0f
                    }
                }
            }
        }
        outputBuffer.flip()
    }
}

/**
 * Automatically ducks background music volume smoothly whenever a Track 2 voiceover interval is active.
 */
@OptIn(UnstableApi::class)
class DuckingVolumeAudioProcessor(
    private val baseVolume: Float,
    private val duckMultiplier: Float,
    private val voiceIntervalsMs: List<Pair<Long, Long>>,
    private val clipTimelineStartMs: Long
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L
    private var currentGain: Float = baseVolume

    @Throws(UnhandledAudioFormatException::class)
    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedFrames = 0L
        currentGain = baseVolume
    }

    override fun onReset() {
        onFlush()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val glideCoeff = (1f / (sampleRate * 0.14f)).coerceIn(0.0001f, 0.02f)

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                var ch = 0
                while (inputBuffer.remaining() >= 2) {
                    val sample = inputBuffer.short.toInt()
                    val scaled = (sample * currentGain).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    outputBuffer.putShort(scaled.toShort())

                    ch++
                    if (ch >= channels) {
                        processedFrames++
                        ch = 0
                        val timeMs = clipTimelineStartMs + (processedFrames * 1000L) / sampleRate
                        val inVoice = isInsideVoice(timeMs)
                        val target = if (inVoice) baseVolume * duckMultiplier else baseVolume
                        currentGain += (target - currentGain) * glideCoeff
                    }
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                var ch = 0
                while (inputBuffer.remaining() >= 4) {
                    val sample = inputBuffer.float
                    outputBuffer.putFloat((sample * currentGain).coerceIn(-1.0f, 1.0f))

                    ch++
                    if (ch >= channels) {
                        processedFrames++
                        ch = 0
                        val timeMs = clipTimelineStartMs + (processedFrames * 1000L) / sampleRate
                        val inVoice = isInsideVoice(timeMs)
                        val target = if (inVoice) baseVolume * duckMultiplier else baseVolume
                        currentGain += (target - currentGain) * glideCoeff
                    }
                }
            }
        }
        outputBuffer.flip()
    }

    private fun isInsideVoice(timeMs: Long): Boolean {
        for (i in voiceIntervalsMs.indices) {
            val (start, end) = voiceIntervalsMs[i]
            if (timeMs in (start - 80L)..(end + 140L)) {
                return true
            }
        }
        return false
    }
}
