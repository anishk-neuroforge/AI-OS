package com.neural.launcher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap

data class InstalledApp(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap?,
    val isWorkProfile: Boolean,
) {
    val packageName: String get() = component.packageName
    val key: String get() = "${component.flattenToString()}:${user.hashCode()}"
}

data class BatteryState(val percent: Int? = null, val charging: Boolean = false, val full: Boolean = false)
data class CalendarEvent(val id: Long, val title: String, val begin: Long, val end: Long, val allDay: Boolean)
data class CalendarState(val granted: Boolean = false, val event: CalendarEvent? = null, val failed: Boolean = false)
data class NotificationContext(val key: String, val appName: String, val title: String, val timestamp: Long)
data class ContextState(
    val calendar: CalendarState = CalendarState(),
    val notificationAccess: Boolean = false,
    val nextAlarm: Long? = null,
    val isDefaultHome: Boolean = false,
)
