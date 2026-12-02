package com.neural.launcher.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.neural.launcher.data.InstalledApp
import com.neural.launcher.data.LauncherViewModel
import com.neural.launcher.domain.greetingForHour
import com.neural.launcher.domain.matchesAppQuery
import com.neural.launcher.domain.suggestedPackages
import com.neural.launcher.platform.LauncherActions
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

@Composable
fun NeuralHome(model: LauncherViewModel) {
    val context = LocalContext.current
    val actions = remember(context) { LauncherActions(context) }
    val apps by model.apps.collectAsStateWithLifecycle()
    val loading by model.loading.collectAsStateWithLifecycle()
    val appError by model.appError.collectAsStateWithLifecycle()
    val battery by model.battery.collectAsStateWithLifecycle()
    val now by model.clock.collectAsStateWithLifecycle()
    val state by model.context.collectAsStateWithLifecycle()
    val notification by model.notification.collectAsStateWithLifecycle()
    val homeRequest by model.homeRequests.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    val activity = context as? android.app.Activity
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permanentlyDenied = !granted && activity?.shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR) == false
        model.refreshContext()
    }
    val grantCalendar: () -> Unit = {
        if (permanentlyDenied) actions.appSettings() else permission.launch(Manifest.permission.READ_CALENDAR)
    }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = { focus.clearFocus(); keyboard?.hide(); drawerOpen = true }
    val launchApp: (InstalledApp) -> Unit = {
        if (actions.launch(it)) { query = ""; focus.clearFocus(); keyboard?.hide() }
    }
    val hour = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
    val suggested = remember(apps, hour) {
        val unique = apps.distinctBy { it.packageName }
        val priority = suggestedPackages(hour)
        unique.sortedWith(compareBy<InstalledApp> { priority.indexOf(it.packageName).let { index -> if (index < 0) Int.MAX_VALUE else index } }
            .thenBy { it.label }).take(4)
    }
    val matches = remember(apps, query) { if (query.isBlank()) emptyList() else apps.filter { matchesAppQuery(it.label, it.packageName, query) } }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, model) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) { model.refreshContext(); delay(60_000) }
        }
    }
    LaunchedEffect(homeRequest) {
        if (homeRequest > 0) {
            drawerOpen = false; query = ""; focus.clearFocus(); keyboard?.hide(); listState.animateScrollToItem(0)
        }
    }
    BackHandler(enabled = !drawerOpen) {
        if (query.isNotEmpty()) query = ""
        focus.clearFocus(); keyboard?.hide()
        scope.launch { listState.animateScrollToItem(0) }
    }
    var dockHeight by remember { mutableIntStateOf(150) }
    val density = LocalDensity.current
    val bottomSpace = with(density) { dockHeight.toDp() } + 14.dp
    val swipeThreshold = with(density) { 72.dp.toPx() }
    val gestureGutter = with(density) { 20.dp.toPx() }
    val headerBottom = WindowInsets.statusBars.getTop(density) + with(density) { 96.dp.toPx() }
    // Paint first: system-bar insets belong to content, never to this full-screen background.
    Box(modifier = Modifier.fillMaxSize().background(meshBackgroundBrush).testTag("home")
        .pointerInput(swipeThreshold, dockHeight, headerBottom) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val aboveDock = down.position.y < size.height - dockHeight
                val onBackground = down.position.x < gestureGutter || down.position.x > size.width - gestureGutter ||
                    down.position.y < headerBottom || down.position.y > size.height - dockHeight - gestureGutter
                if (aboveDock && onBackground) {
                    var distance = 0f
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (kotlin.math.abs(change.position.x - down.position.x) > swipeThreshold) break
                        distance += change.positionChange().y
                        if (distance < -swipeThreshold) { change.consume(); openDrawer(); break }
                    }
                }
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFDCE7F9).copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.55f, size.height * 0.10f), radius = size.width * 0.95f),
                radius = size.width * 0.95f, center = Offset(size.width * 0.55f, size.height * 0.10f))
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(greetingForHour(hour), style = MaterialTheme.typography.headlineMedium, color = TextPrimary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Your day at a glance", fontSize = 13.sp, color = TextSecondary)
                    }
                    IconButton(onClick = openDrawer, modifier = Modifier.size(40.dp).shadow(4.dp, CircleShape,
                        ambientColor = Color(0x102F3954), spotColor = Color(0x102F3954))
                        .background(Color.White.copy(alpha = 0.85f), CircleShape).border(1.dp, Color.White, CircleShape)
                        .testTag("openDrawer")) { Icon(Icons.Outlined.Apps, "Open all apps", Modifier.size(20.dp), tint = TextPrimary) }
                }
            }
            item(key = "suggested") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("SUGGESTED APPS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (suggested.isEmpty()) {
                        Text(if (loading) "Gathering your apps…" else "Open All Apps to refresh your apps", color = TextSecondary, fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 18.dp))
                    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggested.forEach { app -> AppTile(app, { launchApp(app) }, { actions.appInfo(app) }, Modifier.weight(1f)) }
                        repeat(4 - suggested.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            item(key = "metrics") { MetricsRow(battery, now) }
            item(key = "calendar") { CalendarCard(state.calendar, grantCalendar, actions) }
            item(key = "notifications") { NotificationCard(state.notificationAccess, notification, actions) }
            item(key = "alarm") { AlarmCard(state.nextAlarm, actions) }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { dockHeight = it.height }
            .imePadding().navigationBarsPadding().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (query.isBlank()) {
                    item { ActionPill("Ask Assistant", Icons.Outlined.AutoAwesome, { actions.assistant() }) }
                    item { ActionPill("Open ChatGPT", Icons.Outlined.OpenInNew, actions::chatGpt) }
                    item { ActionPill("Set Alarm", Icons.Outlined.Alarm, actions::setAlarm) }
                    item { ActionPill("All Apps", Icons.Outlined.Apps, openDrawer) }
                } else if (matches.isEmpty()) {
                    item { ActionPill("Ask about “${query.take(24)}”", Icons.Outlined.AutoAwesome, { actions.assistant(query) }) }
                } else items(matches, key = { it.key }) { app ->
                    ActionPill(app.label, onClick = { launchApp(app) })
                }
            }
            Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(60.dp)
                .shadow(18.dp, CircleShape, ambientColor = Color(0x262F3954), spotColor = Color(0x1A2F3954))
                .clip(CircleShape).background(Color.White).border(1.dp, Color.White, CircleShape).padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(query, { query = it }, Modifier.weight(1f).testTag("homeSearch"), singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(AccentBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (matches.isNotEmpty()) launchApp(matches.first()) else if (query.isNotBlank()) actions.assistant(query)
                    }), decorationBox = { inner ->
                        Box { if (query.isEmpty()) Text("Search apps or ask AI...", fontSize = 14.sp, color = TextMuted, maxLines = 1); inner() }
                    })
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Close, "Clear search", Modifier.size(17.dp), tint = TextMuted)
                }
                ThinkingOrb(onTap = { actions.assistant() }, onLongPress = actions::chatGpt)
            }
        }
    }
    if (drawerOpen) AppDrawer(apps, loading, appError, state.isDefaultHome, actions, model::reloadApps) { drawerOpen = false }
}
