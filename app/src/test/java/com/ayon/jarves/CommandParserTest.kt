package com.ayon.jarves

import com.ayon.jarves.ui.CommandParser
import com.ayon.jarves.ui.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    @Test fun helloExact() {
        assertEquals(Intent.GREETING_HELLO, CommandParser.parse("হ্যালো").intent)
        assertEquals(Intent.GREETING_HELLO, CommandParser.parse("হ্যালো।").intent)
        assertEquals(Intent.GREETING_HELLO, CommandParser.parse("hello").intent)
    }

    @Test fun hiExact() {
        assertEquals(Intent.GREETING_HI, CommandParser.parse("হাই").intent)
        assertEquals(Intent.GREETING_HI, CommandParser.parse("hi").intent)
    }

    @Test fun openYouTubeBengaliAndEnglish() {
        val bn = CommandParser.parse("ইউটিউব খুলুন")
        assertEquals(Intent.OPEN_APP, bn.intent)
        assertEquals("youtube", bn.arg)
        val en = CommandParser.parse("open YouTube")
        assertEquals(Intent.OPEN_APP, en.intent)
        assertEquals("youtube", en.arg)
    }

    @Test fun openMapsCameraSettingsCalculator() {
        assertEquals("maps", CommandParser.parse("মানচিত্র খুলুন").arg)
        assertEquals(Intent.OPEN_CAMERA, CommandParser.parse("ক্যামেরা খুলুন").intent)
        assertEquals(Intent.OPEN_SETTINGS, CommandParser.parse("সেটিংস খুলুন").intent)
        assertEquals("calculator", CommandParser.parse("ক্যালকুলেটর খুলুন").arg)
        assertEquals("calculator", CommandParser.parse("open calculator").arg)
    }

    @Test fun rememberNameAndFather() {
        val name = CommandParser.parse("আমার নাম অয়ন")
        assertEquals(Intent.REMEMBER, name.intent)
        assertEquals("নাম", name.arg)
        assertEquals("অয়ন", name.arg2)

        val father = CommandParser.parse("আমার বাবার নাম আরিফ খান")
        assertEquals(Intent.REMEMBER, father.intent)
        assertEquals("বাবার নাম", father.arg)
        assertEquals("আরিফ খান", father.arg2)
    }

    @Test fun recallNameAndFather() {
        val name = CommandParser.parse("আমার নাম কি?")
        assertEquals(Intent.RECALL_MEMORY, name.intent)
        assertEquals("নাম", CommandParser.normalizeMemoryKey(name.arg ?: ""))

        val father = CommandParser.parse("আমার বাবা কে?")
        assertEquals(Intent.RECALL_MEMORY, father.intent)
        assertEquals("বাবার নাম", CommandParser.normalizeMemoryKey(father.arg ?: ""))
    }

    @Test fun editAndDeleteMemory() {
        val edit = CommandParser.parse("আমার নাম বদলে রাহাত করো")
        assertEquals(Intent.EDIT_MEMORY, edit.intent)
        assertEquals("নাম", edit.arg)
        assertEquals("রাহাত", edit.arg2)

        val del = CommandParser.parse("আমার নাম ভুলে যাও")
        assertEquals(Intent.DELETE_MEMORY, del.intent)
    }

    @Test fun notesAndReminders() {
        val note = CommandParser.parse("নোট লেখো আগামীকাল বাজারে যেতে হবে")
        assertEquals(Intent.CREATE_NOTE, note.intent)
        assertTrue(note.arg!!.contains("বাজারে"))

        assertEquals(Intent.READ_NOTES, CommandParser.parse("নোটগুলো দেখাও").intent)
        assertEquals(Intent.DELETE_NOTE, CommandParser.parse("নোট মুছে দাও 1").intent)

        val rem = CommandParser.parse("রিমাইন্ডার দাও ওষুধ খেতে হবে ৩০ মিনিট পর")
        assertEquals(Intent.CREATE_REMINDER, rem.intent)
        assertEquals(Intent.LIST_REMINDERS, CommandParser.parse("রিমাইন্ডারগুলো দেখাও").intent)
        assertEquals(Intent.DELETE_REMINDER, CommandParser.parse("রিমাইন্ডার মুছে দাও 1").intent)
    }

    @Test fun batteryFlashlightTimeDate() {
        assertEquals(Intent.BATTERY, CommandParser.parse("ব্যাটারি কত?").intent)
        assertEquals(Intent.FLASHLIGHT_ON, CommandParser.parse("ফ্ল্যাশলাইট চালু করো").intent)
        assertEquals(Intent.FLASHLIGHT_OFF, CommandParser.parse("ফ্ল্যাশলাইট বন্ধ করো").intent)
        assertEquals(Intent.TIME, CommandParser.parse("এখন কটা বাজে?").intent)
        assertEquals(Intent.DATE, CommandParser.parse("আজকের তারিখ কি?").intent)
    }

    @Test fun unknownFallbackIsVaried() {
        // Different unknown inputs must not all collapse to one canned line.
        val replies = listOf("আবোল তাবোল কথা", "xyzqwe", "আমি আজ বাগানে গেলাম")
            .map { com.ayon.jarves.ui.unknownFallbackFor(it) }.toSet()
        assertTrue(replies.size > 1)
        // Same input -> same reply (deterministic).
        assertEquals(
            com.ayon.jarves.ui.unknownFallbackFor("xyzqwe"),
            com.ayon.jarves.ui.unknownFallbackFor("xyzqwe")
        )
        assertNotEquals(
            com.ayon.jarves.ui.unknownFallbackFor("xyzqwe"),
            CommandParser.HELLO_REPLY
        )
    }

    @Test fun openCameraWithOpenKorAndForMe() {
        // From Ayon's 2026-12-04 on-phone test: "আমার জন্য ক্যামেরা ওপেন কর"
        // was stored as a bogus memory (জন্য: ক্যামেরা ওপেন কর) instead of
        // opening the camera, because the remember rule ran first and the
        // open-app check only knew খুলুন/খোলো/open.
        assertEquals(Intent.OPEN_CAMERA, CommandParser.parse("ক্যামেরা ওপেন কর").intent)
        assertEquals(Intent.OPEN_CAMERA, CommandParser.parse("ক্যামেরা ওপেন করো").intent)
        assertEquals(
            Intent.OPEN_CAMERA,
            CommandParser.parse("আমার জন্য ক্যামেরা ওপেন কর").intent
        )
        val yt = CommandParser.parse("আমার জন্য ইউটিউব ওপেন কর")
        assertEquals(Intent.OPEN_APP, yt.intent)
        assertEquals("youtube", yt.arg)
        assertEquals("youtube", CommandParser.parse("ইউটিউব ওপেন করো").arg)
    }

    @Test fun openAppWithKholoInformal() {
        // From Ayon's 2026-12-04 on-phone test (1.0.1): "ইউটিউব খোলো" was
        // stored as a bogus memory instead of opening YouTube, while
        // "ইউটিউব খুলুন" worked. The 1.0.2 parser must treat খোলো like খুলুন.
        assertEquals(Intent.OPEN_APP, CommandParser.parse("ইউটিউব খোলো").intent)
        assertEquals("youtube", CommandParser.parse("ইউটিউব খোলো").arg)
        assertEquals(Intent.OPEN_CAMERA, CommandParser.parse("ক্যামেরা খোলো").intent)
        assertEquals("maps", CommandParser.parse("মানচিত্র খোলো").arg)
        assertEquals("calculator", CommandParser.parse("ক্যালকুলেটর খোলো").arg)
        assertEquals(Intent.OPEN_SETTINGS, CommandParser.parse("সেটিংস খোলো").intent)
        val forMe = CommandParser.parse("আমার জন্য ইউটিউব খোলো")
        assertEquals(Intent.OPEN_APP, forMe.intent)
        assertEquals("youtube", forMe.arg)
    }

    @Test fun aboutMeListsMemoriesInsteadOfRemembering() {
        // From the same test: "আমার সম্পর্কে কি কি তথ্য জানো তুমি" was
        // stored as a bogus memory (সম্পর্কে: কি কি তথ্য জানো তুমি).
        assertEquals(
            Intent.LIST_MEMORIES,
            CommandParser.parse("আমার সম্পর্কে কি কি তথ্য জানো তুমি").intent
        )
        // And the real remember phrases still work.
        val name = CommandParser.parse("আমার নাম অয়ন")
        assertEquals(Intent.REMEMBER, name.intent)
        assertEquals("নাম", name.arg)
    }

    @Test fun helpAndAbout() {
        assertEquals(Intent.HELP, CommandParser.parse("সাহায্য").intent)
        assertEquals(Intent.ABOUT_ASSISTANT, CommandParser.parse("তুমি কে?").intent)
    }

    @Test fun aiIntentsTranslateWriteSummarizeAsk() {
        // v2.0.0 — AI tools via Gemini.
        val tr = CommandParser.parse("এটা ইংরেজিতে অনুবাদ করো")
        assertEquals(Intent.TRANSLATE, tr.intent)
        assertEquals("en", tr.arg2)
        assertTrue(tr.arg!!.contains("এটা"))
        assertTrue(!tr.arg!!.contains("অনুবাদ"))

        val trBn = CommandParser.parse("translate this to Bangla")
        assertEquals(Intent.TRANSLATE, trBn.intent)
        assertEquals("bn", trBn.arg2)

        val wr = CommandParser.parse("আমাকে একটা মেসেজ লেখো")
        assertEquals(Intent.WRITE, wr.intent)
        assertTrue(wr.arg!!.contains("মেসেজ"))

        val story = CommandParser.parse("একটা গল্প লিখে দাও")
        assertEquals(Intent.WRITE, story.intent)

        val sum = CommandParser.parse("এটার সারাংশ করো")
        assertEquals(Intent.SUMMARIZE, sum.intent)
        assertEquals("এটার", sum.arg)

        val ask = CommandParser.parse("বাংলাদেশের রাজধানী কোথায়?")
        assertEquals(Intent.ASK_AI, ask.intent)
        val askEn = CommandParser.parse("why is the sky blue?")
        assertEquals(Intent.ASK_AI, askEn.intent)
        val askWord = CommandParser.parse("কেন আকাশ নীল")
        assertEquals(Intent.ASK_AI, askWord.intent)

        // Local intents still win over the question-word catch-all:
        // recall, time and date were already handled above.
        assertEquals(Intent.RECALL_MEMORY, CommandParser.parse("আমার নাম কি?").intent)
        assertEquals(Intent.TIME, CommandParser.parse("এখন কটা বাজে?").intent)
        // And notes still win over "লেখো".
        assertEquals(Intent.CREATE_NOTE, CommandParser.parse("নোট লেখো বাজারে যেতে হবে").intent)
        // Plain statements stay UNKNOWN (no "?", no question word).
        assertEquals(Intent.UNKNOWN, CommandParser.parse("আবোল তাবোল কথা").intent)
    }
}
