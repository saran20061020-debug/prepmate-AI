package com.example.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.VoiceLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceTeacherEngine"

class VoiceTeacherEngine(context: Context) {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _speechRate = MutableStateFlow(1.0f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _voicePitch = MutableStateFlow(1.0f)
    val voicePitch: StateFlow<Float> = _voicePitch.asStateFlow()

    private val _languageCode = MutableStateFlow("en-US")
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var tts: TextToSpeech? = null
    private var pendingSpeech: String? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    applyLanguageInternal(engine, _languageCode.value)
                    engine.setSpeechRate(_speechRate.value)
                    engine.setPitch(_voicePitch.value)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            _error.value = null
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _error.value = "Voice playback stopped unexpectedly."
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _error.value = "Voice playback error (code $errorCode)."
                        }
                    })
                    _isReady.value = true
                    val queued = pendingSpeech
                    pendingSpeech = null
                    if (!queued.isNullOrBlank() && !_isMuted.value) {
                        speak(queued)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech initialization returned status $status")
                    _error.value = "Device voice engine is unavailable."
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech engine", e)
            _error.value = "Could not start voice playback on this device."
        }
    }

    private fun applyLanguageInternal(engine: TextToSpeech, languageTag: String) {
        val locale = Locale.forLanguageTag(languageTag)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TTS locale $languageTag not installed (code=$result); falling back to default")
            _error.value = "Voice pack for $languageTag is not installed on this device. Text will still respond in your chosen language."
            engine.setLanguage(Locale.US)
        } else {
            _error.value = null
        }
    }

    fun setLanguage(languageTag: String) {
        _languageCode.value = languageTag
        val engine = tts
        if (engine != null && _isReady.value) {
            applyLanguageInternal(engine, languageTag)
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.7f, 1.4f)
        _speechRate.value = clamped
        tts?.setSpeechRate(clamped)
    }

    fun setPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.75f, 1.3f)
        _voicePitch.value = clamped
        tts?.setPitch(clamped)
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        if (muted) {
            stop()
        }
    }

    fun speak(rawText: String) {
        if (_isMuted.value) return
        val cleanText = cleanForSpeech(rawText)
        if (cleanText.isBlank()) return
        val engine = tts
        if (engine == null || !_isReady.value) {
            pendingSpeech = cleanText
            return
        }
        try {
            engine.stop()
            val chunks = chunkText(cleanText, maxLen = 3600)
            chunks.forEachIndexed { idx, chunk ->
                val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                engine.speak(chunk, mode, null, "${UUID.randomUUID()}_$idx")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Speak failed", e)
            _isSpeaking.value = false
            _error.value = "Could not play audio."
        }
    }

    fun stop() {
        pendingSpeech = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Stop failed: ${e.message}")
        } finally {
            _isSpeaking.value = false
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        _isReady.value = false
    }

    private fun cleanForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " Check the code example on screen. ")
            .replace("`", "")
            .replace(Regex("[*_#>]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun chunkText(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val result = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxLen) {
            val splitAt = remaining.lastIndexOf('.', maxLen).takeIf { it > maxLen / 2 }
                ?: remaining.lastIndexOf(' ', maxLen).takeIf { it > 0 }
                ?: maxLen
            result.add(remaining.substring(0, splitAt + 1).trim())
            remaining = remaining.substring(splitAt + 1).trim()
        }
        if (remaining.isNotEmpty()) result.add(remaining)
        return result
    }
}

fun buildWelcomeMessage(language: VoiceLanguage): String = when (language) {
    VoiceLanguage.TANGLISH ->
        "Vanakkam! PrepMate AI-ku welcome. Interviews, aptitude tests, matrum mock rounds-ku naan unga personal AI coach. Continue with Google tap panni start pannunga!"
    VoiceLanguage.TA_IN ->
        "வணக்கம்! பிரெப்மேட் ஏஐ-க்கு வரவேற்கிறோம். நேர்காணல்கள் மற்றும் திறனறிவு பயிற்சிக்கான உங்கள் தனிப்பட்ட AI வழிகாட்டி நான். தொடங்க Google மூலம் உள்நுழையுங்கள்."
    VoiceLanguage.HI_IN ->
        "नमस्ते! PrepMate AI में आपका स्वागत है। मैं इंटरव्यू, एप्टीट्यूड और मॉक राउंड्स के लिए आपका पर्सनल AI कोच हूँ। शुरू करने के लिए Google से साइन इन करें।"
    VoiceLanguage.TE_IN ->
        "నమస్కారం! PrepMate AI కి స్వాగతం. ఇంటర్వ్యూలు మరియు ఆప్టిట్యూడ్ ప్రాక్టీస్ కోసం నేను మీ వ్యక్తిగత AI కోచ్‌ని. ప్రారంభించడానికి Google తో సైన్ ఇన్ చేయండి."
    VoiceLanguage.ML_IN ->
        "നമസ്കാരം! PrepMate AI-ലേക്ക് സ്വാഗതം. ഇന്റർവ്യൂകൾക്കും ആപ്റ്റിറ്റ്യൂഡ് പരിശീലനത്തിനും ഞാൻ നിങ്ങളുടെ AI കോച്ചാണ്. ആരംഭിക്കാൻ Google ഉപയോഗിച്ച് സൈൻ ഇൻ ചെയ്യുക."
    VoiceLanguage.KN_IN ->
        "ನಮಸ್ಕಾರ! PrepMate AI ಗೆ ಸ್ವಾಗತ. ಸಂದರ್ಶನಗಳು ಮತ್ತು ಆಪ್ಟಿಟ್ಯೂಡ್ ಅಭ್ಯಾಸಕ್ಕಾಗಿ ನಾನು ನಿಮ್ಮ ವೈಯಕ್ತಿಕ AI ಕೋಚ್. ಪ್ರಾರಂಭಿಸಲು Google ಮೂಲಕ ಸೈನ್ ಇನ್ ಮಾಡಿ."
    VoiceLanguage.ES_ES ->
        "¡Bienvenido a PrepMate AI! Soy tu coach personal para entrevistas, pruebas de aptitud y simulacros. Inicia sesión con Google para comenzar."
    VoiceLanguage.FR_FR ->
        "Bienvenue sur PrepMate AI ! Je suis votre coach personnel pour vos entretiens, tests d'aptitude et simulations. Connectez-vous avec Google pour commencer."
    VoiceLanguage.EN_US, VoiceLanguage.EN_IN, VoiceLanguage.EN_GB ->
        "Welcome to PrepMate AI! Your personal coach for technical interviews, timed aptitude drills, and voice-driven mock rounds. Sign in with Google to get started."
}

fun buildWelcomeBackMessage(displayName: String, language: VoiceLanguage): String {
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "there" }
    return when (language) {
        VoiceLanguage.TANGLISH ->
            "Welcome back, $firstName! Innaiku placement prep-ah kalakalam. Ready-a?"
        VoiceLanguage.TA_IN ->
            "மீண்டும் வருக, $firstName! இன்றைய பயிற்சியை தொடங்கலாம்."
        VoiceLanguage.HI_IN ->
            "वापस स्वागत है, $firstName! चलिए आज की तैयारी शुरू करते हैं।"
        VoiceLanguage.TE_IN ->
            "మళ్లీ స్వాగతం, $firstName! ఈరోజు ప్రాక్టీస్ ప్రారంభిద్దాం."
        VoiceLanguage.ML_IN ->
            "വീണ്ടും സ്വാഗതം, $firstName! ഇന്നത്തെ പരിശീലനം ആരംഭിക്കാം."
        VoiceLanguage.KN_IN ->
            "ಮತ್ತೆ ಸ್ವಾಗತ, $firstName! ಇಂದಿನ ಅಭ್ಯಾಸ ಪ್ರಾರಂಭಿಸೋಣ."
        VoiceLanguage.ES_ES ->
            "¡Bienvenido de nuevo, $firstName! Vamos a prepararnos hoy."
        VoiceLanguage.FR_FR ->
            "Bon retour, $firstName ! Commençons votre préparation aujourd'hui."
        VoiceLanguage.EN_US, VoiceLanguage.EN_IN, VoiceLanguage.EN_GB ->
            "Welcome back, $firstName! Let's ace your placement prep today."
    }
}
