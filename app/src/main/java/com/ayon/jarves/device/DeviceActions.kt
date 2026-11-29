package com.ayon.jarves.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.Settings

/** All phone-side actions: battery, flashlight, opening apps. */
class DeviceActions(private val context: Context) {

    /** App key -> explicit package name(s), in preference order. */
    val appPackages: Map<String, List<String>> = mapOf(
        "youtube" to listOf("com.google.android.youtube"),
        "maps" to listOf("com.google.android.apps.maps"),
        "chrome" to listOf("com.android.chrome"),
        "gmail" to listOf("com.google.android.gm"),
        "phone" to listOf("com.google.android.dialer", "com.android.dialer"),
        "messages" to listOf("com.google.android.apps.messaging", "com.android.mms"),
        "gallery" to listOf("com.google.android.apps.photos", "com.android.gallery3d"),
        "clock" to listOf("com.google.android.deskclock", "com.android.deskclock"),
        "calculator" to listOf(
            "com.google.android.calculator", "com.android.calculator2",
            "com.sec.android.app.popupcalculator"
        )
    )

    /** Fallback web / generic intents when a package is not installed. */
    private val appFallbacks: Map<String, Intent> = mapOf(
        "youtube" to Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")),
        "maps" to Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com")),
        "chrome" to Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
        "gmail" to Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.google.com")),
        "calculator" to Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=calculator"))
    )

    /** Battery percentage via BatteryManager, null if unavailable. */
    fun batteryPercent(): Int? {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return null
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (pct in 0..100) pct else null
    }

    private var flashlightOn = false
    fun isFlashlightOn(): Boolean = flashlightOn

    /** Toggle torch mode. Returns true on success. */
    fun setFlashlight(on: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(cameraId, on)
            flashlightOn = on
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Open an app by key. Explicit package intent first, then fallback. */
    fun openApp(appKey: String): Boolean {
        val pm = context.packageManager
        for (pkg in appPackages[appKey].orEmpty()) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return try { context.startActivity(launch); true } catch (e: Exception) { false }
            }
        }
        val fallback = appFallbacks[appKey] ?: return false
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { context.startActivity(fallback); true } catch (e: Exception) { false }
    }

    fun openSettings(): Boolean {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try { context.startActivity(intent); true } catch (e: Exception) { false }
    }

    fun openCamera(): Boolean {
        val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try { context.startActivity(intent); true } catch (e: Exception) { false }
    }

    fun isAppInstalled(appKey: String): Boolean {
        val pm = context.packageManager
        return appPackages[appKey].orEmpty().any { pkg ->
            try { pm.getPackageInfo(pkg, 0); true } catch (e: PackageManager.NameNotFoundException) { false }
        }
    }
}
