package com.ayon.jarves.ai

import com.ayon.jarves.ui.CommandParser
import com.ayon.jarves.ui.Intent
import com.ayon.jarves.ui.unknownFallbackFor
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * v2.0.0 — Gemini AI provider (Google Generative AI REST API).
 *
 * Ayon approved internet + API use on 2026-12-04, reversing the original
 * no-API rule. The API key is NEVER hardcoded: it comes from
 * [com.ayon.jarves.settings.JarvesSettings] (entered in the Settings
 * screen, stored only on the phone). With no key, or no internet, this
 * provider falls back to the offline [LocalRuleBasedProvider] and tells
 * the user in Bangla what is missing.
 *
 * No new dependencies: plain [HttpURLConnection] + hand-rolled minimal
 * JSON string handling (org.json is stubbed in JVM unit tests, so the
 * response parsing here is pure Kotlin and fully unit-testable).
 *
 * What Gemini is used for — text only: general questions (ASK_AI),
 * translation (TRANSLATE), writing (WRITE), summarizing (SUMMARIZE).
 * Image / music / video generation is NOT attempted — those need
 * different APIs and are not part of this build.
 */
class GeminiProvider(
    private val apiKey: String,
    private val model: String = DEFAULT_MODEL
) : AiProvider {

    override val id: String = ID
    override val displayName: String = "Gemini (Google AI)"
    override val description: String =
        "ইন্টারনেট AI — সাধারণ প্রশ্ন, অনুবাদ, লেখা ও সারাংশের জন্য " +
            "Google Gemini ব্যবহার করে। API কী সেটিংসে সংরক্ষিত থাকে।"

    private val local = LocalRuleBasedProvider()

    override fun respond(input: String, context: AssistantContext): AssistantResponse {
        val cmd = CommandParser.parse(input)
        val isAiTask = cmd.intent == Intent.ASK_AI ||
            cmd.intent == Intent.TRANSLATE ||
            cmd.intent == Intent.WRITE ||
            cmd.intent == Intent.SUMMARIZE ||
            cmd.intent == Intent.UNKNOWN
        if (!isAiTask) {
            // Local intents (greetings, open app, notes, battery...) are
            // answered offline exactly as before.
            return local.respond(input, context)
        }
        if (apiKey.isBlank()) return AssistantResponse(NO_GEMINI_KEY_MESSAGE)
        val prompt = buildPrompt(cmd, input) ?: return AssistantResponse(unknownFallbackFor(input))
        return try {
            AssistantResponse(ask(prompt))
        } catch (e: IOException) {
            AssistantResponse(INTERNET_ERROR_MESSAGE)
        } catch (e: Exception) {
            AssistantResponse(GENERIC_ERROR_MESSAGE)
        }
    }

    /**
     * One Gemini call. Synchronous — callers MUST run it off the main
     * thread (MainViewModel uses Dispatchers.IO). Returns the reply text,
     * or a Bangla error message when the API call fails.
     */
    fun ask(prompt: String): String {
        val url = URL("$BASE_URL/models/$model:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            // Key as a header, never in the URL (URLs can end up in logs).
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val body = """{"contents":[{"parts":[{"text":${jsonEscape(prompt)}}]}],
                |"generationConfig":{"maxOutputTokens":1024}}""".trimMargin()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
            if (code in 200..299) {
                return parseResponseJson(raw)
                    ?: "দুঃখিত স্যার, Gemini-র উত্তরটা পড়তে পারিনি। আরেকবার চেষ্টা করবেন কি?"
            }
            return when (code) {
                400, 401, 403 -> INVALID_KEY_MESSAGE
                429 -> QUOTA_MESSAGE
                else -> {
                    val apiMsg = extractJsonStringField(raw, "message")
                    if (!apiMsg.isNullOrBlank()) "দুঃখিত স্যার, Gemini বলেছে: $apiMsg"
                    else GENERIC_ERROR_MESSAGE
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val ID = "gemini"
        // gemini-3.6-flash retires 2027-01-28 (Google model lifecycle,
        // checked 2026-12-18); gemini-3.8-flash is supported to
        // 2027-09-02 or later. Keep this current or AI tasks return 404.
        const val DEFAULT_MODEL = "gemini-3.8-flash"
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

        const val NO_GEMINI_KEY_MESSAGE =
            "স্যার, এই কাজের জন্য ইন্টারনেট AI (Gemini) লাগবে, কিন্তু এখনো " +
                "কোনো API কী দেওয়া হয়নি। সেটিংসে গিয়ে আপনার Gemini API কী " +
                "দিন — aistudio.google.com/apikey থেকে বিনামূল্যে কী বানানো যায়। " +
                "কী না থাকলে আমি অফলাইনেই সাহায্য করব।"
        const val INTERNET_ERROR_MESSAGE =
            "দুঃখিত স্যার, ইন্টারনেটে সংযোগ পাচ্ছি না। নেট চালু করে আবার " +
                "চেষ্টা করবেন কি? অফলাইন কাজগুলো (অ্যাপ খোলা, নোট, রিমাইন্ডার) " +
                "এমনিতেই চলবে।"
        const val INVALID_KEY_MESSAGE =
            "দুঃখিত স্যার, Gemini API কী-টি ঠিক মনে হচ্ছে না বা বন্ধ আছে। " +
                "সেটিংসে গিয়ে কী-টি আবার দেখে নিন — aistudio.google.com/apikey " +
                "থেকে নতুন কী বানাতে পারেন।"
        const val QUOTA_MESSAGE =
            "দুঃখিত স্যার, Gemini-র আজকের ফ্রি সীমা শেষ হয়ে গেছে মনে হচ্ছে। " +
                "একটু পরে আবার চেষ্টা করবেন কি?"
        const val GENERIC_ERROR_MESSAGE =
            "দুঃখিত স্যার, Gemini-র সাথে কথা বলতে গিয়ে সমস্যা হয়েছে। " +
                "একটু পরে আবার চেষ্টা করবেন কি?"

        /** Build the Gemini prompt for an AI intent. Pure Kotlin — unit-testable. */
        fun buildPrompt(cmd: com.ayon.jarves.ui.ParsedCommand, rawInput: String): String? {
            val question = cmd.arg?.takeIf { it.isNotBlank() } ?: rawInput.trim()
            return when (cmd.intent) {
                Intent.TRANSLATE -> {
                    val target = when (cmd.arg2) {
                        "en" -> "English"
                        "bn" -> "Bengali (বাংলা)"
                        else -> if (question.any { it in 'অ'..'হ' || it in 'ঁ'..'৺' }) "English" else "Bengali (বাংলা)"
                    }
                    "Translate the following text to $target. Reply with only the translation, no explanation.\n\n$question"
                }
                Intent.WRITE -> {
                    "You are Jarves, a helpful Bengali personal assistant. " +
                        "Write the following in Bengali (unless the request is clearly in English, then write in English). " +
                        "Keep it natural and ready to send.\n\nRequest: $question"
                }
                Intent.SUMMARIZE -> {
                    "Summarize the following text briefly in Bengali, keeping the main points. " +
                        "If the text is very short, just restate its main point in one or two lines.\n\n$question"
                }
                Intent.ASK_AI, Intent.UNKNOWN -> {
                    "You are Jarves, a helpful Bengali personal assistant for a user named Ayon. " +
                        "Answer in Bengali unless the question is clearly in English. " +
                        "Be concise and friendly.\n\nQuestion: $question"
                }
                else -> null
            }
        }

        /** Extract the reply text from a Gemini generateContent response. */
        fun parseResponseJson(json: String): String? =
            extractJsonStringField(json, "text")?.trim()?.takeIf { it.isNotEmpty() }

        /** Escape a string for inclusion inside a JSON string literal. */
        fun jsonEscape(value: String): String {
            val sb = StringBuilder("\"")
            for (c in value) {
                when (c) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    '\b' -> sb.append("\\b")
                    '\u000C' -> sb.append("\\f")
                    else -> if (c.code < 0x20) sb.append(String.format("\\u%04x", c.code))
                    else sb.append(c)
                }
            }
            return sb.append("\"").toString()
        }

        /**
         * Find the FIRST `"field": "value"` string in [json] and decode it
         * (handles \", \\, \n, \t, \/, \b, \f, \r and \uXXXX escapes).
         * Minimal on purpose — the Gemini responses we read only need the
         * "text" (success) and "message" (error) string fields.
         */
        fun extractJsonStringField(json: String, field: String): String? {
            val key = "\"$field\""
            var searchFrom = 0
            while (true) {
                val keyIdx = json.indexOf(key, searchFrom)
                if (keyIdx < 0) return null
                var i = keyIdx + key.length
                while (i < json.length && json[i].isWhitespace()) i++
                if (i >= json.length || json[i] != ':') {
                    searchFrom = keyIdx + key.length
                    continue
                }
                i++
                while (i < json.length && json[i].isWhitespace()) i++
                if (i >= json.length || json[i] != '"') {
                    searchFrom = keyIdx + key.length
                    continue
                }
                i++
                val sb = StringBuilder()
                while (i < json.length) {
                    val c = json[i]
                    if (c == '"') return sb.toString()
                    if (c == '\\' && i + 1 < json.length) {
                        val e = json[i + 1]
                        when (e) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                if (i + 5 < json.length) {
                                    val hex = json.substring(i + 2, i + 6)
                                    sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                                    i += 4
                                }
                            }
                            else -> sb.append(e)
                        }
                        i += 2
                    } else {
                        sb.append(c)
                        i++
                    }
                }
                return null // unterminated string
            }
        }
    }
}
