package com.ayon.jarves.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ayon.jarves.ai.AiProviderRegistry
import com.ayon.jarves.ai.AssistantAction
import com.ayon.jarves.ai.AssistantContext
import com.ayon.jarves.device.DeviceActions
import com.ayon.jarves.memory.MemoryStore
import com.ayon.jarves.memory.SharedPrefsMemoryStore
import com.ayon.jarves.notes.NoteStore
import com.ayon.jarves.notes.SharedPrefsNoteStore
import com.ayon.jarves.reminders.ReminderScheduler
import com.ayon.jarves.reminders.ReminderStore
import com.ayon.jarves.reminders.SharedPrefsReminderStore
import java.time.LocalDateTime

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
        val response = AiProviderRegistry.active().respond(input, context)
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

    private fun addMessage(message: ChatMessage) {
        val current = _messages.value.orEmpty()
        _messages.postValue(current + message)
    }

    fun greetingMessage(): String =
        "হ্যালো স্যার, আমি জার্ভিস। আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?"
}
