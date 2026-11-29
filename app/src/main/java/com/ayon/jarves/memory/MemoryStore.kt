package com.ayon.jarves.memory

import android.content.Context
import android.content.SharedPreferences

data class MemoryEntry(val key: String, val value: String)

/** Storage contract — the app uses SharedPreferences on-device, and
 *  unit tests use the in-memory implementation. */
interface MemoryStore {
    fun getAll(): Map<String, String>
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String): Boolean
    fun clear()
}

/** Pure in-memory store (used by unit tests and as a fallback). */
class InMemoryMemoryStore(
    seed: Map<String, String> = defaultSeed()
) : MemoryStore {
    private val map = LinkedHashMap(seed)
    override fun getAll(): Map<String, String> = LinkedHashMap(map)
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun remove(key: String): Boolean = map.remove(key) != null
    override fun clear() = map.clear()

    companion object {
        /** Seeded defaults — Ayon already stated these, so recall works
         *  out of the box. The user can edit or delete them in the app. */
        fun defaultSeed(): Map<String, String> = mapOf(
            "নাম" to "অয়ন",
            "বাবার নাম" to "আরিফ খান"
        )
    }
}

/** SharedPreferences-backed store for the real app. */
class SharedPrefsMemoryStore(context: Context) : MemoryStore {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    init {
        // First run: seed the two facts Ayon already stated.
        if (!prefs.getBoolean(KEY_SEEDED, false)) {
            prefs.edit().apply {
                InMemoryMemoryStore.defaultSeed().forEach { (k, v) -> putString(k, v) }
                putBoolean(KEY_SEEDED, true)
            }.apply()
        }
    }

    override fun getAll(): Map<String, String> =
        prefs.all.filterValues { it is String }
            .mapValues { it.value as String }
            .filterKeys { it != KEY_SEEDED }

    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String): Boolean {
        if (!prefs.contains(key)) return false
        prefs.edit().remove(key).apply()
        return true
    }

    override fun clear() {
        prefs.edit().clear().putBoolean(KEY_SEEDED, true).apply()
    }

    companion object {
        const val PREFS = "jarves_memories"
        const val KEY_SEEDED = "__seeded__"
    }
}
