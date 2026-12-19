package com.ayon.jarves.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.ayon.jarves.ai.AiProviderRegistry
import com.ayon.jarves.ai.AssistantAction
import com.ayon.jarves.ai.AssistantContext
import com.ayon.jarves.ai.AssistantResponse
import com.ayon.jarves.ai.GeminiProvider
import com.ayon.jarves.ai.LocalRuleBasedProvider
import com.ayon.jarves.device.DeviceActions
import com.ayon.jarves.memory.MemoryStore
import com.ayon.jarves.memory.SharedPrefsMemoryStore
import com.ayon.jarves.notes.NoteStore
import com.ayon.jarves.notes.SharedPrefsNoteStore
import com.ayon.jarves.reminders.ReminderScheduler
import com.ayon.jarves.reminders.ReminderStore
import com.ayon.jarves.reminders.SharedPrefsReminderStore
import com.ayon.jarves.settings.JarvesSettings
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(val text: String, val isUser: Boolean, val isError: Boolean = false)

/**
 * Orchestrates: parse -> mutate stores -> provider reply -> device action.
 * The provider itself never touches Android APIs, so its replies are
 * deterministic and unit-testable; the ViewModel performs the side effects
 * (open app, flashlight, schedule reminder) the provider requested.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    val memoryStore: MemoryStore = SharedPrefsMemoryStore(application)
    val noteStore: NoteStore = SharedPrefsNoteStore(application)
    val reminderStore: ReminderStore = SharedPrefsReminderStore(application)
    val deviceActions = DeviceActions(application)
    private val scheduler = ReminderScheduler(application)

    /** v2.0.0 — user settings (name, language, TTS, Gemini key, ...). */
    val settings = JarvesSettings(application)

    /** v2.0.0 — Gemini provider, or null when no API key is set. */
    private var geminiProvider: GeminiProvider? = null

    init {
        refreshGeminiProvider()
    }

    /**
     * Re-read the Gemini key from Settings (call from MainActivity.onResume
     * so a key saved in Settings takes effect without restarting the app).
     */
    fun refreshGeminiProvider() {
        val key = settings.geminiApiKey
        geminiProvider = if (key.isBlank()) {
            null
        } else {
            GeminiProvider(key).also { AiProviderRegistry.register(it) }
        }
    }

    fun isGeminiConfigured(): Boolean = geminiProvider != null

    private val _messages = MutableLiveData<List<ChatMessage>>(
        listOf(ChatMessage(greetingMessage(), isUser = false))
    )
    val messages: LiveData<List<ChatMessage>> = _messages

    private val _speaking = MutableLiveData<String?>(null)
    /** Text the Activity should speak with TTS (null = nothing). */
    val speaking: LiveData<String?> = _speaking

    private val _listening = MutableLiveData(false)
    val listening: LiveData<Boolean> = _listening

    fun setListening(value: Boolean) { _listening.postValue(value) }

    fun showError(message: String) {
        addMessage(ChatMessage(message, isUser = false, isError = true))
        _speaking.postValue(message)
    }

    /** Main entry point for typed AND voice input. */
    fun handleInput(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return
        addMessage(ChatMessage(input, isUser = true))

        val cmd = CommandParser.parse(input)

        // --- Mutate stores BEFORE asking the provider, so its reply
        //     reflects the new state (and so recall works immediately). ---
        when (cmd.intent) {
            Intent.REMEMBER -> {
                val key = cmd.arg?.let { CommandParser.normalizeMemoryKey(it) } ?: ""
                val value = cmd.arg2 ?: ""
                if (key.isNotEmpty() && value.isNotEmpty()) memoryStore.put(key, value)
            }
            Intent.EDIT_MEMORY -> {
                val key = cmd.arg?.let { CommandParser.normalizeMemoryKey(it) } ?: ""
                val value = cmd.arg2 ?: ""
                if (key.isNotEmpty() && value.isNotEmpty()) memoryStore.put(key, value)
            }
            Intent.DELETE_MEMORY -> {
                val key = cmd.arg?.let { CommandParser.normalizeMemoryKey(it) } ?: ""
                if (key.isNotEmpty()) memoryStore.remove(key)
            }
            Intent.CREATE_NOTE -> {
                cmd.arg?.takeIf { it.isNotBlank() }?.let { noteStore.add(it) }
            }
            Intent.DELETE_NOTE -> {
                cmd.arg?.toIntOrNull()?.let { noteStore.deleteByIndex(it) }
            }
            Intent.CREATE_REMINDER -> {
                val minutes = cmd.arg2?.toIntOrNull() ?: 10
                val text = cmd.arg ?: ""
                if (text.isNotBlank()) {
                    val reminder = reminderStore.add(
                        text, System.currentTimeMillis() + minutes * 60_000L
                    )
                    scheduler.schedule(reminder)
                }
            }
            Intent.DELETE_REMINDER -> {
                val idx = cmd.arg?.toIntOrNull()
                if (idx != null) {
                    val target = reminderStore.getAll().getOrNull(idx - 1)
                    if (target != null) {
                        scheduler.cancel(target.id)
                        reminderStore.deleteByIndex(idx)
                    }
                }
            }
            else -> Unit
        }

        val context = AssistantContext(
            memories = memoryStore.getAll(),
            notes = noteStore.getAll(),
            reminders = reminderStore.getAll(),
            batteryPercent = deviceActions.batteryPercent(),
            isFlashlightOn = deviceActions.isFlashlightOn(),
            now = LocalDateTime.now()
        )

        // --- v2.0.0: AI tools go to Gemini (background thread — network
        //     is never allowed on the main thread). With no key, the
        //     offline provider answers in Bangla how to add one. ---
        val gemini = geminiProvider
        val isAiTask = cmd.intent == Intent.ASK_AI ||
            cmd.intent == Intent.TRANSLATE ||
            cmd.intent == Intent.WRITE ||
            cmd.intent == Intent.SUMMARIZE
        if (isAiTask || (cmd.intent == Intent.UNKNOWN && gemini != null)) {
            if (gemini == null) {
                deliverResponse(LocalRuleBasedProvider().respond(input, context))
            } else {
                addMessage(ChatMessage(THINKING_TEXT, isUser = false))
                viewModelScope.launch(Dispatchers.IO) {
                    val response = gemini.respond(input, context)
                    withContext(Dispatchers.Main) {
                        replaceThinkingMessage(response.text)
                        _speaking.postValue(response.text)
                    }
                }
            }
            return
        }

        var response = AiProviderRegistry.active().respond(input, context)
        // v2.0.0: when Gemini is configured, say so on explicit "তুমি কে?".
        if (cmd.intent == Intent.ABOUT_ASSISTANT && gemini != null) {
            response = response.copy(
                text = response.text + "\n\nইন্টারনেট AI (Gemini) চালু আছে — " +
                    "সাধারণ প্রশ্ন, অনুবাদ, লেখা ও সারাংশের জন্য Gemini ব্যবহার করি।"
            )
        }
        deliverResponse(response)
    }

    /** Add the assistant reply to the chat, speak it, run its action. */
    private fun deliverResponse(response: AssistantResponse) {
        addMessage(ChatMessage(response.text, isUser = false))
        _speaking.postValue(response.text)

        // --- Execute the device action the provider requested. ---
        when (val action = response.action) {
            is AssistantAction.OpenApp -> {
                if (!deviceActions.openApp(action.appKey)) {
                    showError("দুঃখিত স্যার, অ্যাপটি খুলতে পারিনি।")
                }
            }
            AssistantAction.OpenSettings -> deviceActions.openSettings()
            is AssistantAction.OpenCamera -> deviceActions.openCamera()
            is AssistantAction.SetFlashlight -> {
                if (!deviceActions.setFlashlight(action.on)) {
                    showError("দুঃখিত স্যার, ফ্ল্যাশলাইট চালু করতে পারিনি।")
                }
            }
            else -> Unit
        }
    }

    private fun replaceThinkingMessage(text: String) {
        val current = _messages.value.orEmpty().toMutableList()
        val lastIdx = current.lastIndex
        if (lastIdx >= 0 && current[lastIdx].text == THINKING_TEXT && !current[lastIdx].isUser) {
            current[lastIdx] = ChatMessage(text, isUser = false)
            _messages.value = current
        } else {
            addMessage(ChatMessage(text, isUser = false))
        }
    }

    private fun addMessage(message: ChatMessage) {
        val current = _messages.value.orEmpty()
        _messages.postValue(current + message)
    }

    fun greetingMessage(): String =
        "হ্যালো স্যার, আমি জার্ভিস। আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?"

    companion object {
        const val THINKING_TEXT = "একটু ভাবছি স্যার…"
    }
}
