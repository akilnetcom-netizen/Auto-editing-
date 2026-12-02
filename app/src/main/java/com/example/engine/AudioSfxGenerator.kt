package com.example.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class BuiltInSfxType(val id: String, val fileName: String, val durationMs: Long) {
    NEWS_ALERT("news_alert", "sfx_news_alert.wav", 950L),
    WHOOSH("whoosh", "sfx_whoosh.wav", 650L),
    POP_CLICK("pop_click", "sfx_pop_click.wav", 260L),
    CAMERA_SHUTTER("shutter", "sfx_camera_shutter.wav", 340L),
    BASS_HIT("bass_hit", "sfx_bass_hit.wav", 700L),
    RISER_SWISH("riser", "sfx_riser_swish.wav", 1150L)
}

/**
 * Generates crisp 16-bit 44.1 kHz mono WAV sound effects completely offline into app internal storage.
 */
object AudioSfxGenerator {

    private const val SAMPLE_RATE = 44100

    suspend fun getOrGenerateSfxFile(context: Context, type: BuiltInSfxType): File =
        withContext(Dispatchers.IO) {
            val sfxDir = File(context.filesDir, "sfx").apply { mkdirs() }
            val outFile = File(sfxDir, type.fileName)
            if (outFile.exists() && outFile.length() > 128L) {
                return@withContext outFile
            }
            val pcmSamples = synthesize(type)
            writeWavFile(outFile, pcmSamples)
            outFile
        }

    private fun synthesize(type: BuiltInSfxType): ShortArray {
        val totalSamples = ((type.durationMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(1024)
        val samples = ShortArray(totalSamples)
        val rng = Random(type.ordinal * 997 + 17)

        when (type) {
            BuiltInSfxType.NEWS_ALERT -> {
                var phase1 = 0.0
                var phase2 = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val noteProgress = (t % 0.23) / 0.23
                    val f1 = if (t < 0.23) 784.0 else if (t < 0.46) 987.77 else 1174.66
                    val env = exp(-noteProgress * 4.5) * (1.0 - t / (type.durationMs / 1000.0)).coerceIn(0.1, 1.0)
                    phase1 += 2.0 * PI * f1 / SAMPLE_RATE
                    phase2 += 2.0 * PI * (f1 * 1.5) / SAMPLE_RATE
                    val v = (0.72 * sin(phase1) + 0.28 * sin(phase2)) * env
                    samples[i] = (v * 26000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            BuiltInSfxType.WHOOSH -> {
                var lowPassed = 0.0
                for (i in 0 until totalSamples) {
                    val u = i.toDouble() / totalSamples
                    val env = sin(PI * u) * sin(PI * u)
                    val white = rng.nextDouble(-1.0, 1.0)
                    val alpha = 0.04 + 0.22 * sin(PI * u)
                    lowPassed += alpha * (white - lowPassed)
                    val v = lowPassed * env * 1.6
                    samples[i] = (v * 26000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            BuiltInSfxType.POP_CLICK -> {
                var phase = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 900.0 * exp(-t * 18.0) + 180.0
                    val env = exp(-t * 22.0)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val v = sin(phase) * env
                    samples[i] = (v * 29000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            BuiltInSfxType.CAMERA_SHUTTER -> {
                val mid = totalSamples / 2
                for (i in 0 until totalSamples) {
                    val pulse1 = if (i < mid) exp(-(i.toDouble() / SAMPLE_RATE) * 55.0) else 0.0
                    val pulse2 = if (i >= mid) exp(-((i - mid).toDouble() / SAMPLE_RATE) * 48.0) else 0.0
                    val click = (rng.nextDouble(-1.0, 1.0) * 0.7 + sin(i * 0.35) * 0.3) * (pulse1 + pulse2)
                    samples[i] = (click * 27000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            BuiltInSfxType.BASS_HIT -> {
                var phase = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 155.0 * exp(-t * 7.5) + 42.0
                    val env = exp(-t * 4.8)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val v = (0.85 * sin(phase) + 0.15 * sin(phase * 2.0)) * env
                    samples[i] = (v * 30000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            BuiltInSfxType.RISER_SWISH -> {
                var phase = 0.0
                var lp = 0.0
                val durS = type.durationMs / 1000.0
                for (i in 0 until totalSamples) {
                    val u = i.toDouble() / totalSamples
                    val freq = 220.0 + 1300.0 * (u * u)
                    val env = (u * u).coerceIn(0.0, 1.0) * (1.0 - ((u - 0.92).coerceAtLeast(0.0) / 0.08))
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val noise = rng.nextDouble(-1.0, 1.0)
                    lp += (0.05 + 0.3 * u) * (noise - lp)
                    val v = (0.55 * sin(phase) + 0.45 * lp) * env
                    samples[i] = (v * 25000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
        }
        return samples
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val byteDataLen = pcm.size * 2
        val totalDataLen = byteDataLen + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Channels = Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(byteDataLen)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(byteDataLen).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm) {
            pcmBuffer.putShort(s)
        }

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
            out.flush()
        }
    }
}
