package com.ayon.jarves.ui

import java.util.Locale

/** Every intent Jarves understands. UNKNOWN has a varied fallback —
 *  it must never be a single canned line for every input. */
enum class Intent {
    GREETING_HELLO, GREETING_HI, GREETING_GENERIC,
    OPEN_APP, OPEN_SETTINGS, OPEN_CAMERA,
    REMEMBER, RECALL_MEMORY, EDIT_MEMORY, DELETE_MEMORY, LIST_MEMORIES,
    CREATE_NOTE, READ_NOTES, DELETE_NOTE,
    CREATE_REMINDER, LIST_REMINDERS, DELETE_REMINDER,
    BATTERY, FLASHLIGHT_ON, FLASHLIGHT_OFF,
    TIME, DATE, HELP, ABOUT_ASSISTANT, UNKNOWN
}

data class ParsedCommand(
    val intent: Intent,
    /** e.g. app key ("youtube"), memory key ("নাম"), note/reminder text. */
    val arg: String? = null,
    /** Second argument, e.g. the value for a memory, or minutes for a reminder. */
    val arg2: String? = null,
    val raw: String = ""
)

/** Varied fallbacks for UNKNOWN — picked deterministically from the input
 *  so the same input always gets the same reply, but different inputs
 *  get different replies. Never one default line for everything. */
internal val UNKNOWN_FALLBACKS = listOf(
    "দুঃখিত স্যার, এটা ঠিক বুঝতে পারিনি। আরেকবার একটু অন্যভাবে বলবেন কি?",
    "এই কথাটা আমার জানা নেই স্যার। আপনি চাইলে নোট করে রাখতে পারি, অথবা সাহায্য লিখে দেখুন।",
    "স্যার, আমি এই অনুরোধটা বুঝতে পারছি না। ইউটিউব খুলুন, ব্যাটারি কত, বা নোট লেখো — এমন করে বললে আমি সাহায্য করতে পারব।"
)

fun unknownFallbackFor(input: String): String {
    val idx = (input.hashCode() and Int.MAX_VALUE) % UNKNOWN_FALLBACKS.size
    return UNKNOWN_FALLBACKS[idx]
}

/** Pure-Kotlin command parser — no Android dependencies, fully unit-testable. */
object CommandParser {

    const val HELLO_REPLY = "হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?"
    const val HI_REPLY = "হাই স্যার।"

    /** Memory keys, longest first when matching. */
    val KNOWN_MEMORY_KEYS = listOf(
        "বাবার নাম", "মায়ের নাম", "জন্মদিন", "ঠিকানা",
        "নাম", "বাবা", "মা", "পছন্দের খাবার", "পছন্দের রং"
    )

    /** Normalise recall keys to the stored key ("বাবা" -> "বাবার নাম"). */
    fun normalizeMemoryKey(key: String): String = when (key.trim()) {
        "বাবা", "father", "father's name", "বাবার" -> "বাবার নাম"
        "মা", "mother", "mother's name", "মায়ের" -> "মায়ের নাম"
        "name", "নাম" -> "নাম"
        else -> key.trim()
    }

    /** Bengali + English app names -> internal app key (see DeviceActions). */
    val APP_ALIASES: Map<String, String> = mapOf(
        "youtube" to "youtube", "ইউটিউব" to "youtube", "ইউটুব" to "youtube",
        "maps" to "maps", "map" to "maps", "মানচিত্র" to "maps", "ম্যাপ" to "maps",
        "গুগল ম্যাপ" to "maps",
        "camera" to "camera", "ক্যামেরা" to "camera",
        "settings" to "settings", "সেটিংস" to "settings",
        "calculator" to "calculator", "ক্যালকুলেটর" to "calculator",
        "chrome" to "chrome", "ক্রোম" to "chrome",
        "gmail" to "gmail", "জিমেইল" to "gmail", "জিমেল" to "gmail",
        "phone" to "phone", "ফোন" to "phone",
        "messages" to "messages", "মেসেজ" to "messages", "মেসেজেস" to "messages",
        "gallery" to "gallery", "গ্যালারি" to "gallery",
        "clock" to "clock", "ঘড়ি" to "clock", "ঘড়ি" to "clock"
    )

    /** Bengali digits ০-৯ -> ASCII 0-9, so "৩০ মিনিট" parses as 30. */
    fun toAsciiDigits(s: String): String = s.map { c ->
        if (c in '০'..'৯') ('0' + (c - '০')) else c
    }.joinToString("")

    fun normalize(input: String): String =
        toAsciiDigits(input.trim().lowercase(Locale("bn")))
            .trimEnd('।', '.', '?', '!', '？')

    fun parse(rawInput: String): ParsedCommand {
        val raw = rawInput.trim()
        val input = normalize(raw)
        if (input.isEmpty()) return ParsedCommand(Intent.UNKNOWN, raw = raw)

        // ---- Exact greetings (spec) ----
        if (input == "হ্যালো" || input == "hello") {
            return ParsedCommand(Intent.GREETING_HELLO, raw = raw)
        }
        if (input == "হাই" || input == "hi" || input == "হাই স্যার") {
            return ParsedCommand(Intent.GREETING_HI, raw = raw)
        }
        if (input.startsWith("হ্যালো ") || input.startsWith("hello ") ||
            input.startsWith("হাই ") || input.startsWith("hi ") ||
            input == "আসসালামু আলাইকুম" || input == "শুভ সকাল" ||
            input == "শুভ বিকাল" || input == "শুভ সন্ধ্যা" || input == "নমস্কার"
        ) {
            return ParsedCommand(Intent.GREETING_GENERIC, raw = raw)
        }

        // ---- About the assistant (only place provider info is shown) ----
        if (input.contains("তুমি কে") || input.contains("তোমার সম্পর্কে") ||
            input.contains("তুমি কোন ai") || input.contains("তুমি কোন এআই") ||
            input.contains("তোমার নাম কি") || input.contains("who are you") ||
            input.contains("about yourself") || input.contains("তোমাকে কে বানিয়েছে")
        ) {
            return ParsedCommand(Intent.ABOUT_ASSISTANT, raw = raw)
        }

        // ---- Help ----
        if (input == "সাহায্য" || input == "help" || input.contains("কি কি করতে পারো") ||
            input.contains("তুমি কি করতে পারো") || input.contains("what can you do")
        ) {
            return ParsedCommand(Intent.HELP, raw = raw)
        }

        // ---- Battery ----
        if (input.contains("ব্যাটারি") || input.contains("battery")) {
            return ParsedCommand(Intent.BATTERY, raw = raw)
        }

        // ---- Flashlight ----
        if (input.contains("ফ্ল্যাশলাইট বন্ধ") || input.contains("টর্চ বন্ধ") ||
            input.contains("flashlight off") || input.contains("torch off") ||
            input.contains("ফ্ল্যাশলাইট অফ")
        ) {
            return ParsedCommand(Intent.FLASHLIGHT_OFF, raw = raw)
        }
        if (input.contains("ফ্ল্যাশলাইট") || input.contains("টর্চ") ||
            input.contains("flashlight") || input.contains("torch")
        ) {
            return ParsedCommand(Intent.FLASHLIGHT_ON, raw = raw)
        }

        // ---- Time / date ----
        if (input.contains("কটা বাজে") || input.contains("কয়টা বাজে") ||
            input.contains("সময় কত") || input.contains("what time") ||
            input.contains("what is the time")
        ) {
            return ParsedCommand(Intent.TIME, raw = raw)
        }
        if (input.contains("আজকের তারিখ") || input.contains("আজ কি বার") ||
            input.contains("what is the date") || input.contains("today's date")
        ) {
            return ParsedCommand(Intent.DATE, raw = raw)
        }

        // ---- Memories: delete / edit / list / recall / remember ----
        // Delete: "আমার নাম ভুলে যাও", "মেমোরি মুছে দাও নাম"
        // Anchored ($) so "নোট মুছে দাও ১" / "রিমাইন্ডার মুছে দাও ১" do NOT
        // get swallowed here — those are handled by the notes/reminders
        // sections below.
        Regex("""(?:আমার\s+)?(.+?)\s*(?:ভুলে যাও|মুছে (?:দাও|ফেলো))\s*$""").find(input)?.let {
            return ParsedCommand(Intent.DELETE_MEMORY, arg = it.groupValues[1].trim(), raw = raw)
        }
        if (input.startsWith("মেমোরি মুছে দাও") || input.startsWith("delete memory")) {
            val key = input.removePrefix("মেমোরি মুছে দাও").removePrefix("delete memory").trim()
            return ParsedCommand(Intent.DELETE_MEMORY, arg = key.ifEmpty { null }, raw = raw)
        }
        if (input.contains("মেমোরি") && input.contains("দেখাও") ||
            input == "মেমোরিগুলো দেখাও" || input == "list memories"
        ) {
            return ParsedCommand(Intent.LIST_MEMORIES, raw = raw)
        }
        // Edit: "আমার নাম বদলে X করো" / "আমার নাম পরিবর্তন করো X"
        Regex("""আমার\s+(.+?)\s*(?:বদলে|পরিবর্তন করে|পরিবর্তন করো)\s*(.+)?""").find(input)?.let {
            val key = it.groupValues[1].trim()
            val value = it.groupValues[2].trim().removeSuffix("করো").trim()
            if (value.isNotEmpty()) return ParsedCommand(Intent.EDIT_MEMORY, arg = key, arg2 = value, raw = raw)
        }
        // Recall: "আমার নাম কি?" / "আমার বাবা কে?"
        Regex("""আমার\s+(.+?)\s*(?:কি|কে)\s*\??$""").find(input)?.let {
            val key = it.groupValues[1].trim()
            if (key.isNotEmpty()) return ParsedCommand(Intent.RECALL_MEMORY, arg = key, raw = raw)
        }
        Regex("""what is my (.+?)\??$""").find(input)?.let {
            return ParsedCommand(Intent.RECALL_MEMORY, arg = it.groupValues[1].trim(), raw = raw)
        }
        Regex("""who is my (.+?)\??$""").find(input)?.let {
            return ParsedCommand(Intent.RECALL_MEMORY, arg = it.groupValues[1].trim(), raw = raw)
        }
        // Remember: "আমার নাম অয়ন" / "আমার বাবার নাম আরিফ খান" / "মনে রাখো ..."
        val rememberBody = input.removePrefix("মনে রাখো").removePrefix("মনে রাখ").trim()
        // Longest known key first — so "বাবার নাম" is the key, not "বাবার".
        for (known in KNOWN_MEMORY_KEYS.sortedByDescending { it.length }) {
            val prefix = "আমার $known "
            if (rememberBody.startsWith(prefix)) {
                val value = rememberBody.removePrefix(prefix).trim()
                if (value.isNotEmpty()) {
                    return ParsedCommand(Intent.REMEMBER, arg = known, arg2 = value, raw = raw)
                }
            }
        }
        Regex("""আমার\s+(.+?)\s+(.+)$""").find(rememberBody)?.let {
            val key = it.groupValues[1].trim()
            val value = it.groupValues[2].trim()
            if (key.isNotEmpty() && value.isNotEmpty() && !value.contains(" ")) {
                // single-word value, e.g. আমার নাম অয়ন
                return ParsedCommand(Intent.REMEMBER, arg = key, arg2 = value, raw = raw)
            }
            if (key.isNotEmpty() && value.isNotEmpty()) {
                return ParsedCommand(Intent.REMEMBER, arg = key, arg2 = value, raw = raw)
            }
        }
        Regex("""my (.+?) is (.+)$""").find(input)?.let {
            return ParsedCommand(Intent.REMEMBER, arg = it.groupValues[1].trim(), arg2 = it.groupValues[2].trim(), raw = raw)
        }
        Regex("""remember (?:that )?my (.+?) is (.+)$""").find(input)?.let {
            return ParsedCommand(Intent.REMEMBER, arg = it.groupValues[1].trim(), arg2 = it.groupValues[2].trim(), raw = raw)
        }

        // ---- Notes ----
        if (input.startsWith("নোট মুছে দাও") || input.startsWith("নোট ডিলিট করো") ||
            input.startsWith("delete note")
        ) {
            val num = input.filter { it.isDigit() }.toIntOrNull()
            return ParsedCommand(Intent.DELETE_NOTE, arg = num?.toString(), raw = raw)
        }
        if (input.contains("নোট") && (input.contains("দেখাও") || input.contains("পড়ো") ||
                input.contains("পড়ো") || input.contains("লিস্ট") || input.contains("show notes"))
        ) {
            return ParsedCommand(Intent.READ_NOTES, raw = raw)
        }
        Regex("""(?:নোট (?:লেখো|তৈরি করো|লিখে রাখো)|নোট:)\s*(.+)$""").find(input)?.let {
            return ParsedCommand(Intent.CREATE_NOTE, arg = it.groupValues[1].trim(), raw = raw)
        }
        if (input.startsWith("নোট ")) {
            return ParsedCommand(Intent.CREATE_NOTE, arg = input.removePrefix("নোট ").trim(), raw = raw)
        }

        // ---- Reminders ----
        if (input.contains("রিমাইন্ডার") && (input.contains("দেখাও") || input.contains("লিস্ট") ||
                input.contains("তালিকা") || input.contains("list reminders"))
        ) {
            return ParsedCommand(Intent.LIST_REMINDERS, raw = raw)
        }
        if (input.startsWith("রিমাইন্ডার মুছে দাও") || input.startsWith("রিমাইন্ডার ডিলিট")) {
            val num = input.filter { it.isDigit() }.toIntOrNull()
            return ParsedCommand(Intent.DELETE_REMINDER, arg = num?.toString(), raw = raw)
        }
        Regex("""রিমাইন্ডার (?:দাও|সেট করো|তৈরি করো)\s*(.+)$""").find(input)?.let {
            val body = it.groupValues[1].trim()
            val minutes = parseMinutesFromNow(body)
            return ParsedCommand(Intent.CREATE_REMINDER, arg = body, arg2 = minutes?.toString(), raw = raw)
        }
        Regex("""remind me (?:to )?(.+)$""").find(input)?.let {
            return ParsedCommand(Intent.CREATE_REMINDER, arg = it.groupValues[1].trim(), raw = raw)
        }
        Regex("""(.+?)\s+(\d+)\s*মিনিট পর""").find(input)?.let {
            return ParsedCommand(Intent.CREATE_REMINDER, arg = it.groupValues[1].trim(), arg2 = it.groupValues[2], raw = raw)
        }

        // ---- Open apps (Bengali + English) ----
        // "ইউটিউব খুলুন" / "open youtube" / "ইউটিউব খোলো"
        val cleaned = input
            .replace(" খুলুন", "").replace(" খোলো", "")
            .removePrefix("open ").removePrefix("খুলুন ").trim()
        for ((alias, key) in APP_ALIASES) {
            if (cleaned == alias || cleaned.contains(alias) &&
                (input.contains("খুল") || input.startsWith("open"))) {
                return when (key) {
                    "settings" -> ParsedCommand(Intent.OPEN_SETTINGS, raw = raw)
                    "camera" -> ParsedCommand(Intent.OPEN_CAMERA, raw = raw)
                    else -> ParsedCommand(Intent.OPEN_APP, arg = key, raw = raw)
                }
            }
        }
        if (input.contains("সেটিংস") || input.contains("settings")) {
            return ParsedCommand(Intent.OPEN_SETTINGS, raw = raw)
        }

        return ParsedCommand(Intent.UNKNOWN, raw = raw)
    }

    /** "৩০ মিনিট পর" / "30 minutes" -> minutes as Int, else null. */
    fun parseMinutesFromNow(rawText: String): Int? {
        val text = toAsciiDigits(rawText)
        Regex("""(\d+)\s*মিনিট""").find(text)?.let { return it.groupValues[1].toIntOrNull() }
        Regex("""(\d+)\s*minutes?""").find(text)?.let { return it.groupValues[1].toIntOrNull() }
        Regex("""(\d+)\s*ঘণ্টা""").find(text)?.let {
            return (it.groupValues[1].toIntOrNull() ?: return null) * 60
        }
        return null
    }
}
