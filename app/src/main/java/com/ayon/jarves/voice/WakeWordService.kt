package com.ayon.jarves.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

/**
 * v2.0.0 — foreground-service STUB for wake-word listening.
 *
 * What it does: shows a persistent "জার্ভিস শুনছে" notification while a
 * continuous-talk session runs, so Android is less likely to kill the
 * listening session while the app is open.
 *
 * Honest limits (also shown in Settings): this is NOT "Hey Google".
 * It cannot wake the phone from sleep, from the lock screen, or after
 * the app is swiped away — Android's SpeechRecognizer only runs while
 * the app is alive and in the foreground, and there is no free offline
 * always-on hotword engine on this phone. If the service is killed,
 * open Jarves again and tap "কথা বলুন". Keeping the mic open uses
 * noticeably more battery.
 *
 * Declared in AndroidManifest with foregroundServiceType="microphone"
 * (API 34 needs FOREGROUND_SERVICE_MICROPHONE for that type).
 */
class WakeWordService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("জার্ভিস শুনছে")
            .setContentText("অ্যাপ খোলা থাকলে 'হেই জার্ভিস' বললে জেগে উঠব।")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
        return START_STICKY
    }

    override fun onDestroy() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "জার্ভিস শুনছে",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "একটানা কথা বলা চালু থাকলে দেখানো হয়"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "jarves_listening"
        const val NOTIFICATION_ID = 1
    }
}
