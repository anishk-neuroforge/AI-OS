package com.neural.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neural.launcher.data.InstalledApp
import com.neural.launcher.domain.matchesAppQuery
import com.neural.launcher.platform.LauncherActions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawer(apps: List<InstalledApp>, loading: Boolean, error: Boolean, isDefault: Boolean,
    actions: LauncherActions, onRefresh: () -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) { apps.filter { matchesAppQuery(it.label, it.packageName, query) } }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet,
        containerColor = Color(0xFFF7F9FC), contentColor = TextPrimary,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.94f).imePadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your apps", fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                    Text("${apps.size} apps · long press for app info", fontSize = 12.sp, color = TextSecondary)
                }
                IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Refresh apps", tint = TextSecondary) }
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Close app drawer", tint = TextSecondary) }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Search installed apps...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = TextMuted) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear app search") } },
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                    unfocusedBorderColor = PillBorder, focusedBorderColor = AccentBlue))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isDefault) ActionPill("Set as home", Icons.Outlined.Home, actions::makeDefault)
                ActionPill("App settings", Icons.Outlined.Settings, actions::appSettings)
            }
            Spacer(Modifier.height(14.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (loading && apps.isEmpty()) item(span = { GridItemSpan(4) }) {
                    Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp), color = AccentBlue, strokeWidth = 2.dp)
                    }
                }
                if (!loading && filtered.isEmpty()) item(span = { GridItemSpan(4) }) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (error) "Apps couldn’t be loaded" else "No matching apps", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text(if (error) "Tap refresh to try again." else "Try another name.", fontSize = 13.sp, color = TextSecondary)
                    }
                }
                items(filtered, key = { it.key }, contentType = { "app" }) { app ->
                    AppTile(app, onClick = { if (actions.launch(app)) onDismiss() }, onLongClick = { actions.appInfo(app) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
