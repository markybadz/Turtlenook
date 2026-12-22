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

/*
 * Well-known tunes whose compositions are long in the public domain (the composers died more than
 * 100 years ago), arranged here for the app's own synthesiser. No recording is used, so there is no
 * performer's copyright either.
 */

/** One note of a tune: MIDI note (0 = rest) and length in beats. */
internal data class N(val note: Int, val beats: Double)

/** Plays a melody plus accompaniment written in beats, on a 16th-note grid, then loops. */
internal open class TuneGenerator(
    seed: Long,
    bpm: Double,
    melody: List<N>,
    /** Accompaniment: (beat, MIDI note, level). */
    accompaniment: List<Triple<Double, Int, Double>>,
    private val melodyLevel: Double,
    private val melodyRing: Double,
    private val bell: Boolean,
    outGain: Double,
) : ScoreGenerator(seed, bpm * 4, voices = 10, outGain = outGain) {
    private val events: Map<Int, List<Pair<Int, Double>>>
    private val loopTicks: Int
    private val accTicks = HashSet<Int>()

    init {
        val map = HashMap<Int, MutableList<Pair<Int, Double>>>()
        var t = 0
        for (n in melody) {
            if (n.note > 0) map.getOrPut(t) { mutableListOf() }.add(n.note to melodyLevel)
            t += (n.beats * 4).toInt()
        }
        for ((beat, note, level) in accompaniment) {
            val tick = (beat * 4).toInt()
            map.getOrPut(tick) { mutableListOf() }.add(note to -level) // negative marks accompaniment
        }
        loopTicks = maxOf(t, (accompaniment.maxOfOrNull { it.first } ?: 0.0).times(4).toInt() + 1)
        events = map
    }

    override fun onBeat(beat: Int) {
        val list = events[beat % loopTicks] ?: return
        for ((note, level) in list) {
            if (level >= 0) {
                if (bell) play(note, level, melodyRing, 0.004, 0.05, 0.12, 4.2)
                else play(note, level, melodyRing, 0.006, 0.35, 0.12)
            } else {
                play(note, -level, 2.6, 0.02, 0.2, 0.0)
            }
        }
    }
}

/** Builds (beat, note, level) entries: one chord per bar, on the given beats of the bar. */
private fun barChords(chords: List<IntArray>, beatsPerBar: Int, onBeats: List<Int>, level: Double, startBeat: Double = 0.0) =
    chords.flatMapIndexed { bar, notes ->
        onBeats.flatMap { b -> notes.map { Triple(startBeat + bar * beatsPerBar + b, it, level) } }
    }

/** Brahms, "Wiegenlied" (Lullaby), Op. 49 No. 4 (1868). Music box, 3/4. */
internal class BrahmsLullabyGenerator(seed: Long) : TuneGenerator(
    seed, bpm = 72.0,
    melody = listOf(
        N(76, .5), N(76, .5),
        N(79, 2.0), N(76, .5), N(76, .5),
        N(79, 2.0), N(76, .5), N(79, .5),
        N(84, 1.0), N(83, 1.5), N(81, .5),
        N(81, 1.0), N(79, 1.0), N(74, .5), N(76, .5),
        N(77, 1.0), N(74, 1.0), N(74, .5), N(76, .5),
        N(77, 2.0), N(74, .5), N(77, .5),
        N(83, .75), N(81, .25), N(79, 1.0), N(83, 1.0),
        N(84, 2.0), N(72, .5), N(72, .5),
        N(84, 2.0), N(81, .5), N(77, .5),
        N(79, 2.0), N(76, .5), N(72, .5),
        N(77, 1.0), N(79, 1.0), N(81, 1.0),
        N(79, 2.0), N(72, .5), N(72, .5),
        N(84, 2.0), N(81, .5), N(77, .5),
        N(79, 2.0), N(76, .5), N(72, .5),
        N(77, 1.0), N(76, 1.0), N(74, 1.0),
        N(72, 3.0), N(0, 2.0),
    ),
    // Low notes on the first beat of each bar (after the 1-beat pickup): C C G G G G G C | F C F C F C G C
    accompaniment = listOf(48, 48, 43, 43, 43, 43, 43, 48, 41, 48, 41, 48, 41, 48, 43, 48, 48)
        .mapIndexed { bar, n -> Triple(1.0 + bar * 3, n, 0.09) },
    melodyLevel = 0.17, melodyRing = 1.3, bell = true, outGain = 1.5,
)

/** "Twinkle, Twinkle, Little Star" (French melody, 1761). Soft piano, slow. */
internal class TwinkleGenerator(seed: Long) : TuneGenerator(
    seed, bpm = 66.0,
    melody = run {
        val a = listOf(72, 72, 79, 79, 81, 81, 79, 0, 77, 77, 76, 76, 74, 74, 72, 0)
        val b = listOf(79, 79, 77, 77, 76, 76, 74, 0, 79, 79, 77, 77, 76, 76, 74, 0)
        (a + b + a).map { N(it, 1.0) }
    },
    // One chord every two beats (C, F or G), following the tune.
    accompaniment = barChords(
        run {
            val a = listOf(0, 0, 1, 0, 1, 0, 2, 0)
            val b = listOf(0, 1, 0, 2, 0, 1, 0, 2)
            (a + b + a).map { arrayOf(intArrayOf(48, 55), intArrayOf(53, 57), intArrayOf(43, 50))[it] }
        },
        beatsPerBar = 2, onBeats = listOf(0), level = 0.07,
    ),
    melodyLevel = 0.15, melodyRing = 1.8, bell = false, outGain = 1.4,
)

/** Satie, "Gymnopédie No. 1" (1888), opening, slow and gentle. Soft piano, 3/4. */
internal class GymnopedieGenerator(seed: Long) : TuneGenerator(
    seed, bpm = 70.0,
    melody = listOf(
        // 4 bars of the rocking chords alone, then the melody.
        N(0, 12.0),
        N(0, 1.0), N(78, 1.0), N(81, 1.0),
        N(79, 1.0), N(78, 1.0), N(73, 1.0),
        N(71, 1.0), N(73, 1.0), N(74, 1.0),
        N(69, 3.0),
        N(66, 9.0),
        N(0, 3.0),
    ),
    // Bass on beat 1, chord on beat 2, alternating Gmaj7 and Dmaj7 every bar (12 bars).
    accompaniment = (0 until 12).flatMap { bar ->
        val start = bar * 3.0
        if (bar % 2 == 0) listOf(Triple(start, 43, 0.10), Triple(start + 1, 59, 0.05), Triple(start + 1, 62, 0.05), Triple(start + 1, 66, 0.05))
        else listOf(Triple(start, 38, 0.10), Triple(start + 1, 57, 0.05), Triple(start + 1, 61, 0.05), Triple(start + 1, 66, 0.05))
    },
    melodyLevel = 0.15, melodyRing = 2.4, bell = false, outGain = 1.5,
)
