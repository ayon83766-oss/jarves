package com.ayon.jarves.reminders

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Reminder(val id: Long, val text: String, val triggerAtMillis: Long)

interface ReminderStore {
    fun getAll(): List<Reminder>
    fun add(text: String, triggerAtMillis: Long): Reminder
    fun deleteByIndex(index1Based: Int): Boolean
    fun deleteById(id: Long): Boolean
    fun clear()
}

class InMemoryReminderStore : ReminderStore {
    private val list = mutableListOf<Reminder>()
    private var nextId = 1L
    override fun getAll(): List<Reminder> = list.toList()
    override fun add(text: String, triggerAtMillis: Long): Reminder {
        val r = Reminder(nextId++, text, triggerAtMillis)
        list.add(r)
        return r
    }

    override fun deleteByIndex(index1Based: Int): Boolean {
        if (index1Based !in 1..list.size) return false
        list.removeAt(index1Based - 1)
        return true
    }

    override fun deleteById(id: Long): Boolean = list.removeIf { it.id == id }
    override fun clear() = list.clear()
}

class SharedPrefsReminderStore(context: Context) : ReminderStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(): MutableList<Reminder> {
        val out = mutableListOf<Reminder>()
        val arr = JSONArray(prefs.getString(KEY_REMINDERS, "[]") ?: "[]")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(Reminder(o.getLong("id"), o.getString("text"), o.getLong("triggerAtMillis")))
        }
        return out
    }

    private fun save(list: List<Reminder>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("text", it.text)
                    .put("triggerAtMillis", it.triggerAtMillis)
            )
        }
        prefs.edit().putString(KEY_REMINDERS, arr.toString()).apply()
    }

    override fun getAll(): List<Reminder> = load()
    override fun add(text: String, triggerAtMillis: Long): Reminder {
        val list = load()
        val id = (list.maxOfOrNull { it.id } ?: 0L) + 1
        val r = Reminder(id, text, triggerAtMillis)
        list.add(r)
        save(list)
        return r
    }

    override fun deleteByIndex(index1Based: Int): Boolean {
        val list = load()
        if (index1Based !in 1..list.size) return false
        list.removeAt(index1Based - 1)
        save(list)
        return true
    }

    override fun deleteById(id: Long): Boolean {
        val list = load()
        val removed = list.removeIf { it.id == id }
        if (removed) save(list)
        return removed
    }

    override fun clear() = save(emptyList())

    companion object {
        const val PREFS = "jarves_reminders"
        const val KEY_REMINDERS = "reminders_json"
    }
}
