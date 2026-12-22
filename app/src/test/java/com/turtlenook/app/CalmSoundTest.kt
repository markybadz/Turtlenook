package com.turtlenook.app

import com.turtlenook.app.ui.calm.BrahmsLullabyGenerator
import com.turtlenook.app.ui.calm.CalmSound
import com.turtlenook.app.ui.calm.CalmSoundPlayer
import com.turtlenook.app.ui.calm.SoundGroup
import com.turtlenook.app.ui.calm.CanonGenerator
import com.turtlenook.app.ui.calm.FrereJacquesGenerator
import com.turtlenook.app.ui.calm.GreensleevesGenerator
import com.turtlenook.app.ui.calm.OdeToJoyGenerator
import com.turtlenook.app.ui.calm.ChimesGenerator
import com.turtlenook.app.ui.calm.GymnopedieGenerator
import com.turtlenook.app.ui.calm.TwinkleGenerator
import com.turtlenook.app.ui.calm.DreamyGenerator
import com.turtlenook.app.ui.calm.LullabyGenerator
import com.turtlenook.app.ui.calm.SoftPianoGenerator
import com.turtlenook.app.ui.calm.OceanGenerator
import com.turtlenook.app.ui.calm.RainGenerator
import com.turtlenook.app.ui.calm.SoundGenerator
import com.turtlenook.app.ui.calm.SoundLevel
import com.turtlenook.app.ui.calm.WhooshGenerator
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class CalmSoundTest {
    private val generators: Map<String, () -> SoundGenerator> = mapOf(
        "rain" to { RainGenerator(1) },
        "ocean" to { OceanGenerator(2) },
        "whoosh" to { WhooshGenerator(3) },
        "chimes" to { ChimesGenerator(4) },
        "lullaby" to { LullabyGenerator(5) },
        "soft piano" to { SoftPianoGenerator(6) },
        "dreamy" to { DreamyGenerator(7) },
        "brahms lullaby" to { BrahmsLullabyGenerator(8) },
        "twinkle" to { TwinkleGenerator(9) },
        "gymnopedie" to { GymnopedieGenerator(10) },
        "canon" to { CanonGenerator(11) },
        "greensleeves" to { GreensleevesGenerator(12) },
        "frere jacques" to { FrereJacquesGenerator(13) },
        "ode to joy" to { OdeToJoyGenerator(14) },
    )

    /** 30 seconds of each sound: never clips, is never silent, and stays gentle on average. */
    @Test
    fun soundsStayGentleAndNeverClip() {
        for ((name, make) in generators) {
            val g = make()
            var peak = 0f
            var sumSq = 0.0
            val n = 22_050 * 30
            repeat(n) {
                val s = g.next()
                assertTrue("$name produced NaN", !s.isNaN())
                peak = maxOf(peak, abs(s))
                sumSq += s * s
            }
            val rms = sqrt(sumSq / n)
            // Even at the loudest step the output stays well inside full scale.
            assertTrue("$name peak too high: $peak", peak * SoundLevel.LOUDER.gain < 0.97f)
            assertTrue("$name is silent (rms $rms)", rms > 0.01)
            assertTrue("$name too loud on average (rms $rms)", rms < 0.6)
        }
    }

    /** Every entry is either a recording or has a generator, and recordings are never used twice. */
    @Test
    fun everySoundCanBePlayed() {
        CalmSound.entries.filter { it.recording == null }.forEach { CalmSoundPlayer.generatorFor(it, seed = 1).next() }
        val recordings = CalmSound.entries.mapNotNull { it.recording }
        assertTrue(recordings.isNotEmpty() && recordings.size == recordings.toSet().size)
        assertTrue(SoundGroup.entries.all { g -> CalmSound.entries.any { it.group == g } })
    }

    @Test
    fun loudnessStepsRiseAndNeverReachFullVolume() {
        assertTrue(SoundLevel.entries.all { it.gain < 1f })
        assertTrue(SoundLevel.SOFT.gain < SoundLevel.MEDIUM.gain && SoundLevel.MEDIUM.gain < SoundLevel.LOUDER.gain)
    }
}
