package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    @Volatile
    var enabled: Boolean = true

    private val pentatonicHz = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50, 1174.66)

    fun playSwap() {
        if (!enabled) return
        playTone(freqHz = 420.0, durationMs = 70, volume = 0.25, sweepToHz = 560.0)
    }

    fun playInvalidSwap() {
        if (!enabled) return
        playTone(freqHz = 210.0, durationMs = 120, volume = 0.28, sweepToHz = 140.0)
    }

    fun playMatch(combo: Int) {
        if (!enabled) return
        val noteIdx = (combo - 1).coerceIn(0, pentatonicHz.lastIndex)
        val base = pentatonicHz[noteIdx]
        playTone(freqHz = base, durationMs = 150, volume = 0.36, harmonic = true)
    }

    fun playFlameBlast() {
        if (!enabled) return
        playTone(freqHz = 180.0, durationMs = 240, volume = 0.42, sweepToHz = 75.0, harmonic = true)
    }

    fun playStarZap() {
        if (!enabled) return
        playTone(freqHz = 987.77, durationMs = 220, volume = 0.38, sweepToHz = 1480.0, harmonic = true)
    }

    fun playHypercube() {
        if (!enabled) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
            for (n in notes) {
                playToneSync(n, durationMs = 95, volume = 0.34, harmonic = true)
            }
        }
    }

    fun playHint() {
        if (!enabled) return
        playTone(freqHz = 880.0, durationMs = 110, volume = 0.24, sweepToHz = 1174.66)
    }

    fun playLevelUp() {
        if (!enabled) return
        scope.launch {
            val arpeggio = listOf(523.25, 659.25, 783.99, 1046.50)
            for (note in arpeggio) {
                playToneSync(note, durationMs = 130, volume = 0.38, harmonic = true)
            }
        }
    }

    private fun playTone(
        freqHz: Double,
        durationMs: Int,
        volume: Double,
        sweepToHz: Double = freqHz,
        harmonic: Boolean = false
    ) {
        scope.launch {
            playToneSync(freqHz, durationMs, volume, sweepToHz, harmonic)
        }
    }

    private suspend fun playToneSync(
        freqHz: Double,
        durationMs: Int,
        volume: Double,
        sweepToHz: Double = freqHz,
        harmonic: Boolean = false
    ) {
        try {
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
            val buffer = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val currentFreq = freqHz + (sweepToHz - freqHz) * t
                val envelope = exp(-4.5 * t) * (1.0 - exp(-40.0 * t))
                phase += 2.0 * PI * currentFreq / sampleRate
                val primary = sin(phase)
                val overtone = if (harmonic) 0.35 * sin(phase * 2.0) else 0.0
                val sample = ((primary + overtone) * envelope * volume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            delay(durationMs.toLong() + 20L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio device unavailable in headless test environments
        }
    }
}
