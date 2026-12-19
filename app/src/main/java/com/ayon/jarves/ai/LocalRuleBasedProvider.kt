package com.ayon.jarves.ai

import com.ayon.jarves.ui.CommandParser
import com.ayon.jarves.ui.Intent
import com.ayon.jarves.ui.unknownFallbackFor
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Default provider: fully offline, rule-based, no API key, no network.
 * It never shows provider info for greetings — only for ABOUT_ASSISTANT.
 */
class LocalRuleBasedProvider : AiProvider {
    override val id: String = ID
    override val displayName: String = "Jarves লোকাল অ্যাসিস্ট্যান্ট"
    override val description: String =
        "অফলাইন নিয়ম-ভিত্তিক সহকারী — কোনো API কী বা ইন্টারনেট ছাড়াই চলে। " +
            "পরে AiProvider ইন্টারফেস দিয়ে অন্য AI প্রদানকারী যুক্ত করা যাবে।"

    override fun respond(input: String, context: AssistantContext): AssistantResponse {
        val cmd = CommandParser.parse(input)
        return when (cmd.intent) {
            Intent.GREETING_HELLO -> AssistantResponse(CommandParser.HELLO_REPLY)
            Intent.GREETING_HI -> AssistantResponse(CommandParser.HI_REPLY)
            Intent.GREETING_GENERIC -> AssistantResponse("হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?")

            Intent.ABOUT_ASSISTANT -> AssistantResponse(
                "আমি জার্ভিস, আপনার ব্যক্তিগত অ্যান্ড্রয়েড AI সহকারী।\n" +
                    "প্রদানকারী: $displayName\n" +
                    "$description\n" +
                    "আপনার নাম: ${context.memories["নাম"] ?: "জানা নেই"}"
            )

            Intent.HELP -> AssistantResponse(HELP_TEXT)

            Intent.OPEN_APP -> {
                val key = cmd.arg ?: return AssistantResponse(unknownFallbackFor(input))
                val bnName = APP_DISPLAY_NAMES[key] ?: key
                AssistantResponse("ঠিক আছে স্যার, $bnName খুলছি।", AssistantAction.OpenApp(key))
            }
            Intent.OPEN_SETTINGS -> AssistantResponse(
                "ঠিক আছে স্যার, সেটিংস খুলছি।", AssistantAction.OpenSettings
            )
            Intent.OPEN_CAMERA -> AssistantResponse(
                "ঠিক আছে স্যার, ক্যামেরা খুলছি।", AssistantAction.OpenCamera()
            )

            Intent.REMEMBER -> {
                val key = cmd.arg ?: return AssistantResponse(unknownFallbackFor(input))
                val value = cmd.arg2 ?: ""
                AssistantResponse("মনে রাখলাম স্যার — ${keyDisplay(key)}: $value।")
            }
            Intent.EDIT_MEMORY -> {
                val key = cmd.arg ?: return AssistantResponse(unknownFallbackFor(input))
                AssistantResponse("ঠিক আছে স্যার, ${keyDisplay(key)} এখন ${cmd.arg2} হিসেবে আপডেট করলাম।")
            }
            Intent.DELETE_MEMORY -> {
                val key = cmd.arg?.let { CommandParser.normalizeMemoryKey(it) }
                if (key.isNullOrBlank()) {
                    AssistantResponse("কোন মেমোরিটি মুছতে চান স্যার? যেমন: আমার নাম ভুলে যাও।")
                } else if (context.memories.containsKey(key)) {
                    AssistantResponse("ঠিক আছে স্যার, ${keyDisplay(key)}-এর তথ্যটা মুছে দিলাম।")
                } else {
                    AssistantResponse("স্যার, ${keyDisplay(key)} সম্পর্কে আমার কাছে কিছু সংরক্ষিত নেই।")
                }
            }
            Intent.LIST_MEMORIES -> {
                if (context.memories.isEmpty()) {
                    AssistantResponse("স্যার, এখনো কোনো তথ্য সংরক্ষিত নেই। যেমন বলুন: আমার নাম অয়ন।")
                } else {
                    val lines = context.memories.entries.joinToString("\n") {
                        "• ${keyDisplay(it.key)}: ${it.value}"
                    }
                    AssistantResponse("আপনার সংরক্ষিত তথ্য:\n$lines")
                }
            }
            Intent.RECALL_MEMORY -> {
                val key = cmd.arg?.let { CommandParser.normalizeMemoryKey(it) }
                    ?: return AssistantResponse(unknownFallbackFor(input))
                val value = context.memories[key]
                if (value != null) {
                    val sentence = when (key) {
                        "নাম" -> "আপনার নাম $value।"
                        "বাবার নাম" -> "আপনার বাবার নাম $value।"
                        "মায়ের নাম" -> "আপনার মায়ের নাম $value।"
                        else -> "আপনার ${keyDisplay(key)} হলো $value।"
                    }
                    AssistantResponse(sentence)
                } else {
                    AssistantResponse("দুঃখিত স্যার, ${keyDisplay(key)} সম্পর্কে আমার কাছে কিছু সংরক্ষিত নেই।")
                }
            }

            Intent.CREATE_NOTE -> {
                val text = cmd.arg ?: ""
                AssistantResponse("নোটটা লিখে রাখলাম স্যার: \"$text\"")
            }
            Intent.READ_NOTES -> {
                if (context.notes.isEmpty()) {
                    AssistantResponse("স্যার, এখনো কোনো নোট নেই।")
                } else {
                    val lines = context.notes.mapIndexed { i, n -> "${i + 1}. ${n.text}" }
                        .joinToString("\n")
                    AssistantResponse("আপনার নোটগুলো:\n$lines")
                }
            }
            Intent.DELETE_NOTE -> {
                val idx = cmd.arg?.toIntOrNull()
                if (idx == null) {
                    AssistantResponse("কোন নম্বরের নোট মুছতে চান স্যার? যেমন: নোট মুছে দাও ১।")
                } else if (idx in 1..context.notes.size) {
                    AssistantResponse("ঠিক আছে স্যার, ${idx} নম্বর নোটটা মুছে দিলাম।")
                } else {
                    AssistantResponse("স্যার, ${idx} নম্বর কোনো নোট নেই।")
                }
            }

            Intent.CREATE_REMINDER -> {
                val text = cmd.arg ?: ""
                val minutes = cmd.arg2?.toIntOrNull()
                val whenText = if (minutes != null) "$minutes মিনিট পর" else "নির্ধারিত সময়ে"
                AssistantResponse("রিমাইন্ডার সেট করলাম স্যার — \"$text\" ($whenText)।")
            }
            Intent.LIST_REMINDERS -> {
                if (context.reminders.isEmpty()) {
                    AssistantResponse("স্যার, এখনো কোনো রিমাইন্ডার নেই।")
                } else {
                    val lines = context.reminders.mapIndexed { i, r -> "${i + 1}. ${r.text}" }
                        .joinToString("\n")
                    AssistantResponse("আপনার রিমাইন্ডারগুলো:\n$lines")
                }
            }
            Intent.DELETE_REMINDER -> {
                val idx = cmd.arg?.toIntOrNull()
                if (idx == null) {
                    AssistantResponse("কোন নম্বরের রিমাইন্ডার মুছতে চান স্যার?")
                } else if (idx in 1..context.reminders.size) {
                    AssistantResponse("ঠিক আছে স্যার, ${idx} নম্বর রিমাইন্ডারটা মুছে দিলাম।")
                } else {
                    AssistantResponse("স্যার, ${idx} নম্বর কোনো রিমাইন্ডার নেই।")
                }
            }

            Intent.BATTERY -> {
                val pct = context.batteryPercent
                if (pct != null) AssistantResponse("স্যার, ব্যাটারি এখন $pct% আছে।")
                else AssistantResponse("দুঃখিত স্যার, ব্যাটারির তথ্য এখন পাচ্ছি না।")
            }
            Intent.FLASHLIGHT_ON -> AssistantResponse(
                "ঠিক আছে স্যার, ফ্ল্যাশলাইট চালু করছি।", AssistantAction.SetFlashlight(true)
            )
            Intent.FLASHLIGHT_OFF -> AssistantResponse(
                "ঠিক আছে স্যার, ফ্ল্যাশলাইট বন্ধ করছি।", AssistantAction.SetFlashlight(false)
            )

            Intent.TIME -> {
                val t = context.now.format(DateTimeFormatter.ofPattern("h:mm a", Locale("bn")))
                AssistantResponse("স্যার, এখন সময় $t।")
            }
            Intent.DATE -> {
                val d = context.now.format(
                    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("bn"))
                )
                AssistantResponse("স্যার, আজ $d।")
            }

            // v2.0.0 — AI tools need Gemini (API key + internet). This
            // offline provider cannot answer them, so it explains in
            // Bangla how to add the key in Settings instead of guessing.
            Intent.ASK_AI, Intent.TRANSLATE, Intent.WRITE, Intent.SUMMARIZE ->
                AssistantResponse(GeminiProvider.NO_GEMINI_KEY_MESSAGE)

            Intent.UNKNOWN -> AssistantResponse(unknownFallbackFor(input))
        }
    }

    private fun keyDisplay(key: String): String = when (key) {
        "নাম" -> "আপনার নাম"
        "বাবার নাম" -> "আপনার বাবার নাম"
        "মায়ের নাম" -> "আপনার মায়ের নাম"
        else -> "আপনার $key"
    }

    companion object {
        const val ID = "local"
        val APP_DISPLAY_NAMES = mapOf(
            "youtube" to "ইউটিউব", "maps" to "মানচিত্র", "camera" to "ক্যামেরা",
            "settings" to "সেটিংস", "calculator" to "ক্যালকুলেটর",
            "chrome" to "ক্রোম", "gmail" to "জিমেইল", "phone" to "ফোন",
            "messages" to "মেসেজ", "gallery" to "গ্যালারি", "clock" to "ঘড়ি"
        )
        const val HELP_TEXT = "স্যার, আমি যা যা করতে পারি:\n" +
            "• অ্যাপ খুলতে বলুন — ইউটিউব খুলুন, মানচিত্র খুলুন, ক্যামেরা খুলুন\n" +
            "• তথ্য মনে রাখতে বলুন — আমার নাম অয়ন\n" +
            "• জিজ্ঞেস করুন — আমার নাম কি? আমার বাবা কে?\n" +
            "• নোট লেখো, নোট দেখাও, রিমাইন্ডার দাও\n" +
            "• ব্যাটারি কত? ফ্ল্যাশলাইট চালু করো\n" +
            "• এখন কটা বাজে? আজকের তারিখ কি?\n" +
            "• AI (Gemini কী থাকলে) — যেকোনো প্রশ্ন করুন, অনুবাদ করো, " +
            "মেসেজ লেখো, সারাংশ করো\n" +
            "• সেটিংস — নাম, ভাষা, কণ্ঠের গতি/জোর, Gemini কী, " +
            "একটানা কথা বলা ও 'হেই জার্ভিস'"
    }
}
