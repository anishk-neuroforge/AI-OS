package com.neural.launcher.platform

import android.app.Activity
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import com.neural.launcher.data.InstalledApp

class LauncherActions(private val context: Context) {
    private fun start(intent: Intent): Boolean = runCatching {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun unavailable() { Toast.makeText(context, "No compatible app is available", Toast.LENGTH_SHORT).show() }

    fun launch(app: InstalledApp): Boolean {
        val launched = runCatching {
            requireNotNull(context.getSystemService(LauncherApps::class.java)).startMainActivity(app.component, app.user, null, null)
            true
        }.getOrDefault(false)
        if (!launched) Toast.makeText(context, "This app is unavailable. Try refreshing the drawer.", Toast.LENGTH_SHORT).show()
        return launched
    }

    fun appInfo(app: InstalledApp) {
        // LauncherApps preserves the correct work-profile identity.
        val opened = runCatching {
            requireNotNull(context.getSystemService(LauncherApps::class.java)).startAppDetailsActivity(app.component, app.user, null, null)
            true
        }.getOrDefault(false)
        if (!opened && !start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")))) unavailable()
    }

    fun assistant(query: String = "") {
        val voice = Intent(Intent.ACTION_VOICE_COMMAND)
        val assist = Intent(Intent.ACTION_ASSIST).putExtra(Intent.EXTRA_TEXT, query)
        val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "How can I help?")
        val handled = if (query.isBlank()) start(voice) || start(assist) || start(speech)
            else start(assist) || start(voice) || start(speech)
        if (!handled) unavailable()
    }

    fun chatGpt() {
        val intent = runCatching { context.packageManager.getLaunchIntentForPackage("com.openai.chatgpt") }.getOrNull()
        if (intent != null && start(intent)) return
        if (!start(Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com")))) unavailable()
    }

    fun showAlarms() {
        if (!start(Intent(AlarmClock.ACTION_SHOW_ALARMS)) && !start(Intent(AlarmClock.ACTION_SET_ALARM))) unavailable()
    }

    fun setAlarm() { if (!start(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_SKIP_UI, false))) unavailable() }

    fun notificationSettings() {
        if (!start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) unavailable()
    }

    fun calendar(eventId: Long? = null) {
        val uri = eventId?.let { ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, it) }
            ?: Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}")
        if (!start(Intent(Intent.ACTION_VIEW, uri))) unavailable()
    }

    fun makeDefault() {
        if (Build.VERSION.SDK_INT >= 29) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                if (runCatching { start(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)) }.getOrDefault(false)) return
            }
        }
        if (!start(Intent(Settings.ACTION_HOME_SETTINGS))) unavailable()
    }

    fun appSettings() {
        if (!start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))) unavailable()
    }
}
