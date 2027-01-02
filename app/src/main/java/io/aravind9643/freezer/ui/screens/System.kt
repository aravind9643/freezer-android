package io.aravind9643.freezer.ui.screens

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/** Some phones ship without some settings screens. */
internal fun Context.tryStart(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        if (intent.action != Settings.ACTION_SETTINGS) tryStart(Intent(Settings.ACTION_SETTINGS))
    }
}

internal fun Context.canReadNotifications() =
    packageName in NotificationManagerCompat.getEnabledListenerPackages(this)

@Suppress("DEPRECATION") // The replacement needs Android 10.
internal fun Context.canReadUsage() = getSystemService(AppOpsManager::class.java)
    .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED

internal fun Context.batteryUnrestricted() =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
