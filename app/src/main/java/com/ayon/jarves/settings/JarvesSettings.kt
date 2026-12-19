package com.ayon.jarves.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * v2.0.0 — Jarves settings, stored only on the phone (SharedPreferences).
 *
 * The Gemini API key lives HERE and nowhere else: it is never hardcoded,
 * never logged, and never sent anywhere except to Google's Gemini API
 * (as the x-goog-api-key header) when the user asks an AI question.
 *
 * Defaults live in [JarvesSettingsDefaults] (pure Kotlin, unit-testable);
 * [JarvesSettings] is the thin Android wrapper around SharedPreferences.
 */
object JarvesSettingsDefaults {
    const val USER_NAME = "অয়ন"
    const val FATHER_NAME = "আরিফ খান"
    /** "bn" (বাংলা) or "en" (English). */
    const val LANGUAGE = "bn"
    /** TTS speech rate: 0.5 (slow) .. 2.0 (fast). */
    const val TTS_RATE = 1.0f
    /** TTS pitch: 0.5 (low) .. 2.0 (high). */
    const val TTS_PITCH = 1.0f
    /** Speak loudly (full TTS volume) — Ayon asked for loud speech. */
    const val TTS_LOUD = true
    /** Continuous voice mode: keep listening after each reply. */
    const val CONTINUOUS_VOICE = false
    /** Wake word ("হেই জার্ভিস") — only works while the app is open. */
    const val WAKE_WORD = false
    const val GEMINI_API_KEY = ""
}

/** All settings in one snapshot, so the UI can edit and save them together. */
data class JarvesSettingsValues(
    val userName: String = JarvesSettingsDefaults.USER_NAME,
    val fatherName: String = JarvesSettingsDefaults.FATHER_NAME,
    val language: String = JarvesSettingsDefaults.LANGUAGE,
    val ttsRate: Float = JarvesSettingsDefaults.TTS_RATE,
    val ttsPitch: Float = JarvesSettingsDefaults.TTS_PITCH,
    val ttsLoud: Boolean = JarvesSettingsDefaults.TTS_LOUD,
    val continuousVoice: Boolean = JarvesSettingsDefaults.CONTINUOUS_VOICE,
    val wakeWord: Boolean = JarvesSettingsDefaults.WAKE_WORD,
    val geminiApiKey: String = JarvesSettingsDefaults.GEMINI_API_KEY
)

class JarvesSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): JarvesSettingsValues = JarvesSettingsValues(
        userName = prefs.getString(KEY_USER_NAME, JarvesSettingsDefaults.USER_NAME)
            ?: JarvesSettingsDefaults.USER_NAME,
        fatherName = prefs.getString(KEY_FATHER_NAME, JarvesSettingsDefaults.FATHER_NAME)
            ?: JarvesSettingsDefaults.FATHER_NAME,
        language = prefs.getString(KEY_LANGUAGE, JarvesSettingsDefaults.LANGUAGE)
            ?: JarvesSettingsDefaults.LANGUAGE,
        ttsRate = prefs.getFloat(KEY_TTS_RATE, JarvesSettingsDefaults.TTS_RATE),
        ttsPitch = prefs.getFloat(KEY_TTS_PITCH, JarvesSettingsDefaults.TTS_PITCH),
        ttsLoud = prefs.getBoolean(KEY_TTS_LOUD, JarvesSettingsDefaults.TTS_LOUD),
        continuousVoice = prefs.getBoolean(
            KEY_CONTINUOUS_VOICE, JarvesSettingsDefaults.CONTINUOUS_VOICE
        ),
        wakeWord = prefs.getBoolean(KEY_WAKE_WORD, JarvesSettingsDefaults.WAKE_WORD),
        geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, JarvesSettingsDefaults.GEMINI_API_KEY)
            ?: JarvesSettingsDefaults.GEMINI_API_KEY
    )

    fun save(values: JarvesSettingsValues) {
        prefs.edit().apply {
            putString(KEY_USER_NAME, values.userName.trim().ifEmpty { JarvesSettingsDefaults.USER_NAME })
            putString(KEY_FATHER_NAME, values.fatherName.trim().ifEmpty { JarvesSettingsDefaults.FATHER_NAME })
            putString(KEY_LANGUAGE, if (values.language == "en") "en" else "bn")
            putFloat(KEY_TTS_RATE, values.ttsRate.coerceIn(0.5f, 2.0f))
            putFloat(KEY_TTS_PITCH, values.ttsPitch.coerceIn(0.5f, 2.0f))
            putBoolean(KEY_TTS_LOUD, values.ttsLoud)
            putBoolean(KEY_CONTINUOUS_VOICE, values.continuousVoice)
            putBoolean(KEY_WAKE_WORD, values.wakeWord)
            putString(KEY_GEMINI_API_KEY, values.geminiApiKey.trim())
        }.apply()
    }

    /** Convenience reads used by MainViewModel / MainActivity. */
    val geminiApiKey: String get() = load().geminiApiKey
    val isGeminiConfigured: Boolean get() = geminiApiKey.isNotBlank()
    val language: String get() = load().language
    val continuousVoiceEnabled: Boolean get() = load().continuousVoice
    val wakeWordEnabled: Boolean get() = load().wakeWord

    companion object {
        const val PREFS = "jarves_settings"
        const val KEY_USER_NAME = "user_name"
        const val KEY_FATHER_NAME = "father_name"
        const val KEY_LANGUAGE = "language"
        const val KEY_TTS_RATE = "tts_rate"
        const val KEY_TTS_PITCH = "tts_pitch"
        const val KEY_TTS_LOUD = "tts_loud"
        const val KEY_CONTINUOUS_VOICE = "continuous_voice"
        const val KEY_WAKE_WORD = "wake_word"
        const val KEY_GEMINI_API_KEY = "gemini_api_key"
    }
}
