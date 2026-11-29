package com.ayon.jarves.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-schedules pending reminders after a device reboot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val store = SharedPrefsReminderStore(context)
        val scheduler = ReminderScheduler(context)
        val now = System.currentTimeMillis()
        store.getAll().filter { it.triggerAtMillis > now }.forEach { scheduler.schedule(it) }
    }
}
