package com.ayon.jarves.ai

import com.ayon.jarves.memory.MemoryEntry
import com.ayon.jarves.notes.Note
import com.ayon.jarves.reminders.Reminder
import java.time.LocalDateTime

/**
 * Modular AI layer.
 *
 * No API key is required and no network call is made by the default
 * provider. To plug in a real provider later (e.g. an on-device model or
 * a cloud model), implement [AiProvider] and register it with
 * [AiProviderRegistry] — nothing else in the app needs to change.
 *
 * Provider info is NEVER shown for greetings. It is only revealed when
 * the user explicitly asks about the assistant itself (intent
 * ABOUT_ASSISTANT, see [com.ayon.jarves.ui.CommandParser]).
 */
interface AiProvider {
    /** Short id, e.g. "local". */
    val id: String

    /** Human-readable name shown only on explicit "about assistant" asks. */
    val displayName: String

    /** One-line description shown only on explicit "about assistant" asks. */
    val description: String

    /** Produce a reply for [input] given the current [context]. */
    fun respond(input: String, context: AssistantContext): AssistantResponse
}

/** Everything the provider may need to answer — no Android Context here,
 *  so providers stay unit-testable on the JVM. */
data class AssistantContext(
    val memories: Map<String, String> = emptyMap(),
    val notes: List<Note> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val batteryPercent: Int? = null,
    val isFlashlightOn: Boolean = false,
    val now: LocalDateTime = LocalDateTime.now()
)

/** What the assistant should do after producing [text]. */
sealed class AssistantAction {
    object None : AssistantAction()
    data class OpenApp(val appKey: String) : AssistantAction()
    object OpenSettings : AssistantAction()
    data class OpenCamera(val viaIntent: Boolean = true) : AssistantAction()
    data class SetFlashlight(val on: Boolean) : AssistantAction()
    data class ScheduleReminder(val reminder: Reminder) : AssistantAction()
    data class CancelReminder(val reminderId: Long) : AssistantAction()
    data class ShowError(val message: String) : AssistantAction()
}

data class AssistantResponse(
    val text: String,
    val action: AssistantAction = AssistantAction.None
)

/** Registry — the single place providers are known. */
object AiProviderRegistry {
    private val providers = mutableMapOf<String, AiProvider>()
    var activeProviderId: String = LocalRuleBasedProvider.ID
        private set

    init {
        register(LocalRuleBasedProvider())
    }

    fun register(provider: AiProvider) {
        providers[provider.id] = provider
    }

    fun setActive(id: String): Boolean {
        if (!providers.containsKey(id)) return false
        activeProviderId = id
        return true
    }

    fun active(): AiProvider =
        providers[activeProviderId] ?: providers[LocalRuleBasedProvider.ID]!!

    fun all(): List<AiProvider> = providers.values.toList()
}
