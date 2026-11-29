package com.ayon.jarves

import com.ayon.jarves.memory.InMemoryMemoryStore
import com.ayon.jarves.notes.InMemoryNoteStore
import com.ayon.jarves.reminders.InMemoryReminderStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryNoteReminderTest {

    @Test fun seededMemoriesWorkOutOfTheBox() {
        val store = InMemoryMemoryStore()
        assertEquals("অয়ন", store.get("নাম"))
        assertEquals("আরিফ খান", store.get("বাবার নাম"))
    }

    @Test fun memoryEditAndDelete() {
        val store = InMemoryMemoryStore()
        store.put("নাম", "রাহাত")
        assertEquals("রাহাত", store.get("নাম"))
        assertTrue(store.remove("নাম"))
        assertNull(store.get("নাম"))
        assertFalse(store.remove("নাম")) // already gone
        store.put("পছন্দের খাবার", "বিরিয়ানি")
        // Seeded 2, edited নাম (still 2), removed নাম (1), added 1 more = 2.
        assertEquals(2, store.getAll().size)
    }

    @Test fun notesCreateReadDelete() {
        val store = InMemoryNoteStore()
        store.add("বাজারে যেতে হবে")
        store.add("মায়ের জন্মদিনের উপহার কিনতে হবে")
        assertEquals(2, store.getAll().size)
        assertEquals("বাজারে যেতে হবে", store.getAll()[0].text)
        assertTrue(store.deleteByIndex(1))
        assertEquals(1, store.getAll().size)
        assertFalse(store.deleteByIndex(5))
        assertFalse(store.deleteById(999L))
    }

    @Test fun remindersCreateListDelete() {
        val store = InMemoryReminderStore()
        val now = System.currentTimeMillis()
        store.add("ওষুধ খাও", now + 30 * 60_000L)
        store.add("মিটিং", now + 60 * 60_000L)
        assertEquals(2, store.getAll().size)
        assertTrue(store.getAll()[0].triggerAtMillis > now)
        assertTrue(store.deleteByIndex(2))
        assertEquals(1, store.getAll().size)
        store.clear()
        assertTrue(store.getAll().isEmpty())
    }

    @Test fun reminderMinutesParsing() {
        // Bengali digits are converted to ASCII by the parser, so "৩০" = 30.
        assertEquals(30, com.ayon.jarves.ui.CommandParser.parseMinutesFromNow("৩০ মিনিট পর"))
        assertEquals(45, com.ayon.jarves.ui.CommandParser.parseMinutesFromNow("45 minutes"))
        assertEquals(120, com.ayon.jarves.ui.CommandParser.parseMinutesFromNow("২ ঘণ্টা"))
        assertEquals(null, com.ayon.jarves.ui.CommandParser.parseMinutesFromNow("পরে মনে করিয়ে দাও"))
    }

    @Test fun bengaliDigitNoteDelete() {
        val cmd = com.ayon.jarves.ui.CommandParser.parse("নোট মুছে দাও ২")
        assertEquals(com.ayon.jarves.ui.Intent.DELETE_NOTE, cmd.intent)
        assertEquals("2", cmd.arg)
    }
}
