package io.aravind9643.freezer.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Brings auto-freeze back after a restart or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            AutoFreezeService.sync(context)
        }
    }
}
