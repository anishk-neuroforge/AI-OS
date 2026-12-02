package com.neural.launcher.data

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Stores only titles in memory; never persists or transmits notification contents. */
class LauncherNotificationListener : NotificationListenerService() {
    companion object {
        private val current = MutableStateFlow<NotificationContext?>(null)
        val latest = current.asStateFlow()
    }

    private val active = mutableMapOf<String, NotificationContext>()

    override fun onListenerConnected() {
        active.clear()
        runCatching { activeNotifications.orEmpty().forEach(::put) }
        publish()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let(::put)
        publish()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.key?.let(active::remove)
        publish()
    }

    override fun onListenerDisconnected() {
        active.clear()
        current.value = null
    }

    override fun onDestroy() {
        active.clear()
        current.value = null
        super.onDestroy()
    }

    private fun put(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val title = sbn.notification.extras.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()?.trim()?.take(160).orEmpty()
        if (title.isBlank()) return
        val label = runCatching {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getApplicationInfo(sbn.packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(sbn.packageName, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName)
        active[sbn.key] = NotificationContext(sbn.key, label, title, sbn.postTime)
    }

    private fun publish() { current.value = active.values.maxByOrNull { it.timestamp } }
}
