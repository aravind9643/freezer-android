package io.aravind9643.freezer.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Knows which apps are showing a notification, so auto-freeze can leave them alone.
 * Android remembers notification access by this class name, so it keeps it.
 */
class FreezerNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() = update()
    override fun onListenerDisconnected() { packages = emptySet() }
    override fun onNotificationPosted(sbn: StatusBarNotification) = update()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = update()

    private fun update() {
        packages = try {
            activeNotifications.orEmpty().map { it.packageName }.toSet()
        } catch (_: SecurityException) {
            emptySet() // Access was just taken away.
        }
    }

    companion object {
        @Volatile private var packages = emptySet<String>()

        fun hasNotifications(packageName: String) = packageName in packages
    }
}
