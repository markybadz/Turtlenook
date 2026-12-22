package com.turtlenook.app.ui.calm

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/*
 * Original calming music, composed for Turtlenook and played by a tiny synthesiser on the phone.
 * No recordings, no samples and no third-party tracks, so there is nothing to license and nothing
 * to download. Every tune is slow (about 60 beats a minute), in a major key, soft, and loops
 * without a gap, so it suits winding down and sleep.
 */

private const val SR = CalmSoundPlayer.SAMPLE_RATE

/** Frequency of a MIDI note number (60 = middle C). */
internal fun midiHz(note: Int): Double = 440.0 * 2.0.pow((note - 69) / 12.0)

/** One ringing note: a sine with a few soft overtones and its own fade. */
private class Voice {
    var amp = 0.0
    var decay = 1.0
    var attack = 0.0
    var attackStep = 1.0
    var p1 = 0.0; var s1 = 0.0
    var p2 = 0.0; var s2 = 0.0
    var p3 = 0.0; var s3 = 0.0
    var h2 = 0.0; var h3 = 0.0

    fun start(freq: Double, level: Double, ringSeconds: Double, attackSeconds: Double, over2: Double, over3: Double, ratio3: Double = 3.0) {
        amp = level
        decay = exp(-1.0 / (SR * ringSeconds))
        attack = 0.0
        attackStep = 1.0 / (SR * attackSeconds).coerceAtLeast(1.0)
        p1 = 0.0; p2 = 0.0; p3 = 0.0
        s1 = 2 * PI * freq / SR
        s2 = 2 * PI * freq * 2 / SR
        s3 = 2 * PI * freq * ratio3 / SR
        h2 = over2; h3 = over3
    }

    fun next(): Double {
        if (amp < 1e-5) return 0.0
        if (attack < 1.0) attack = (attack + attackStep).coerceAtMost(1.0)
        val out = amp * attack * (sin(p1) + h2 * sin(p2) + h3 * sin(p3))
        p1 += s1; p2 += s2; p3 += s3
        if (p1 > 2 * PI) p1 -= 2 * PI
        if (p2 > 2 * PI) p2 -= 2 * PI
        if (p3 > 2 * PI) p3 -= 2 * PI
        amp *= decay
        return out
    }
}

/**
 * Plays a looping score. Each step is one beat long and holds the notes that start on it
 * (a melody note and/or chord notes). Small random changes in loudness keep it from sounding robotic.
 */
internal abstract class ScoreGenerator(seed: Long, bpm: Double, voices: Int, private val outGain: Double) : SoundGenerator {
    protected val rnd = Random(seed)
    private val pool = Array(voices) { Voice() }
    private val samplesPerBeat = (SR * 60.0 / bpm).toInt()
    private var untilBeat = 0
    private var beat = 0

    /** Called at each beat; start notes with [play]. */
    protected abstract fun onBeat(beat: Int)

    protected fun play(note: Int, level: Double, ring: Double, attack: Double, over2: Double, over3: Double, ratio3: Double = 3.0) {
        val v = pool.minBy { it.amp }
        v.start(midiHz(note), level * (0.9 + rnd.nextDouble() * 0.2), ring, attack, over2, over3, ratio3)
    }

    override fun next(): Float {
        if (untilBeat <= 0) {
            onBeat(beat++)
            untilBeat = samplesPerBeat
        }
        untilBeat--
        var out = 0.0
        for (v in pool) out += v.next()
        return (out * outGain).toFloat()
    }
}

// Chord roots for a gentle I - vi - IV - V loop in C major (C, A minor, F, G), as MIDI notes.
private val CHORDS = arrayOf(
    intArrayOf(48, 55, 60, 64), // C
    intArrayOf(45, 52, 57, 60), // Am
    intArrayOf(41, 48, 53, 57), // F
    intArrayOf(43, 50, 55, 59), // G
)

/** "Lullaby": a music-box melody in 3/4 over soft low notes. 16 bars, then it loops. */
internal class LullabyGenerator(seed: Long) : ScoreGenerator(seed, bpm = 66.0, voices = 8, outGain = 1.6) {
    // Original melody, one note per beat (0 = rest). MIDI notes around C5.
    private val melody = intArrayOf(
        76, 79, 84, 83, 81, 79, 77, 81, 79, 76, 74, 72,
        76, 79, 81, 79, 76, 72, 74, 76, 77, 76, 74, 0,
        76, 79, 84, 83, 81, 79, 77, 81, 79, 76, 74, 72,
        74, 76, 77, 76, 74, 71, 72, 0, 0, 72, 0, 0,
    )
    // One chord per bar (3 beats): C Am F G three times, then F G C C to come home.
    private val barChords = intArrayOf(0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3, 2, 3, 0, 0)
    override fun onBeat(beat: Int) {
        val i = beat % melody.size
        if (i % 3 == 0) {
            val chord = CHORDS[barChords[i / 3]]
            play(chord[0], 0.10, 2.2, 0.02, 0.15, 0.0)
            play(chord[2], 0.05, 2.0, 0.02, 0.1, 0.0)
        }
        val n = melody[i]
        // Bell-like overtone (ratio 4.2) gives the music-box sound.
        if (n > 0) play(n, 0.16, 1.1, 0.003, 0.05, 0.12, 4.2)
    }
}

/** "Soft piano": slow rising and falling broken chords, like someone playing quietly. */
internal class SoftPianoGenerator(seed: Long) : ScoreGenerator(seed, bpm = 120.0, voices = 10, outGain = 1.3) {
    // Eight half-beats per chord: low root, then a gentle up-and-down pattern.
    private val pattern = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1)
    override fun onBeat(beat: Int) {
        val chordIndex = (beat / 8) % 4
        val step = beat % 8
        val c = CHORDS[chordIndex]
        val notes = intArrayOf(c[0], c[1], c[2], c[3], c[2] + 12)
        val n = notes[pattern[step]]
        val level = if (step == 0) 0.17 else 0.11
        play(n, level, if (step == 0) 2.6 else 1.6, 0.006, 0.35, 0.12)
        // Every second time through, add a quiet high note on the first beat for colour.
        if (step == 0 && (beat / 32) % 2 == 1) play(c[3] + 12, 0.06, 2.4, 0.01, 0.2, 0.05)
    }
}

/** "Dreamy": very slow, soft chords that swell in and fade, with no beat at all. */
internal class DreamyGenerator(seed: Long) : ScoreGenerator(seed, bpm = 15.0, voices = 12, outGain = 2.5) {
    override fun onBeat(beat: Int) {
        val c = CHORDS[beat % 4]
        // Slow attack (~1.5 s) and long ring (~4 s) make the chords swell and overlap.
        for ((k, n) in c.withIndex()) {
            play(n + if (k == 0) 0 else 12, if (k == 0) 0.09 else 0.06, 4.0, 1.5, 0.08, 0.0)
        }
    }
}
