package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "prepmate_settings")

enum class VoiceLanguage(
    val key: String,
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val promptInstruction: String
) {
    EN_US(
        key = "en-US",
        code = "en-US",
        displayName = "English (US)",
        nativeLabel = "English (US)",
        promptInstruction = "English (US)"
    ),
    EN_IN(
        key = "en-IN",
        code = "en-IN",
        displayName = "English (India)",
        nativeLabel = "English (IN)",
        promptInstruction = "English (India)"
    ),
    EN_GB(
        key = "en-GB",
        code = "en-GB",
        displayName = "English (UK)",
        nativeLabel = "English (UK)",
        promptInstruction = "English (UK)"
    ),
    TANGLISH(
        key = "tanglish",
        code = "en-IN",
        displayName = "Tanglish",
        nativeLabel = "Tanglish",
        promptInstruction = "Tanglish (conversational Tamil written ONLY in English/Latin letters mixed naturally with English technical terms, like 'Oru simple example sollaren'. Never use Tamil Unicode script.)"
    ),
    TA_IN(
        key = "ta-IN",
        code = "ta-IN",
        displayName = "Tamil",
        nativeLabel = "தமிழ்",
        promptInstruction = "Tamil (using natural Tamil script)"
    ),
    HI_IN(
        key = "hi-IN",
        code = "hi-IN",
        displayName = "Hindi",
        nativeLabel = "हिन्दी",
        promptInstruction = "Hindi"
    ),
    TE_IN(
        key = "te-IN",
        code = "te-IN",
        displayName = "Telugu",
        nativeLabel = "తెలుగు",
        promptInstruction = "Telugu"
    ),
    ML_IN(
        key = "ml-IN",
        code = "ml-IN",
        displayName = "Malayalam",
        nativeLabel = "മലയാളം",
        promptInstruction = "Malayalam"
    ),
    KN_IN(
        key = "kn-IN",
        code = "kn-IN",
        displayName = "Kannada",
        nativeLabel = "ಕನ್ನಡ",
        promptInstruction = "Kannada"
    ),
    ES_ES(
        key = "es-ES",
        code = "es-ES",
        displayName = "Spanish",
        nativeLabel = "Español",
        promptInstruction = "Spanish"
    ),
    FR_FR(
        key = "fr-FR",
        code = "fr-FR",
        displayName = "French",
        nativeLabel = "Français",
        promptInstruction = "French"
    );

    companion object {
        fun fromKey(value: String?): VoiceLanguage =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) }
                ?: entries.firstOrNull { it.code.equals(value, ignoreCase = true) }
                ?: EN_US
    }
}

enum class TeachingStyle(val key: String, val label: String, val promptHint: String) {
    SIMPLE(
        "SIMPLE",
        "Simple & Analogy",
        "Use everyday analogies, beginner-friendly language, and crystal-clear step-by-step explanations."
    ),
    EXAM_FAST(
        "EXAM_FAST",
        "Exam Fast-Track",
        "Focus on key definitions, quick recall cues, shortcuts, and high-yield exam takeaways."
    ),
    DEEP_TECH(
        "DEEP_TECH",
        "Deep Technical",
        "Explain underlying mechanics, trade-offs, complexity, and real production behavior."
    ),
    INTERVIEW(
        "INTERVIEW",
        "Interview Coach",
        "Coach the student on how to phrase a concise, high-impact answer out loud to an interviewer."
    );

    companion object {
        fun fromKey(key: String?): TeachingStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SIMPLE
    }
}

enum class ResponseLength(
    val key: String,
    val label: String,
    val voiceWordHint: String,
    val coachHint: String
) {
    SHORT(
        key = "SHORT",
        label = "Short",
        voiceWordHint = "Keep the explanation brief (around 60 to 90 words).",
        coachHint = "Keep your answer concise and scannable in 3 to 5 short lines."
    ),
    BALANCED(
        key = "BALANCED",
        label = "Balanced",
        voiceWordHint = "Keep the lesson well-paced (around 100 to 160 words).",
        coachHint = "Give a clear, balanced explanation with one practical example."
    ),
    DETAILED(
        key = "DETAILED",
        label = "Detailed",
        voiceWordHint = "Provide a fuller spoken explanation (around 180 to 250 words) with an extra example.",
        coachHint = "Provide a thorough explanation with steps, examples, and common pitfalls."
    );

    companion object {
        fun fromKey(key: String?): ResponseLength =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BALANCED
    }
}

enum class LearningLevel(
    val key: String,
    val stepNumber: Int,
    val shortLabel: String,
    val label: String,
    val summary: String,
    val mappedDifficulty: DifficultyFilter,
    val promptDirective: String,
    val quickTopics: List<String>
) {
    FIRST(
        key = "FIRST",
        stepNumber = 1,
        shortLabel = "First",
        label = "Step 1 · First (Beginner)",
        summary = "Start from zero: core basics, simple analogies & starter HR questions.",
        mappedDifficulty = DifficultyFilter.EASY,
        promptDirective = "Student is at Step 1 (First / Beginner level): start from the very basics with everyday analogies, explain each term clearly before using it, avoid heavy jargon, and guide them one tiny step at a time.",
        quickTopics = listOf(
            "What is a variable & loop simply",
            "Explain OOP pillars with a story",
            "What is SQL and a table",
            "How to answer Tell Me About Yourself",
            "Basic percentage & ratio shortcut",
            "HTML vs CSS vs JavaScript basics"
        )
    ),
    INTERMEDIATE(
        key = "INTERMEDIATE",
        stepNumber = 2,
        shortLabel = "Intermediate",
        label = "Step 2 · Intermediate",
        summary = "Applied coding, real project scenarios, SQL joins & aptitude speed tricks.",
        mappedDifficulty = DifficultyFilter.MEDIUM,
        promptDirective = "Student is at Step 2 (Intermediate level): assume foundational syntax is understood, focus on practical implementation, real project scenarios, common interview mistakes, and step-by-step problem solving.",
        quickTopics = listOf(
            "Explain SQL Joins & Indexing",
            "Java HashMap internal working",
            "React useEffect & state pitfalls",
            "Train speed & work-time shortcut",
            "How to explain your final-year project",
            "Stack vs Heap & memory leaks"
        )
    ),
    ADVANCED(
        key = "ADVANCED",
        stepNumber = 3,
        shortLabel = "Advanced",
        label = "Step 3 · Advanced",
        summary = "Deep internals, system design trade-offs, scaling & tough follow-ups.",
        mappedDifficulty = DifficultyFilter.HARD,
        promptDirective = "Student is at Step 3 (Advanced level): cover under-the-hood internals, time/space complexity, architectural trade-offs, edge cases, scaling bottlenecks, and crisp responses to tough interviewer follow-ups.",
        quickTopics = listOf(
            "Design a scalable URL shortener",
            "ACID, isolation levels & deadlocks",
            "JVM Garbage Collection & tuning",
            "React reconciliation & performance",
            "Caching, Redis & rate limiting",
            "Handling tough behavioral conflict Qs"
        )
    );

    companion object {
        fun fromKey(key: String?): LearningLevel =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FIRST
    }
}

enum class DifficultyFilter(val key: String, val label: String) {
    ALL("ALL", "All"),
    EASY("EASY", "Easy"),
    MEDIUM("MEDIUM", "Medium"),
    HARD("HARD", "Hard");

    companion object {
        fun fromKey(key: String?): DifficultyFilter =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ALL
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

data class AppSettings(
    val voiceLanguage: VoiceLanguage = VoiceLanguage.EN_US,
    val learningLevel: LearningLevel = LearningLevel.FIRST,
    val teachingStyle: TeachingStyle = TeachingStyle.SIMPLE,
    val responseLength: ResponseLength = ResponseLength.BALANCED,
    val speechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val autoSpeakLessons: Boolean = true,
    val autoReadMockQuestions: Boolean = false,
    val coachUseVoiceLanguage: Boolean = true,
    val autoReadCoachReplies: Boolean = false,
    val aptitudeSecondsPerQuestion: Int = 45,
    val defaultDifficulty: DifficultyFilter = DifficultyFilter.ALL,
    val keepScreenOnDuringVoice: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isVoiceMuted: Boolean = false
)

class AppSettingsStore(private val context: Context) {

    private object Keys {
        val VOICE_LANG = stringPreferencesKey("voice_language_code")
        val LEARNING_LEVEL = stringPreferencesKey("learning_level")
        val TEACHING_STYLE = stringPreferencesKey("teaching_style")
        val RESPONSE_LENGTH = stringPreferencesKey("response_length")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_lessons")
        val AUTO_READ_MOCK = booleanPreferencesKey("auto_read_mock_questions")
        val COACH_USE_VOICE_LANG = booleanPreferencesKey("coach_use_voice_language")
        val AUTO_READ_COACH = booleanPreferencesKey("auto_read_coach_replies")
        val APTITUDE_SECONDS = intPreferencesKey("aptitude_seconds_per_question")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on_during_voice")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VOICE_MUTED = booleanPreferencesKey("voice_muted")
    }

    val settingsFlow: Flow<AppSettings> = context.appSettingsDataStore.data.map { prefs ->
        AppSettings(
            voiceLanguage = VoiceLanguage.fromKey(prefs[Keys.VOICE_LANG]),
            learningLevel = LearningLevel.fromKey(prefs[Keys.LEARNING_LEVEL]),
            teachingStyle = TeachingStyle.fromKey(prefs[Keys.TEACHING_STYLE]),
            responseLength = ResponseLength.fromKey(prefs[Keys.RESPONSE_LENGTH]),
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.7f, 1.4f),
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.75f, 1.3f),
            autoSpeakLessons = prefs[Keys.AUTO_SPEAK] ?: true,
            autoReadMockQuestions = prefs[Keys.AUTO_READ_MOCK] ?: false,
            coachUseVoiceLanguage = prefs[Keys.COACH_USE_VOICE_LANG] ?: true,
            autoReadCoachReplies = prefs[Keys.AUTO_READ_COACH] ?: false,
            aptitudeSecondsPerQuestion = (prefs[Keys.APTITUDE_SECONDS] ?: 45).coerceIn(30, 90),
            defaultDifficulty = DifficultyFilter.fromKey(prefs[Keys.DEFAULT_DIFFICULTY]),
            keepScreenOnDuringVoice = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            isVoiceMuted = prefs[Keys.VOICE_MUTED] ?: false
        )
    }

    suspend fun setVoiceLanguage(language: VoiceLanguage) {
        context.appSettingsDataStore.edit { it[Keys.VOICE_LANG] = language.key }
    }

    suspend fun setLearningLevel(level: LearningLevel) {
        context.appSettingsDataStore.edit { it[Keys.LEARNING_LEVEL] = level.key }
    }

    suspend fun setTeachingStyle(style: TeachingStyle) {
        context.appSettingsDataStore.edit { it[Keys.TEACHING_STYLE] = style.key }
    }

    suspend fun setResponseLength(length: ResponseLength) {
        context.appSettingsDataStore.edit { it[Keys.RESPONSE_LENGTH] = length.key }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.appSettingsDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setVoicePitch(pitch: Float) {
        context.appSettingsDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.75f, 1.3f) }
    }

    suspend fun setAutoSpeakLessons(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setAutoReadMockQuestions(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.AUTO_READ_MOCK] = enabled }
    }

    suspend fun setCoachUseVoiceLanguage(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.COACH_USE_VOICE_LANG] = enabled }
    }

    suspend fun setAutoReadCoachReplies(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.AUTO_READ_COACH] = enabled }
    }

    suspend fun setAptitudeSecondsPerQuestion(seconds: Int) {
        context.appSettingsDataStore.edit { it[Keys.APTITUDE_SECONDS] = seconds.coerceIn(30, 90) }
    }

    suspend fun setDefaultDifficulty(difficulty: DifficultyFilter) {
        context.appSettingsDataStore.edit { it[Keys.DEFAULT_DIFFICULTY] = difficulty.key }
    }

    suspend fun setKeepScreenOnDuringVoice(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setVoiceMuted(muted: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.VOICE_MUTED] = muted }
    }

    suspend fun resetToDefaults() {
        context.appSettingsDataStore.edit { it.clear() }
    }
}
