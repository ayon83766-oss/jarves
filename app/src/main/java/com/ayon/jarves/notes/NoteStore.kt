package com.ayon.jarves.notes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Note(val id: Long, val text: String, val createdAt: Long)

interface NoteStore {
    fun getAll(): List<Note>
    fun add(text: String): Note
    fun deleteByIndex(index1Based: Int): Boolean
    fun deleteById(id: Long): Boolean
    fun clear()
}

class InMemoryNoteStore : NoteStore {
    private val notes = mutableListOf<Note>()
    private var nextId = 1L
    override fun getAll(): List<Note> = notes.toList()
    override fun add(text: String): Note {
        val n = Note(nextId++, text, System.currentTimeMillis())
        notes.add(n)
        return n
    }

    override fun deleteByIndex(index1Based: Int): Boolean {
        if (index1Based !in 1..notes.size) return false
        notes.removeAt(index1Based - 1)
        return true
    }

    override fun deleteById(id: Long): Boolean = notes.removeIf { it.id == id }
    override fun clear() = notes.clear()
}

class SharedPrefsNoteStore(context: Context) : NoteStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(): MutableList<Note> {
        val out = mutableListOf<Note>()
        val arr = JSONArray(prefs.getString(KEY_NOTES, "[]") ?: "[]")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(Note(o.getLong("id"), o.getString("text"), o.getLong("createdAt")))
        }
        return out
    }

    private fun save(list: List<Note>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("text", it.text).put("createdAt", it.createdAt))
        }
        prefs.edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    override fun getAll(): List<Note> = load()
    override fun add(text: String): Note {
        val list = load()
        val id = (list.maxOfOrNull { it.id } ?: 0L) + 1
        val n = Note(id, text, System.currentTimeMillis())
        list.add(n)
        save(list)
        return n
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
        const val PREFS = "jarves_notes"
        const val KEY_NOTES = "notes_json"
    }
}
