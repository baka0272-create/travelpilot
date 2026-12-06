package com.travelpilot.app.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.sin

enum class CozySoundEffect {
    WATER_BUBBLE,
    WOOD_CHIME,
    WIND_BELL,
    CAT_PURR,
    COZY_SELECT,
    COZY_HOVER,
    SPARKLE_ADD,
    FOOTSTEP,
    DISCOVER_ALERT,
    STAMP_COLLECT
}

/**
 * Generates warm Stardew Valley-inspired analog chiptune sound effects in memory
 * using triangle waves, soft woody overtones, and gentle pitch-bend envelopes.
 */
object CozyPixelSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private const val SAMPLE_RATE = 22050

    fun playForObjectId(objectId: String, muted: Boolean) {
        if (muted) return
        val effect = when {
            objectId.contains("steam") || objectId.contains("shishiodoshi") -> CozySoundEffect.WATER_BUBBLE
            objectId.contains("furin") || objectId.contains("vending") -> CozySoundEffect.WIND_BELL
            objectId.contains("cat") -> CozySoundEffect.CAT_PURR
            else -> CozySoundEffect.WOOD_CHIME
        }
        play(effect, muted = false)
    }

    fun playHover(muted: Boolean) {
        if (muted) return
        play(CozySoundEffect.COZY_HOVER, muted = false)
    }

    fun play(effect: CozySoundEffect, muted: Boolean = false) {
        if (muted) return
        scope.launch {
            runCatching {
                val samples = synthesizeSamples(effect)
                val bufferSizeBytes = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 70L
                    delay(durationMs)
                    runCatching { track.stop() }
                }
                runCatching { track.release() }
            }
        }
    }

    private fun triangleWave(phaseRad: Double): Double =
        (2.0 / PI) * asin(sin(phaseRad))

    private fun synthesizeSamples(effect: CozySoundEffect): ShortArray {
        val notesHz: List<Double> = when (effect) {
            CozySoundEffect.WATER_BUBBLE -> listOf(392.0, 523.25, 659.25)        // G4 -> C5 -> E5 warm water plop
            CozySoundEffect.WOOD_CHIME -> listOf(329.63, 440.0, 523.25)          // E4 -> A4 -> C5 cedar marimba
            CozySoundEffect.WIND_BELL -> listOf(659.25, 880.0, 1174.66)          // E5 -> A5 -> D6 glass bell chime
            CozySoundEffect.CAT_PURR -> listOf(523.25, 659.25, 587.33)           // C5 -> E5 -> D5 playful meow chirp
            CozySoundEffect.COZY_SELECT -> listOf(440.0, 587.33)                 // A4 -> D5 wooden menu click
            CozySoundEffect.COZY_HOVER -> listOf(523.25)                         // C5 ultra-short wooden slot tick
            CozySoundEffect.SPARKLE_ADD -> listOf(523.25, 659.25, 783.99, 1046.5)// Stardew item-collect arpeggio
            CozySoundEffect.FOOTSTEP -> listOf(196.0)                            // G3 soft cushioned step pat
            CozySoundEffect.DISCOVER_ALERT -> listOf(987.77, 1318.51)            // B5 -> E6 crisp '!' alert chime
            CozySoundEffect.STAMP_COLLECT -> listOf(587.33, 739.99, 880.0, 1174.66) // D5 -> F#5 -> A5 -> D6 joyful stamp fanfare
        }
        val isHover = effect == CozySoundEffect.COZY_HOVER
        val isStep = effect == CozySoundEffect.FOOTSTEP
        val noteDurationSec = when {
            isStep -> 0.035
            isHover -> 0.045
            effect == CozySoundEffect.DISCOVER_ALERT -> 0.065
            effect == CozySoundEffect.STAMP_COLLECT -> 0.095
            else -> 0.115
        }
        val tailSec = when {
            isStep -> 0.03
            isHover -> 0.04
            else -> 0.16
        }
        val totalDurationSec = notesHz.size * noteDurationSec + tailSec
        val totalSamples = (SAMPLE_RATE * totalDurationSec).toInt().coerceAtLeast(1)
        val buffer = DoubleArray(totalSamples)

        notesHz.forEachIndexed { idx, baseFreq ->
            val startIdx = (idx * noteDurationSec * SAMPLE_RATE).toInt()
            val len = ((noteDurationSec + tailSec) * SAMPLE_RATE).toInt()
            var phase = 0.0
            for (i in 0 until len) {
                val samplePos = startIdx + i
                if (samplePos >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (t / 0.008).coerceIn(0.0, 1.0)
                val decayRate = when {
                    isStep -> 42.0
                    isHover -> 32.0
                    else -> 10.5
                }
                val decay = exp(-t * decayRate)

                // Analog pitch glide (gentle upward "plop" for bubbles/cat, crisp chirp for alert)
                val pitchMod = when (effect) {
                    CozySoundEffect.WATER_BUBBLE -> 1.0 + 0.18 * (1.0 - exp(-t * 22.0))
                    CozySoundEffect.CAT_PURR -> 1.0 + 0.09 * sin(t * 28.0)
                    CozySoundEffect.DISCOVER_ALERT -> 1.0 + 0.05 * (1.0 - exp(-t * 30.0))
                    else -> 1.0 + 0.015 * exp(-t * 35.0)
                }
                val instFreq = baseFreq * pitchMod
                phase += 2.0 * PI * instFreq / SAMPLE_RATE

                // Blend warm chiptune triangle wave + soft sinusoidal body + gentle 2x woody overtone
                val wave = triangleWave(phase) * 0.58 +
                    sin(phase) * 0.28 +
                    triangleWave(phase * 2.0) * 0.12
                buffer[samplePos] += wave * attack * decay
            }
        }

        val volumeScale = when {
            isStep -> 0.09
            isHover -> 0.12
            else -> 0.24
        }
        return ShortArray(totalSamples) { i ->
            (buffer[i] * volumeScale * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
