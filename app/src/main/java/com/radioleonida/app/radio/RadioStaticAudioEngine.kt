package com.radioleonida.app.radio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Chiado analógico curto de sintonia FM com estalo mecânico de botão.
 * Gerado localmente via AudioTrack, sem precisar de arquivos de áudio extras.
 */
class RadioStaticAudioEngine {

    suspend fun playTuningBurst(durationMs: Int = 290, volume: Float = 0.24f) = withContext(Dispatchers.IO) {
        if (volume <= 0.01f) return@withContext
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)

            var pink0 = 0.0
            var pink1 = 0.0
            var pink2 = 0.0
            var phase = 0.0

            val startFreq = 460.0 + Random.nextDouble(-60.0, 90.0)
            val endFreq = 1320.0 + Random.nextDouble(-120.0, 160.0)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val env = when {
                    t < 0.04 -> t / 0.04
                    t < 0.72 -> 1.0 - 0.14 * sin(t * PI * 3.0)
                    else -> ((1.0 - t) / 0.28).coerceIn(0.0, 1.0)
                }
                val white = Random.nextDouble(-1.0, 1.0)
                pink0 = 0.997 * pink0 + white * 0.029
                pink1 = 0.985 * pink1 + white * 0.032
                pink2 = 0.950 * pink2 + white * 0.048
                val hiss = (pink0 + pink1 + pink2 + white * 0.13) * 1.15

                val freq = startFreq + (endFreq - startFreq) * t * t
                phase += (2.0 * PI * freq) / sampleRate
                val whistle = sin(phase) * 0.14 * sin(t * PI)

                val click = if (i < 22) (1.0 - i / 22.0) * 0.75 else 0.0
                val sample = ((hiss + whistle + click) * env * volume).coerceIn(-0.98, 0.98)
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 35L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Ignora em aparelhos sem saída de áudio disponível
        }
    }
}
