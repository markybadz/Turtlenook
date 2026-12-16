package com.turtlenook.app.ui.calm

import android.media.AudioAttributes
import android.media.AudioFormat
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
 */
class SoftSoundPlayer {
    private var track: AudioTrack? = null
    private var job: Job? = null

    val isPlaying: Boolean get() = job?.isActive == true

    fun start(scope: CoroutineScope, maxVolume: Float = 0.35f) {
        if (isPlaying) return
        val sampleRate = 22_050
        val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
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
            return
        }
        track = t
        t.play()
        job = scope.launch(Dispatchers.Default) {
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
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        track?.let {
            try {
                it.pause(); it.flush(); it.release()
            } catch (_: Exception) {
            }
        }
        track = null
    }
}
