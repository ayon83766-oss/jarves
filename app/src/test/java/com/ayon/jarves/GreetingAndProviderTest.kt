package com.ayon.jarves

import com.ayon.jarves.ai.AssistantContext
import com.ayon.jarves.ai.LocalRuleBasedProvider
import com.ayon.jarves.ui.CommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class GreetingAndProviderTest {

    private val provider = LocalRuleBasedProvider()
    private fun ctx(memories: Map<String, String> = mapOf("নাম" to "অয়ন", "বাবার নাম" to "আরিফ খান")) =
        AssistantContext(memories = memories, now = LocalDateTime.of(2026, 11, 28, 18, 30))

    @Test fun helloReplyIsExact() {
        assertEquals(
            "হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?",
            provider.respond("হ্যালো", ctx()).text
        )
    }

    @Test fun hiReplyIsExact() {
        assertEquals("হাই স্যার।", provider.respond("হাই", ctx()).text)
    }

    @Test fun greetingsDoNotShowProviderInfo() {
        val reply = provider.respond("হ্যালো", ctx()).text
        assertFalse(reply.contains("প্রদানকারী"))
        assertFalse(reply.contains("LocalRuleBased"))
        assertFalse(reply.contains("API"))
    }

    @Test fun recallNameAndFatherFromSeededMemories() {
        assertEquals("আপনার নাম অয়ন।", provider.respond("আমার নাম কি?", ctx()).text)
        assertEquals("আপনার বাবার নাম আরিফ খান।", provider.respond("আমার বাবা কে?", ctx()).text)
    }

    @Test fun recallMissingMemoryIsHonest() {
        val reply = provider.respond("আমার মায়ের নাম কি?", ctx()).text
        assertTrue(reply.contains("সংরক্ষিত নেই"))
    }

    @Test fun aboutAssistantShowsProviderInfoOnlyWhenAsked() {
        val reply = provider.respond("তুমি কে?", ctx()).text
        assertTrue(reply.contains("জার্ভিস"))
        assertTrue(reply.contains("প্রদানকারী"))
    }

    @Test fun batteryReplyUsesContext() {
        val reply = provider.respond(
            "ব্যাটারি কত?", ctx().copy(batteryPercent = 87)
        ).text
        assertTrue(reply.contains("87%"))
    }

    @Test fun openAppReturnsAction() {
        val res = provider.respond("ইউটিউব খুলুন", ctx())
        assertTrue(res.action is com.ayon.jarves.ai.AssistantAction.OpenApp)
        assertTrue(res.text.contains("ইউটিউব"))
    }

    @Test fun unknownInputsDoNotAllGetSameReply() {
        val a = provider.respond("আবোল তাবোল", ctx()).text
        val b = provider.respond("কেমন আছো তুমি আজ", ctx()).text
        val c = provider.respond("xyzqwe", ctx()).text
        assertTrue(setOf(a, b, c).size > 1)
    }

    @Test fun parserConstantsMatchSpec() {
        assertEquals(
            "হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?",
            CommandParser.HELLO_REPLY
        )
        assertEquals("হাই স্যার।", CommandParser.HI_REPLY)
    }
}
