package com.puzzlepocket.core.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Every sound effect in the app. All are synthesized in code: original, no audio files or licences. */
enum class Sfx { TAP, MOVE, ROTATE, DROP, MERGE, CLEAR, POUR, FLIP, MATCH, ERROR, WIN, LOSE, COIN, BUY }

/**
 * Builds 16-bit mono PCM for each [Sfx]. Pure Kotlin so it can be unit tested;
 * the Android app plays the samples with AudioTrack, the web preview has a matching WebAudio version.
 */
object SoundSynth {
    const val SAMPLE_RATE = 22_050

    private data class Note(val freq: Double, val start: Double, val dur: Double, val wave: Wave = Wave.SINE, val vol: Double = 0.5, val slideTo: Double? = null)
    private enum class Wave { SINE, SQUARE, TRIANGLE, NOISE }

    private fun recipe(sfx: Sfx): List<Note> = when (sfx) {
        Sfx.TAP -> listOf(Note(880.0, 0.0, 0.04, Wave.TRIANGLE, 0.35))
        Sfx.MOVE -> listOf(Note(520.0, 0.0, 0.035, Wave.TRIANGLE, 0.25))
        Sfx.ROTATE -> listOf(Note(660.0, 0.0, 0.05, Wave.TRIANGLE, 0.3, slideTo = 880.0))
        Sfx.DROP -> listOf(Note(220.0, 0.0, 0.09, Wave.SQUARE, 0.25, slideTo = 110.0), Note(0.0, 0.0, 0.05, Wave.NOISE, 0.15))
        Sfx.MERGE -> listOf(Note(523.25, 0.0, 0.07, Wave.SINE, 0.45), Note(783.99, 0.05, 0.09, Wave.SINE, 0.4))
        Sfx.CLEAR -> listOf(Note(523.25, 0.0, 0.08, Wave.SQUARE, 0.25), Note(659.25, 0.07, 0.08, Wave.SQUARE, 0.25), Note(1046.5, 0.14, 0.14, Wave.SQUARE, 0.25))
        Sfx.POUR -> listOf(Note(400.0, 0.0, 0.12, Wave.SINE, 0.35, slideTo = 900.0))
        Sfx.FLIP -> listOf(Note(0.0, 0.0, 0.05, Wave.NOISE, 0.18), Note(700.0, 0.0, 0.04, Wave.TRIANGLE, 0.2))
        Sfx.MATCH -> listOf(Note(659.25, 0.0, 0.08, Wave.SINE, 0.4), Note(987.77, 0.07, 0.12, Wave.SINE, 0.4))
        Sfx.ERROR -> listOf(Note(196.0, 0.0, 0.16, Wave.SQUARE, 0.25, slideTo = 160.0))
        Sfx.WIN -> listOf(
            Note(523.25, 0.0, 0.12, Wave.TRIANGLE, 0.4), Note(659.25, 0.11, 0.12, Wave.TRIANGLE, 0.4),
            Note(783.99, 0.22, 0.12, Wave.TRIANGLE, 0.4), Note(1046.5, 0.33, 0.35, Wave.TRIANGLE, 0.45),
        )
        Sfx.LOSE -> listOf(Note(392.0, 0.0, 0.18, Wave.TRIANGLE, 0.4), Note(311.13, 0.17, 0.18, Wave.TRIANGLE, 0.4), Note(246.94, 0.34, 0.4, Wave.TRIANGLE, 0.4, slideTo = 220.0))
        Sfx.COIN -> listOf(Note(987.77, 0.0, 0.06, Wave.SQUARE, 0.2), Note(1318.5, 0.05, 0.16, Wave.SQUARE, 0.2))
        Sfx.BUY -> listOf(Note(783.99, 0.0, 0.08, Wave.SINE, 0.4), Note(1046.5, 0.07, 0.08, Wave.SINE, 0.4), Note(1567.98, 0.14, 0.2, Wave.SINE, 0.35))
    }

    fun render(sfx: Sfx): ShortArray {
        val notes = recipe(sfx)
        val total = notes.maxOf { it.start + it.dur }
        val out = DoubleArray((total * SAMPLE_RATE).toInt() + 1)
        val noise = Random(sfx.ordinal)
        for (n in notes) {
            val startIdx = (n.start * SAMPLE_RATE).toInt()
            val len = (n.dur * SAMPLE_RATE).toInt()
            var phase = 0.0
            for (i in 0 until len) {
                val t = i.toDouble() / len
                val f = if (n.slideTo != null) n.freq + (n.slideTo - n.freq) * t else n.freq
                phase += 2 * PI * f / SAMPLE_RATE
                val raw = when (n.wave) {
                    Wave.SINE -> sin(phase)
                    Wave.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
                    Wave.TRIANGLE -> 2 / PI * kotlin.math.asin(sin(phase))
                    Wave.NOISE -> noise.nextDouble(-1.0, 1.0)
                }
                // 5 ms attack, exponential decay: no clicks
                val attack = (i / (0.005 * SAMPLE_RATE)).coerceAtMost(1.0)
                val env = attack * exp(-4.0 * t) * (1 - t)
                out[startIdx + i] += raw * env * n.vol
            }
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.8).toInt().toShort() }
    }
}
