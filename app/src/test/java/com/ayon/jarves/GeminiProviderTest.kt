package com.ayon.jarves

import com.ayon.jarves.ai.AssistantContext
import com.ayon.jarves.ai.GeminiProvider
import com.ayon.jarves.ui.CommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiProviderTest {

    private fun ctx() = AssistantContext(memories = mapOf("নাম" to "অয়ন"))

    @Test fun noKeyFallsBackWithBanglaGuidance() {
        val provider = GeminiProvider(apiKey = "")
        val reply = provider.respond("বাংলাদেশের রাজধানী কোথায়?", ctx()).text
        assertEquals(GeminiProvider.NO_GEMINI_KEY_MESSAGE, reply)
        assertTrue(reply.contains("aistudio.google.com/apikey"))
        assertTrue(reply.contains("সেটিংস"))
    }

    @Test fun noKeyTranslateWriteSummarizeAlsoGuided() {
        val provider = GeminiProvider(apiKey = "   ")
        assertTrue(provider.respond("এটা ইংরেজিতে অনুবাদ করো", ctx()).text
            .contains("API কী"))
        assertTrue(provider.respond("আমাকে একটা মেসেজ লেখো", ctx()).text
            .contains("API কী"))
        assertTrue(provider.respond("এটার সারাংশ করো", ctx()).text
            .contains("API কী"))
    }

    @Test fun localIntentsStillWorkWithNoKey() {
        // GeminiProvider delegates non-AI intents to the offline provider.
        val provider = GeminiProvider(apiKey = "")
        assertEquals(
            CommandParser.HELLO_REPLY,
            provider.respond("হ্যালো", ctx()).text
        )
        assertEquals("আপনার নাম অয়ন।", provider.respond("আমার নাম কি?", ctx()).text)
    }

    @Test fun buildPromptTranslatePicksTargetLanguage() {
        val toEn = GeminiProvider.buildPrompt(
            CommandParser.parse("এটা ইংরেজিতে অনুবাদ করো"), "এটা ইংরেজিতে অনুবাদ করো"
        )!!
        assertTrue(toEn.contains("English"))
        assertTrue(toEn.contains("এটা"))

        val toBn = GeminiProvider.buildPrompt(
            CommandParser.parse("translate this to Bangla"), "translate this to Bangla"
        )!!
        assertTrue(toBn.contains("Bengali"))

        // No explicit target: Bengali text -> English, English text -> Bengali.
        val autoEn = GeminiProvider.buildPrompt(
            CommandParser.parse("অনুবাদ করো আমি ভালো আছি"), "অনুবাদ করো আমি ভালো আছি"
        )!!
        assertTrue(autoEn.contains("English"))
    }

    @Test fun buildPromptWriteAndSummarize() {
        val write = GeminiProvider.buildPrompt(
            CommandParser.parse("আমাকে একটা মেসেজ লেখো"), "আমাকে একটা মেসেজ লেখো"
        )!!
        assertTrue(write.contains("মেসেজ"))
        val sum = GeminiProvider.buildPrompt(
            CommandParser.parse("এটার সারাংশ করো"), "এটার সারাংশ করো"
        )!!
        assertTrue(sum.contains("Summarize"))
        val ask = GeminiProvider.buildPrompt(
            CommandParser.parse("বাংলাদেশের রাজধানী কোথায়?"), "বাংলাদেশের রাজধানী কোথায়?"
        )!!
        assertTrue(ask.contains("বাংলাদেশের রাজধানী"))
    }

    @Test fun parseResponseJsonExtractsText() {
        val json = """{"candidates":[{"content":{"parts":[{"text":"ঢাকা বাংলাদেশের রাজধানী।"}],
            |"role":"model"},"finishReason":"STOP"}],"usageMetadata":{}}""".trimMargin()
        assertEquals("ঢাকা বাংলাদেশের রাজধানী।", GeminiProvider.parseResponseJson(json))
    }

    @Test fun parseResponseJsonHandlesEscapesAndUnicode() {
        val json = """{"candidates":[{"content":{"parts":[
            |{"text":"Line one\nLine \"two\" — \u09a2\u09be\u0995\u09be"}]}}]}""".trimMargin()
        val text = GeminiProvider.parseResponseJson(json)!!
        assertTrue(text.contains("Line one\nLine \"two\""))
        assertTrue(text.contains("ঢাকা"))
    }

    @Test fun parseResponseJsonReturnsNullWithoutText() {
        assertNull(GeminiProvider.parseResponseJson("""{"candidates":[]}"""))
        assertNull(GeminiProvider.parseResponseJson("""not json at all"""))
    }

    @Test fun extractErrorMessage() {
        val json = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        assertEquals(
            "API key not valid. Please pass a valid API key.",
            GeminiProvider.extractJsonStringField(json, "message")
        )
    }

    @Test fun jsonEscapeRoundTrip() {
        val original = "He said \"hello\"\nNew line \\ backslash \t tab"
        val escaped = GeminiProvider.jsonEscape(original)
        assertTrue(escaped.startsWith("\"") && escaped.endsWith("\""))
        assertFalse(escaped.contains("\n"))
        // The escaped form, read back as a JSON string value, is the original.
        val back = GeminiProvider.extractJsonStringField(
            """{"text":$escaped}""", "text"
        )
        assertEquals(original, back)
    }
}
