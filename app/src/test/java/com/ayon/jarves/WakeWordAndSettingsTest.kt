package com.ayon.jarves

import com.ayon.jarves.settings.JarvesSettingsDefaults
import com.ayon.jarves.voice.WakeWordHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordTest {

    @Test fun detectsEnglishAndBengaliWakePhrases() {
        assertTrue(WakeWordHelper.containsWakeWord("Hey Jarvis, open YouTube"))
        assertTrue(WakeWordHelper.containsWakeWord("hey jarves"))
        assertTrue(WakeWordHelper.containsWakeWord("হেই জার্ভিস, ইউটিউব খোলো"))
        assertTrue(WakeWordHelper.containsWakeWord("হে জার্ভিস"))
        assertFalse(WakeWordHelper.containsWakeWord("ইউটিউব খোলো"))
        assertFalse(WakeWordHelper.containsWakeWord("হ্যালো"))
    }

    @Test fun stripsWakeWordLeavingTheCommand() {
        assertEquals("ইউটিউব খোলো", WakeWordHelper.stripWakeWord("হেই জার্ভিস, ইউটিউব খোলো"))
        assertEquals("open youtube", WakeWordHelper.stripWakeWord("Hey Jarvis open youtube"))
        assertEquals("", WakeWordHelper.stripWakeWord("হেই জার্ভিস"))
        assertEquals("ইউটিউব খোলো", WakeWordHelper.stripWakeWord("ইউটিউব খোলো"))
    }
}

class SettingsDefaultsTest {

    @Test fun defaultsMatchWhatAyonAskedFor() {
        // Seeded names Ayon already stated; Bangla first; loud speech
        // (Ayon said even maximum volume was hard to hear); continuous
        // voice and wake word OFF by default (battery + privacy).
        assertEquals("অয়ন", JarvesSettingsDefaults.USER_NAME)
        assertEquals("আরিফ খান", JarvesSettingsDefaults.FATHER_NAME)
        assertEquals("bn", JarvesSettingsDefaults.LANGUAGE)
        assertEquals(1.0f, JarvesSettingsDefaults.TTS_RATE, 0.001f)
        assertEquals(1.0f, JarvesSettingsDefaults.TTS_PITCH, 0.001f)
        assertTrue(JarvesSettingsDefaults.TTS_LOUD)
        assertFalse(JarvesSettingsDefaults.CONTINUOUS_VOICE)
        assertFalse(JarvesSettingsDefaults.WAKE_WORD)
        assertEquals("", JarvesSettingsDefaults.GEMINI_API_KEY)
    }

    @Test fun ttsRateAndPitchRangesAreSane() {
        assertTrue(JarvesSettingsDefaults.TTS_RATE in 0.5f..2.0f)
        assertTrue(JarvesSettingsDefaults.TTS_PITCH in 0.5f..2.0f)
    }
}
