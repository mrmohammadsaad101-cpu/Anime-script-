package com.example.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class AnimeTtsController(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isUnavailable = MutableStateFlow(false)
    val isUnavailable: StateFlow<Boolean> = _isUnavailable.asStateFlow()

    @Volatile
    private var isMuted: Boolean = false

    @Volatile
    private var isShutdown: Boolean = false

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }.onFailure {
            _isUnavailable.value = true
        }
    }

    override fun onInit(status: Int) {
        if (isShutdown) {
            runCatching { tts?.shutdown() }
            return
        }
        val engine = tts
        if (status == TextToSpeech.SUCCESS && engine != null) {
            val res = runCatching { engine.setLanguage(Locale.US) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                runCatching { engine.setLanguage(Locale.getDefault()) }
            }
            _isReady.value = true
        } else {
            _isUnavailable.value = true
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) stop()
    }

    fun speak(text: String, pitch: Float = 1.0f, rate: Float = 1.0f) {
        if (isMuted || isShutdown || !_isReady.value) return
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val engine = tts ?: return
        runCatching {
            engine.setPitch(pitch.coerceIn(0.6f, 1.6f))
            engine.setSpeechRate(rate.coerceIn(0.6f, 1.5f))
            engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "line_${System.currentTimeMillis()}")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        isShutdown = true
        _isReady.value = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
