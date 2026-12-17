package com.turtlenook.app.ui.calm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Generates a soft, steady "brown noise" whoosh on the device, so no audio files or internet
 * are needed. Starts silent and fades in over ~3 seconds to avoid any sudden sound.
 *
 * The AudioTrack is only ever released by the coroutine that writes to it, after its last
 * write, so stopping can never release the track in the middle of a write.
 */
class SoftSoundPlayer(context: Context) {
    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    // Ask other apps (music, videos) to pause while the calm sound plays; stop if another app takes over.
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            if (change == AudioManager.AUDIOFOCUS_LOSS) stop()
        }
        .build()
    @Volatile private var track: AudioTrack? = null
    private var job: Job? = null

    val isPlaying: Boolean get() = job?.isActive == true

    fun start(scope: CoroutineScope, maxVolume: Float = 0.35f) {
        if (isPlaying) return
        if (audioManager?.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return
        val sampleRate = 22_050
        val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = try {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            android.util.Log.w("Turtlenook", "Audio unavailable", e)
            audioManager?.abandonAudioFocusRequest(focusRequest)
            return
        }
        track = t
        t.play()
        job = scope.launch(Dispatchers.Default) {
            try {
                val buffer = ShortArray(1024)
                var last = 0.0
                var gain = 0f
                val fadeStep = maxVolume / (sampleRate * 3f)
                val rnd = Random(System.nanoTime())
                while (isActive) {
                    for (i in buffer.indices) {
                        // Integrate white noise -> brown noise, with a leak to keep it centred.
                        last = (last + (rnd.nextDouble() * 2 - 1) * 0.02) * 0.998
                        if (gain < maxVolume) gain += fadeStep
                        buffer[i] = (last * 3.5 * gain * Short.MAX_VALUE).coerceIn(-32767.0, 32767.0).toInt().toShort()
                    }
                    if (t.write(buffer, 0, buffer.size) < 0) break
                }
            } finally {
                // Runs after the last write, on cancel or on error.
                try {
                    t.pause(); t.flush(); t.release()
                } catch (_: Exception) {
                }
                if (track === t) track = null
            }
        }
    }

    fun stop() {
        // pause() makes any blocking write return at once; the writer then releases the track.
        try {
            track?.pause()
        } catch (_: Exception) {
        }
        job?.cancel()
        job = null
        audioManager?.abandonAudioFocusRequest(focusRequest)
    }
}
