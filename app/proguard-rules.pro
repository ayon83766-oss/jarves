# Jarves — Play Store release (R8 / ProGuard) rules.
# Keep the components Android instantiates from the manifest, and the
# public AiProvider API so a future provider can be plugged in without
# its methods being stripped or renamed.

-keep class com.ayon.jarves.reminders.ReminderReceiver { *; }
-keep class com.ayon.jarves.reminders.BootReceiver { *; }
-keep class com.ayon.jarves.MainActivity { *; }

# Modular AI layer: keep the provider interface + registry public API.
-keep interface com.ayon.jarves.ai.AiProvider { *; }
-keep class com.ayon.jarves.ai.AiProviderRegistry { *; }
-keep class com.ayon.jarves.ai.LocalRuleBasedProvider { *; }

# Data classes serialised to JSON in SharedPreferences.
-keep class com.ayon.jarves.notes.Note { *; }
-keep class com.ayon.jarves.reminders.Reminder { *; }
-keep class com.ayon.jarves.memory.MemoryEntry { *; }
