package com.neural.launcher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neural.launcher.data.BatteryState
import com.neural.launcher.data.CalendarState
import com.neural.launcher.data.NotificationContext
import com.neural.launcher.platform.LauncherActions
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MetricsRow(battery: BatteryState, now: Long) {
    val context = LocalContext.current
    val local = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val clock = local.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a", Locale.getDefault()))
    val date = local.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        PremiumGlassCard(Modifier.weight(1f).heightIn(min = 156.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("BATTERY", color = TextMuted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val inset = stroke / 2
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(Color(0xFFE6ECF5), -90f, 360f, false,
                            androidx.compose.ui.geometry.Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                        drawArc(AccentBlue, -90f, (battery.percent ?: 0) * 3.6f, false,
                            androidx.compose.ui.geometry.Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    Text(battery.percent?.let { "$it%" } ?: "—", color = TextPrimary, fontSize = 15.sp,
                        fontWeight = FontWeight.Bold, style = TabularStyle)
                }
                Spacer(Modifier.height(10.dp))
                Text(when { battery.full -> "Fully charged"; battery.charging -> "Charging"; battery.percent == null -> "Checking battery"; else -> "Discharging" },
                    color = TextSecondary, fontSize = 11.sp, maxLines = 1)
            }
        }
        PremiumGlassCard(Modifier.weight(1f).heightIn(min = 156.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
                val compact = maxWidth < 130.dp
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LOCAL TIME", color = TextMuted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(17.dp))
                    Text(clock, color = TextPrimary, fontSize = if (compact) 22.sp else 26.sp,
                        fontWeight = FontWeight.Bold, style = TabularStyle, maxLines = 1, letterSpacing = (-0.5).sp)
                    Spacer(Modifier.height(13.dp))
                    Text(date, color = TextSecondary, fontSize = 13.sp, style = TabularStyle, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun CalendarCard(state: CalendarState, onGrant: () -> Unit, actions: LauncherActions) {
    PremiumGlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { if (state.granted) actions.calendar(state.event?.id) else onGrant() }
            .padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(Icons.Outlined.CalendarToday, AccentBlue)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (state.granted) "NEXT UP" else "YOUR CALENDAR", fontSize = 10.sp, letterSpacing = 1.sp, color = TextMuted)
                Text(when { !state.granted -> "Make room for your day"; state.failed -> "Calendar unavailable";
                    state.event != null -> state.event.title; else -> "A little breathing room" },
                    color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(when { !state.granted -> "Connect your next event"; state.failed -> "Tap to open your calendar";
                    state.event != null -> eventTime(state.event.begin, state.event.allDay); else -> "No events in the next 30 days" },
                    color = TextSecondary, fontSize = 12.sp, style = TabularStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!state.granted) ActionPill("Grant", onClick = onGrant)
        }
    }
}

@Composable
private fun eventTime(begin: Long, allDay: Boolean): String {
    val context = LocalContext.current
    val zone = if (allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val pattern = if (allDay) "EEE, d MMM · 'All day'" else if (DateFormat.is24HourFormat(context)) "EEE, d MMM · HH:mm" else "EEE, d MMM · h:mm a"
    return Instant.ofEpochMilli(begin).atZone(zone).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

@Composable
fun NotificationCard(enabled: Boolean, notification: NotificationContext?, actions: LauncherActions) {
    PremiumGlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = actions::notificationSettings).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(Icons.Outlined.NotificationsNone, Color(0xFF9A77CC))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (enabled && notification != null) notification.appName.uppercase(Locale.getDefault()) else "LIVE CONTEXT",
                    fontSize = 10.sp, letterSpacing = 1.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (!enabled) "Stay gently in the loop" else notification?.title ?: "You’re all caught up",
                    color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (!enabled) "Tap to enable notification access" else if (notification == null) "New notifications appear here" else "Most recent notification · tap to manage",
                    color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun AlarmCard(nextAlarm: Long?, actions: LauncherActions) {
    val context = LocalContext.current
    val alarm = nextAlarm?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "EEE, HH:mm" else "EEE, h:mm a", Locale.getDefault())) }
    PremiumGlassCard(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
            val compact = maxWidth < 340.dp
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBadge(Icons.Outlined.Alarm, Color(0xFFD59A55))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("NEXT ALARM", fontSize = 10.sp, letterSpacing = 1.sp, color = TextMuted)
                        Text(alarm ?: "No alarm set", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold,
                            style = TabularStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!compact) AlarmButtons(actions)
                }
                if (compact) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { AlarmButtons(actions) }
            }
        }
    }
}

@Composable
private fun AlarmButtons(actions: LauncherActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ActionPill("Edit", onClick = actions::showAlarms)
        ActionPill("Alarm", Icons.Outlined.Add, actions::setAlarm)
    }
}
