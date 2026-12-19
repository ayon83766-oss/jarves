package com.ayon.jarves.voice

/**
 * v2.0.0 — "Hey Jarvis" wake-word detection (best-effort, honest limits).
 *
 * How it works: while Jarves is OPEN and continuous voice mode is on,
 * recognised speech is checked for the wake phrase. If heard, Jarves
 * greets and enters active listening.
 *
 * What it does NOT do: it is NOT "Hey Google". There is no always-on
 * low-power hotword engine here — SpeechRecognizer needs the app open
 * and the mic session running, the phone must be unlocked with Jarves
 * in the foreground, and keeping the mic open uses noticeably more
 * battery. The [WakeWordService] foreground service only keeps the
 * listening session alive while the app is open; if Android kills the
 * app or the user swipes it away, the wake word stops working until
 * Jarves is opened again.
 */
object WakeWordHelper {

    /** Phrases that wake Jarves (checked case-insensitively). */
    val WAKE_PHRASES = listOf(
        "hey jarvis", "hey jarves", "hey jarvise",
        "হেই জার্ভিস", "হে জার্ভিস", "হেই জারভিস"
    )

    /** True when [text] contains a wake phrase. */
    fun containsWakeWord(text: String): Boolean {
        val lower = text.trim().lowercase()
        return WAKE_PHRASES.any { lower.contains(it) }
    }

    /** Remove the wake phrase from [text] ("হেই জার্ভিস, ইউটিউব খোলো"
     *  -> "ইউটিউব খোলো"), so the rest can be handled as a command. */
    fun stripWakeWord(text: String): String {
        var out = text.trim()
        for (phrase in WAKE_PHRASES) {
            val idx = out.lowercase().indexOf(phrase)
            if (idx >= 0) {
                out = (out.substring(0, idx) + out.substring(idx + phrase.length))
                    .trim().trimStart(',', '।', ' ').trim()
            }
        }
        return out
    }

    const val WAKE_GREETING = "হ্যালো স্যার, আমি শুনছি। কী সাহায্য করতে পারি?"
    const val SLEEPING_HINT =
        "জেগে উঠতে 'হেই জার্ভিস' বলুন স্যার।"
}
