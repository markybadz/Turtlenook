package com.turtlenook.app.ui.components

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Speaks short phrases with the phone's own text-to-speech engine. Works offline when the
 * device's voice data is installed; nothing is sent anywhere by the app. If no engine is
 * available, [speak] quietly does nothing, and screens still show the words.
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    @Volatile private var ready = false
    private var pending: String? = null

    /**
     * "Make it quieter": while true the app's own voice stays silent everywhere. Reversible, and
     * Compose state so every screen sees the change at once. Lasts until the app is closed.
     */
    private var quietState: Boolean by mutableStateOf(false)
    val quiet: Boolean get() = quietState

    fun setQuiet(on: Boolean) {
        quietState = on
        if (on) stop()
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val lang = tts.setLanguage(Locale.getDefault())
        if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.ENGLISH)
        tts.setSpeechRate(0.85f) // a little slower and calmer than default
        ready = true
        pending?.let { speak(it) }
        pending = null
    }

    fun speak(text: String) {
        if (text.isBlank() || quiet) return
        if (!ready) {
            pending = text
            return
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "turtlenook")
    }

    fun stop() {
        pending = null
        if (ready) tts.stop()
    }
}
