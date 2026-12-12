package com.example.dynamicisland

import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Receives notifications the user has explicitly granted this app access to
 * (Settings &gt; Notifications &gt; Special app access &gt; Notification access).
 * Nothing is read without that grant.
 *
 * The [enabled] flag is gated by the user's feature switch.
 */
class NotificationListener : NotificationListenerService() {
    var enabled: Boolean = true
        private set

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!enabled) return
        val pkg = sbn.packageName
        val extras = sbn.notification?.extras
        val title = extras?.getString("android.title") ?: ""
        val content = extras?.getString("android.text") ?: extras?.getString("android.infoText") ?: ""
        EventManager.get().publish(IslandEvent.notification(
            title, content, iconFor(pkg), mapOf("package" to pkg)))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        EventManager.get().dismissCategory(IslandEvent.Category.NOTIFICATION)
    }

    private fun iconFor(pkg: String): Int {
        return try {
            val info = applicationContext.packageManager.getApplicationInfo(pkg, 0)
            if (info.icon != 0) info.icon else R.drawable.ic_notification
        } catch (_: PackageManager.NameNotFoundException) {
            R.drawable.ic_notification
        }
    }
}
