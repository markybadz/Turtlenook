package com.turtlenook.app.ui.calm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.turtlenook.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Headings in the picker, in the order they are shown. */
enum class SoundGroup(@StringRes val titleRes: Int) {
    TUNES(R.string.sound_group_music),
    PIANO(R.string.sound_group_piano),
    UKULELE(R.string.sound_group_ukulele),
    AMBIENT(R.string.sound_group_ambient),
    NATURE(R.string.sound_group_sounds),
}

/**
 * The calming sounds and music. Entries without a [recording] are made on the phone. The others are
 * free-licence recordings bundled in res/raw, so everything works offline. Their sources and licences
 * are in docs/MUSIC_CREDITS.md and on the About screen; keep both up to date when adding one.
 */
enum class CalmSound(
    val emoji: String,
    @StringRes val labelRes: Int,
    val group: SoundGroup = SoundGroup.NATURE,
    @RawRes val recording: Int? = null,
) {
    LULLABY("🎶", R.string.music_lullaby, SoundGroup.TUNES),
    SOFT_PIANO("🎹", R.string.music_soft_piano, SoundGroup.TUNES),
    DREAMY("🌙", R.string.music_dreamy, SoundGroup.TUNES),
    BRAHMS_LULLABY("🧸", R.string.music_brahms_lullaby, SoundGroup.TUNES),
    TWINKLE("⭐", R.string.music_twinkle, SoundGroup.TUNES),
    GYMNOPEDIE("🕊️", R.string.music_gymnopedie, SoundGroup.TUNES),
    CANON("🎻", R.string.music_canon, SoundGroup.TUNES),
    GREENSLEEVES("🍃", R.string.music_greensleeves, SoundGroup.TUNES),
    FRERE_JACQUES("🔔", R.string.music_frere_jacques, SoundGroup.TUNES),
    ODE_TO_JOY("☀️", R.string.music_ode_to_joy, SoundGroup.TUNES),
    BACH_ARIA("🎹", R.string.music_bach_aria, SoundGroup.PIANO, R.raw.bach_aria),
    BACH_PRELUDE_1("🌅", R.string.music_bach_prelude_1, SoundGroup.PIANO, R.raw.bach_prelude_1),
    BACH_PRELUDE_4("🌧️", R.string.music_bach_prelude_4, SoundGroup.PIANO, R.raw.bach_prelude_4),
    BACH_PRELUDE_9("🌼", R.string.music_bach_prelude_9, SoundGroup.PIANO, R.raw.bach_prelude_9),
    BACH_PRELUDE_12("🍂", R.string.music_bach_prelude_12, SoundGroup.PIANO, R.raw.bach_prelude_12),
    BACH_PRELUDE_16("🌿", R.string.music_bach_prelude_16, SoundGroup.PIANO, R.raw.bach_prelude_16),
    BACH_PRELUDE_22("🌌", R.string.music_bach_prelude_22, SoundGroup.PIANO, R.raw.bach_prelude_22),
    BACH_VARIATION_7("🦋", R.string.music_bach_variation_7, SoundGroup.PIANO, R.raw.bach_variation_7),
    BACH_VARIATION_13("☁️", R.string.music_bach_variation_13, SoundGroup.PIANO, R.raw.bach_variation_13),
    BACH_VARIATION_15("🌲", R.string.music_bach_variation_15, SoundGroup.PIANO, R.raw.bach_variation_15),
    BACH_VARIATION_18("🐦", R.string.music_bach_variation_18, SoundGroup.PIANO, R.raw.bach_variation_18),
    BACH_VARIATION_21("🌾", R.string.music_bach_variation_21, SoundGroup.PIANO, R.raw.bach_variation_21),
    BACH_CLOSING_ARIA("🌙", R.string.music_bach_closing_aria, SoundGroup.PIANO, R.raw.bach_closing_aria),
    CHOPIN_NOCTURNE_2("🌃", R.string.music_chopin_nocturne_2, SoundGroup.PIANO, R.raw.chopin_nocturne_2),
    CHOPIN_NOCTURNE_8("✨", R.string.music_chopin_nocturne_8, SoundGroup.PIANO, R.raw.chopin_nocturne_8),
    CHOPIN_NOCTURNE_15("🌠", R.string.music_chopin_nocturne_15, SoundGroup.PIANO, R.raw.chopin_nocturne_15),
    CHOPIN_PRELUDE_6("🍃", R.string.music_chopin_prelude_6, SoundGroup.PIANO, R.raw.chopin_prelude_6),
    CHOPIN_PRELUDE_13("🌷", R.string.music_chopin_prelude_13, SoundGroup.PIANO, R.raw.chopin_prelude_13),
    UKULELE_FLOATING_TEMPLE("🏯", R.string.music_ukulele_floating_temple, SoundGroup.UKULELE, R.raw.ukulele_floating_temple),
    UKULELE_TIME_GAP("⏳", R.string.music_ukulele_time_gap, SoundGroup.UKULELE, R.raw.ukulele_time_gap),
    UKULELE_ON_THE_ROAD("👣", R.string.music_ukulele_on_the_road, SoundGroup.UKULELE, R.raw.ukulele_on_the_road),
    UKULELE_HOP("🐇", R.string.music_ukulele_hop, SoundGroup.UKULELE, R.raw.ukulele_hop),
    AMBIENT_HOPE("🌈", R.string.music_ambient_hope, SoundGroup.AMBIENT, R.raw.ambient_hope),
    AMBIENT_CHILL_OUT("🛋️", R.string.music_ambient_chill_out, SoundGroup.AMBIENT, R.raw.ambient_chill_out),
    AMBIENT_DESERT("🏜️", R.string.music_ambient_desert, SoundGroup.AMBIENT, R.raw.ambient_desert),
    RAIN("🌧️", R.string.sound_rain),
    OCEAN("🌊", R.string.sound_ocean),
    WHOOSH("🌬️", R.string.sound_whoosh),
    CHIMES("🎐", R.string.sound_chimes),
    ;

    val isMusic: Boolean get() = group != SoundGroup.NATURE
}

/** Three gentle loudness steps. Even "Louder" stays below full volume, and the phone's own volume still applies. */
enum class SoundLevel(val gain: Float, @StringRes val labelRes: Int) {
    SOFT(0.35f, R.string.sound_level_soft),
    MEDIUM(0.6f, R.string.sound_level_medium),
    LOUDER(0.85f, R.string.sound_level_louder),
}

/**
 * Plays one calming sound at a time: generated on the device with [AudioTrack], or a bundled
 * recording with [MediaPlayer].
 *
 * - Always fades in over a few seconds and fades out when stopped, so nothing is sudden.
 * - One instance for the whole app (in AppContainer), so two sounds never overlap.
 * - Optional sleep timer: the sound fades out by itself after the chosen minutes.
 * - Asks for audio focus and stops if a call or another app takes the speaker.
 *
 * State is Compose state, so screens update when the sound changes or the timer ends.
 */
class CalmSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var timerJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    /** The sound playing now, or null. */
    var current: CalmSound? by mutableStateOf(null)
        private set

    var level: SoundLevel by mutableStateOf(SoundLevel.SOFT)
        private set

    /** Wall-clock time (ms) when the sleep timer stops the sound, or null when no timer is set. */
    var timerEndsAt: Long? by mutableStateOf(null)
        private set

    /** Minutes chosen for the sleep timer (0 = off). Kept so a new sound reuses the choice. */
    var timerMinutes: Int by mutableStateOf(0)
        private set

    /** True while "Play all music" moves through the calm tunes one after another. */
    var playlistOn: Boolean by mutableStateOf(false)
        private set
    private var playlistJob: Job? = null

    /** Bumped for every new sound, so a replaced sound's clean-up never touches the new one. */
    @Volatile private var generation = 0
    @Volatile private var targetGain = 0f
    @Volatile private var fadingOut = false

    /** Plays one sound or tune (and ends "Play all music" if it was on). */
    fun play(sound: CalmSound) {
        endPlaylist()
        playOne(sound, keepTimer = false)
    }

    /**
     * Plays all the music in turn, fading between tunes, and starts again from the top. Recordings
     * play to their end; the phone's own tunes never end, so they get [PLAYLIST_TRACK_MS] each.
     * The sleep timer, if set, still ends it.
     */
    fun playAllMusic() {
        endPlaylist()
        val tunes = CalmSound.entries.filter { it.isMusic }
        playlistOn = true
        playlistJob = scope.launch {
            var i = 0
            var started = false
            while (isActive) {
                val startedAt = SystemClock.elapsedRealtime()
                playOne(tunes[i], keepTimer = started, loop = false)
                started = true
                if (tunes[i].recording == null) {
                    delay(PLAYLIST_TRACK_MS)
                    fadingOut = true
                }
                playJob?.join()
                // If a tune could not start, wait a little instead of racing through the list.
                if (SystemClock.elapsedRealtime() - startedAt < 1_000) delay(1_000)
                i = (i + 1) % tunes.size
            }
        }
    }

    private fun endPlaylist() {
        playlistOn = false
        playlistJob?.cancel()
        playlistJob = null
    }

    private fun playOne(sound: CalmSound, keepTimer: Boolean, loop: Boolean = true) {
        if (current == sound && playJob?.isActive == true && !fadingOut) return
        stopNow(keepTimer)
        if (!requestFocus()) return
        val started = if (sound.recording != null) playRecording(sound, sound.recording, loop) else playGenerated(sound)
        if (!started) {
            onEnded()
            return
        }
        if (timerMinutes > 0 && !(keepTimer && timerEndsAt != null)) startTimer(timerMinutes)
    }

    /** Plays a bundled recording with the same fades as [playGenerated]. Repeats if [loop]. */
    private fun playRecording(sound: CalmSound, @RawRes res: Int, loop: Boolean): Boolean {
        val player = try {
            MediaPlayer.create(appContext, res, ATTRIBUTES, audioManager.generateAudioSessionId())
        } catch (e: Exception) {
            android.util.Log.w("Turtlenook", "Recording unavailable", e)
            null
        } ?: return false
        current = sound
        targetGain = level.gain
        fadingOut = false
        val gen = ++generation
        playJob = scope.launch {
            val finished = AtomicBoolean(false)
            var gain = 0f
            try {
                player.isLooping = loop
                player.setOnCompletionListener { finished.set(true) }
                player.setOnErrorListener { _, _, _ -> finished.set(true); true }
                player.setVolume(0f, 0f)
                player.start()
                while (isActive && !finished.get()) {
                    val target = if (fadingOut) 0f else targetGain
                    gain = when {
                        gain < target -> minOf(target, gain + FADE_STEP_MS / 4_000f)
                        gain > target -> maxOf(target, gain - FADE_STEP_MS / 2_500f)
                        else -> gain
                    }
                    player.setVolume(gain, gain)
                    if (fadingOut && gain <= 0f) break
                    delay(FADE_STEP_MS)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("Turtlenook", "Recording stopped", e)
            } finally {
                runCatching { player.release() }
            }
            if (gen == generation) onEnded()
        }
        return true
    }

    private fun playGenerated(sound: CalmSound): Boolean {
        val track = buildTrack() ?: return false
        current = sound
        targetGain = level.gain
        fadingOut = false
        val generator = generatorFor(sound)
        val gen = ++generation
        playJob = scope.launch {
            var gain = 0f
            val buffer = ShortArray(1024)
            // ~4 s fade in, ~2.5 s fade out, and gentle glides when the loudness changes.
            val fadeIn = 1f / (SAMPLE_RATE * 4f)
            val fadeOut = 1f / (SAMPLE_RATE * 2.5f)
            try {
                track.play()
                while (isActive) {
                    val target = if (fadingOut) 0f else targetGain
                    for (i in buffer.indices) {
                        gain = when {
                            gain < target -> minOf(target, gain + fadeIn)
                            gain > target -> maxOf(target, gain - fadeOut)
                            else -> gain
                        }
                        val s = generator.next() * gain
                        buffer[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
                    }
                    if (track.write(buffer, 0, buffer.size) < 0) break
                    if (fadingOut && gain <= 0f) break
                }
            } catch (e: Exception) {
                android.util.Log.w("Turtlenook", "Calm sound stopped", e)
            } finally {
                runCatching { track.pause(); track.flush(); track.release() }
            }
            if (gen == generation) onEnded()
        }
        return true
    }

    fun changeLevel(newLevel: SoundLevel) {
        level = newLevel
        if (!fadingOut) targetGain = newLevel.gain
    }

    /** 0 turns the sleep timer off. */
    fun setSleepTimer(minutes: Int) {
        timerMinutes = minutes
        timerJob?.cancel()
        timerEndsAt = null
        if (minutes > 0 && current != null) startTimer(minutes)
    }

    /** Fades the sound out gently. */
    fun stop() {
        endPlaylist()
        timerJob?.cancel()
        timerEndsAt = null
        if (playJob?.isActive == true) fadingOut = true else onEnded()
    }

    private fun stopNow(keepTimer: Boolean = false) {
        generation++
        if (!keepTimer) {
            timerJob?.cancel()
            timerEndsAt = null
        }
        playJob?.cancel()
        playJob = null
        current = null
        fadingOut = false
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun onEnded() {
        current = null
        fadingOut = false
        // Between playlist tunes the sleep timer keeps running.
        if (!playlistOn) timerEndsAt = null
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun startTimer(minutes: Int) {
        timerJob?.cancel()
        val ms = minutes * 60_000L
        timerEndsAt = System.currentTimeMillis() + ms
        timerJob = scope.launch {
            delay(ms)
            endPlaylist()
            timerEndsAt = null
            fadingOut = true
        }
    }

    private fun requestFocus(): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(ATTRIBUTES)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stop()
            }
            .build()
        val granted = audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (granted) focusRequest = req
        return granted
    }

    private fun buildTrack(): AudioTrack? = try {
        val minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        AudioTrack.Builder()
            .setAudioAttributes(ATTRIBUTES)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    } catch (e: Exception) {
        android.util.Log.w("Turtlenook", "Audio unavailable", e)
        null
    }

    companion object {
        const val SAMPLE_RATE = 22_050
        val TIMER_CHOICES = listOf(0, 10, 20, 30)
        /** How long each of the phone's own tunes plays in "Play all music" before the next one. */
        const val PLAYLIST_TRACK_MS = 150_000L
        /** How often a recording's volume moves while it fades. */
        private const val FADE_STEP_MS = 40L
        // Lazy, so unit tests on the JVM can use generatorFor without Android's audio classes.
        private val ATTRIBUTES: AudioAttributes by lazy {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        }

        fun generatorFor(sound: CalmSound, seed: Long = System.nanoTime()): SoundGenerator = when (sound) {
            CalmSound.RAIN -> RainGenerator(seed)
            CalmSound.OCEAN -> OceanGenerator(seed)
            CalmSound.WHOOSH -> WhooshGenerator(seed)
            CalmSound.CHIMES -> ChimesGenerator(seed)
            CalmSound.LULLABY -> LullabyGenerator(seed)
            CalmSound.SOFT_PIANO -> SoftPianoGenerator(seed)
            CalmSound.DREAMY -> DreamyGenerator(seed)
            CalmSound.BRAHMS_LULLABY -> BrahmsLullabyGenerator(seed)
            CalmSound.TWINKLE -> TwinkleGenerator(seed)
            CalmSound.GYMNOPEDIE -> GymnopedieGenerator(seed)
            CalmSound.CANON -> CanonGenerator(seed)
            CalmSound.GREENSLEEVES -> GreensleevesGenerator(seed)
            CalmSound.FRERE_JACQUES -> FrereJacquesGenerator(seed)
            CalmSound.ODE_TO_JOY -> OdeToJoyGenerator(seed)
            else -> error("${sound.name} is a recording, not a generated sound")
        }
    }
}

/** Produces one sample at a time, roughly in -1..1, at [CalmSoundPlayer.SAMPLE_RATE]. */
interface SoundGenerator {
    fun next(): Float
}

/** Soft, steady brown noise: a low "whoosh" like a fan or distant air. */
internal class WhooshGenerator(seed: Long) : SoundGenerator {
    private val rnd = Random(seed)
    private var last = 0.0
    override fun next(): Float {
        last = (last + (rnd.nextDouble() * 2 - 1) * 0.02) * 0.998
        return (last * 1.2).toFloat()
    }
}

/** Steady rain: filtered noise that drifts a little, with a few soft drops on top. */
internal class RainGenerator(seed: Long) : SoundGenerator {
    private val rnd = Random(seed)
    private var low = 0.0
    private var lower = 0.0
    private var drift = 0.8
    private var dropAmp = 0.0
    private var dropPhase = 0.0
    private var dropStep = 0.0
    override fun next(): Float {
        val white = rnd.nextDouble() * 2 - 1
        low += 0.35 * (white - low)          // take the hiss off
        lower += 0.02 * (low - lower)        // remove rumble: keep the middle "shhh"
        val band = low - lower
        drift += (rnd.nextDouble() - 0.5) * 0.0004
        drift = drift.coerceIn(0.65, 1.0)
        if (dropAmp < 0.001 && rnd.nextDouble() < 4.0 / CalmSoundPlayer.SAMPLE_RATE) {
            dropAmp = 0.08 + rnd.nextDouble() * 0.08
            dropStep = 2 * PI * (1200 + rnd.nextDouble() * 1800) / CalmSoundPlayer.SAMPLE_RATE
            dropPhase = 0.0
        }
        var drop = 0.0
        if (dropAmp >= 0.001) {
            drop = sin(dropPhase) * dropAmp
            dropPhase += dropStep
            dropAmp *= 0.9985
        }
        return (band * 1.1 * drift + drop).toFloat()
    }
}

/** Slow ocean waves: low noise that swells and settles every 7 to 11 seconds. */
internal class OceanGenerator(seed: Long) : SoundGenerator {
    private val rnd = Random(seed)
    private var low = 0.0
    private var t = 0.0
    private var period = nextPeriod()
    private fun nextPeriod() = (7 + rnd.nextDouble() * 4) * CalmSoundPlayer.SAMPLE_RATE
    override fun next(): Float {
        val phase = t / period
        val swell = (0.5 - 0.5 * kotlin.math.cos(2 * PI * phase)).pow(1.6)
        t += 1.0
        if (t >= period) { t = 0.0; period = nextPeriod() }
        // Brighter at the top of the wave, darker as it pulls back.
        val k = 0.03 + 0.12 * swell
        low += k * ((rnd.nextDouble() * 2 - 1) - low)
        return (low * (0.2 + 0.8 * swell) * 1.6).toFloat()
    }
}

/** Gentle wind chimes: soft notes from a five-note scale, a few seconds apart, ringing out slowly. */
internal class ChimesGenerator(seed: Long) : SoundGenerator {
    private val rnd = Random(seed)
    private val notes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5) // C pentatonic
    private val voices = Array(6) { Voice() }
    private var untilNext = 0
    private val decay = exp(-1.0 / (CalmSoundPlayer.SAMPLE_RATE * 1.6)) // ~1.6 s ring

    private class Voice {
        var amp = 0.0
        var phase = 0.0
        var step = 0.0
        var phase2 = 0.0
        var step2 = 0.0
    }

    override fun next(): Float {
        if (untilNext <= 0) {
            val v = voices.minBy { it.amp }
            val f = notes[rnd.nextInt(notes.size)]
            v.amp = 0.18 + rnd.nextDouble() * 0.1
            v.phase = 0.0; v.phase2 = 0.0
            v.step = 2 * PI * f / CalmSoundPlayer.SAMPLE_RATE
            v.step2 = 2 * PI * f * 2.76 / CalmSoundPlayer.SAMPLE_RATE // the bell-like overtone
            untilNext = ((1.5 + rnd.nextDouble() * 2.5) * CalmSoundPlayer.SAMPLE_RATE).toInt()
        }
        untilNext--
        var out = 0.0
        for (v in voices) {
            if (v.amp < 1e-4) continue
            out += v.amp * (sin(v.phase) + 0.15 * sin(v.phase2) * v.amp * 4)
            v.phase += v.step; v.phase2 += v.step2
            if (v.phase > 2 * PI) v.phase -= 2 * PI
            if (v.phase2 > 2 * PI) v.phase2 -= 2 * PI
            v.amp *= decay
        }
        return (out * 1.8).toFloat()
    }
}
