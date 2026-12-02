package com.neural.launcher.data

import android.Manifest
import android.app.AlarmManager
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.provider.CalendarContract
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.TimeUnit

class LauncherRepository(private val context: Context) {
    suspend fun loadApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcher = context.getSystemService(LauncherApps::class.java) ?: return@withContext emptyList()
        val users = context.getSystemService(UserManager::class.java) ?: return@withContext emptyList()
        val iconSize = (48 * context.resources.displayMetrics.density).toInt().coerceIn(48, 192)
        users.userProfiles.flatMap { user ->
            runCatching { launcher.getActivityList(null, user) }.getOrDefault(emptyList()).mapNotNull { info ->
                if (info.componentName.packageName == context.packageName) return@mapNotNull null
                runCatching {
                    InstalledApp(
                        label = info.label.toString(), component = info.componentName, user = user,
                        icon = runCatching { info.getBadgedIcon(context.resources.displayMetrics.densityDpi)
                            .toBitmap(iconSize, iconSize).asImageBitmap() }.getOrNull(),
                        isWorkProfile = user != Process.myUserHandle(),
                    )
                }.getOrNull()
            }
        }.distinctBy { it.key }.sortedWith(compareBy<InstalledApp> { it.label.lowercase(Locale.ROOT) }.thenBy { it.key })
    }

    suspend fun loadContext(): ContextState = withContext(Dispatchers.IO) {
        ContextState(
            calendar = readCalendar(),
            notificationAccess = runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
            }.getOrDefault(false),
            nextAlarm = runCatching { context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime }.getOrNull(),
            isDefaultHome = if (Build.VERSION.SDK_INT >= 29) {
                runCatching { context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true }.getOrDefault(false)
            } else {
                val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                @Suppress("DEPRECATION")
                runCatching { context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName == context.packageName }.getOrDefault(false)
            },
        )
    }

    private fun readCalendar(): CalendarState {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        if (!granted) return CalendarState()
        return runCatching {
            val now = System.currentTimeMillis()
            val horizon = now + TimeUnit.DAYS.toMillis(30)
            var event: CalendarEvent? = null
            // Also include a future event outside the recurrence expansion window.
            context.contentResolver.query(CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events._ID, CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART,
                    CalendarContract.Events.DTEND, CalendarContract.Events.ALL_DAY),
                "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DELETED} = 0 AND " +
                    "${CalendarContract.Events.VISIBLE} = 1 AND " +
                    "(${CalendarContract.Events.STATUS} IS NULL OR ${CalendarContract.Events.STATUS} != ?) AND " +
                    "(${CalendarContract.Events.SELF_ATTENDEE_STATUS} IS NULL OR ${CalendarContract.Events.SELF_ATTENDEE_STATUS} != ?)",
                arrayOf(now.toString(), CalendarContract.Events.STATUS_CANCELED.toString(), CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString()),
                "${CalendarContract.Events.DTSTART} ASC")?.use { cursor ->
                if (cursor.moveToFirst()) event = CalendarEvent(cursor.getLong(0), cursor.getString(1)?.takeIf(String::isNotBlank)
                    ?: "Untitled event", cursor.getLong(2), if (cursor.isNull(3)) cursor.getLong(2) else cursor.getLong(3), cursor.getInt(4) == 1)
            }
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
                ContentUris.appendId(it, now)
                ContentUris.appendId(it, horizon)
            }.build()
            // Instances expands recurring Events, so weekly meetings are included correctly.
            context.contentResolver.query(uri,
                arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Events.TITLE,
                    CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Events.ALL_DAY),
                "${CalendarContract.Instances.END} > ? AND ${CalendarContract.Events.VISIBLE} = 1 AND " +
                    "(${CalendarContract.Events.STATUS} IS NULL OR ${CalendarContract.Events.STATUS} != ?) AND " +
                    "(${CalendarContract.Events.SELF_ATTENDEE_STATUS} IS NULL OR ${CalendarContract.Events.SELF_ATTENDEE_STATUS} != ?)",
                arrayOf(now.toString(), CalendarContract.Events.STATUS_CANCELED.toString(), CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString()),
                "${CalendarContract.Instances.BEGIN} ASC")?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val instance = CalendarEvent(cursor.getLong(0), cursor.getString(1)?.takeIf(String::isNotBlank)
                        ?: "Untitled event", cursor.getLong(2), cursor.getLong(3), cursor.getInt(4) == 1)
                    if (event == null || instance.begin < requireNotNull(event).begin) event = instance
                }
            }
            CalendarState(granted = true, event = event)
        }.getOrElse { CalendarState(granted = true, failed = true) }
    }
}
