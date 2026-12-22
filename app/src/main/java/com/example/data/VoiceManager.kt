package com.example.data

import android.content.Context
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class EnglishVoiceOption(
    val id: String,
    val labelAr: String,
    val localeTag: String
)

class VoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false

    private val _availableVoices = MutableStateFlow<List<EnglishVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<EnglishVoiceOption>> = _availableVoices.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var currentAccent: String = "en-US"
    private var currentSpeed: Float = 0.95f
    private var preferredVoiceName: String = ""

    init {
        tts = TextToSpeech(appContext) { status ->
            ready = (status == TextToSpeech.SUCCESS)
            if (ready) {
                loadVoices()
                applyPreferences(currentAccent, currentSpeed, preferredVoiceName)
            }
        }
    }

    private fun loadVoices() {
        val engine = tts ?: return
        val voices = try {
            engine.voices.orEmpty()
                .filter { v ->
                    (v.locale.language == "en" && (v.locale.country == "US" || v.locale.country == "GB")) &&
                        !v.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                }
                .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.locale.country })
                .take(8)
        } catch (_: Exception) {
            emptyList()
        }

        val mapped = voices.mapIndexed { idx, v ->
            val countryAr = if (v.locale.country == "GB") "بريطاني" else "أمريكي"
            val qualityAr = if (v.quality >= Voice.QUALITY_HIGH) "عالي الوضوح" else "قياسي"
            EnglishVoiceOption(
                id = v.name,
                labelAr = "صوت $countryAr #${idx + 1} ($qualityAr)",
                localeTag = if (v.locale.country == "GB") "en-GB" else "en-US"
            )
        }
        _availableVoices.value = mapped
    }

    fun applyPreferences(accentTag: String, speed: Float, voiceName: String) {
        currentAccent = if (accentTag == "en-GB") "en-GB" else "en-US"
        currentSpeed = speed.coerceIn(0.6f, 1.4f)
        preferredVoiceName = voiceName

        val engine = tts ?: return
        if (!ready) return
        val targetLocale = if (currentAccent == "en-GB") Locale.UK else Locale.US
        engine.language = targetLocale
        engine.setSpeechRate(currentSpeed)
        engine.setPitch(1.0f)

        if (voiceName.isNotBlank()) {
            try {
                engine.voices?.firstOrNull { it.name == voiceName }?.let { engine.voice = it }
            } catch (_: Exception) {
            }
        } else {
            // Prefer highest-quality installed voice for selected accent
            try {
                val best = engine.voices
                    ?.filter { it.locale.language == "en" && it.locale.country == targetLocale.country }
                    ?.maxByOrNull { it.quality }
                if (best != null) engine.voice = best
            } catch (_: Exception) {
            }
        }
    }

    fun speak(text: String, flush: Boolean = true) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts ?: return
        if (!ready) return
        applyPreferences(currentAccent, currentSpeed, preferredVoiceName)
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        _isSpeaking.value = true
        engine.speak(clean, queueMode, null, "wj_${System.currentTimeMillis()}")
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
    }
}
