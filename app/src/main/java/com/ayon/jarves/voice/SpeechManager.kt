package com.ayon.jarves.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Voice in + voice out.
 *
 * - SpeechRecognizer listens until onEndOfSpeech (the user taps the mic
 *   once and talks until they finish — we never cut them off early).
 * - On error we report the error text through [Listener.onError] so the
 *   UI can SHOW it instead of closing silently.
 * - Every reply is spoken with Android TextToSpeech (Bengali if available).
 */
class SpeechManager(context: Context) {

    interface Listener {
        fun onPartialText(text: String)
        fun onFinalText(text: String)
        fun onError(message: String)
        fun onListeningStarted()
        fun onListeningEnded()
    }

    var listener: Listener? = null

    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val bn = Locale("bn", "BD")
                val result = tts?.setLanguage(bn)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    tts?.language = Locale.getDefault()
                }
                ttsReady = true
            }
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    /** Start listening. Keeps going until the user stops speaking
     *  (onEndOfSpeech) — a single tap, not hold-to-talk. */
    fun startListening() {
        if (listening) return
        if (!isSpeechRecognitionAvailable()) {
            listener?.onError("দুঃখিত স্যার, এই ফোনে ভয়েস রিকগনিশন পাওয়া যাচ্ছে না।")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    listener?.onListeningStarted()
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                // The key requirement: stay open until speech actually ends.
                override fun onEndOfSpeech() {
                    listening = false
                    listener?.onListeningEnded()
                }

                override fun onError(error: Int) {
                    listening = false
                    listener?.onListeningEnded()
                    listener?.onError(errorMessageFor(error))
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) listener?.onFinalText(text)
                    else listener?.onError("দুঃখিত স্যার, আপনার কথা বুঝতে পারিনি। আরেকবার বলবেন কি?")
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    matches?.firstOrNull()?.let { listener?.onPartialText(it) }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer?.startListening(intent)
    }

    fun stopListening() {
        try { recognizer?.stopListening() } catch (e: Exception) { /* ignore */ }
        listening = false
    }

    fun cancelListening() {
        try { recognizer?.cancel() } catch (e: Exception) { /* ignore */ }
        listening = false
    }

    /** Speak a reply with Android TTS. */
    fun speak(text: String) {
        if (!ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarves-${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun destroy() {
        try { recognizer?.destroy() } catch (e: Exception) { /* ignore */ }
        tts?.stop()
        tts?.shutdown()
    }

    private fun errorMessageFor(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "দুঃখিত স্যার, অডিওতে সমস্যা হয়েছে।"
        SpeechRecognizer.ERROR_CLIENT -> "দুঃখিত স্যার, ভয়েস শোনায় সমস্যা হয়েছে।"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "দুঃখিত স্যার, মাইক্রোফোনের অনুমতি দেওয়া হয়নি। সেটিংস থেকে অনুমতি দিন।"
        SpeechRecognizer.ERROR_NETWORK -> "দুঃখিত স্যার, ভয়েস শুনতে নেটওয়ার্ক লাগছে। অফলাইন মোডে টাইপ করে বলুন।"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "দুঃখিত স্যার, নেটওয়ার্ক সময় শেষ হয়ে গেছে।"
        SpeechRecognizer.ERROR_NO_MATCH -> "দুঃখিত স্যার, আপনার কথা বুঝতে পারিনি। আরেকবার বলবেন কি?"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "দুঃখিত স্যার, ভয়েস শোনার যন্ত্রটি ব্যস্ত আছে। একটু পরে আবার চেষ্টা করুন।"
        SpeechRecognizer.ERROR_SERVER -> "দুঃখিত স্যার, সার্ভারে সমস্যা হয়েছে।"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "দুঃখিত স্যার, কোনো কথা শোনা যায়নি। আরেকবার বলবেন কি?"
        else -> "দুঃখিত স্যার, ভয়েস শোনায় সমস্যা হয়েছে (কোড $error)।"
    }
}
