package com.neural.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neural.launcher.data.InstalledApp

@Composable
fun PremiumGlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(modifier
        .shadow(12.dp, shape, ambientColor = Color(0x1A2F3954), spotColor = Color(0x142F3954))
        .clip(shape).background(Color.White)
        .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White, Color(0xFFD5DFEC)))), shape),
        content = content)
}

@Composable
fun ActionPill(label: String, icon: ImageVector? = null, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.shadow(3.dp, CircleShape, ambientColor = Color(0x102F3954), spotColor = Color(0x102F3954))
        .clip(CircleShape).background(Color.White).border(1.dp, PillBorder, CircleShape)
        .clickable(role = Role.Button, onClick = onClick).heightIn(min = 40.dp)
        .padding(horizontal = 13.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, null, Modifier.size(15.dp), tint = AccentBlue)
        Text(label, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun IconBadge(icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(app: InstalledApp, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).combinedClickable(role = Role.Button,
        onClickLabel = "Open ${app.label}", onLongClickLabel = "App info for ${app.label}",
        onClick = onClick, onLongClick = onLongClick).padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(54.dp).shadow(4.dp, RoundedCornerShape(18.dp),
            ambientColor = Color(0x102F3954), spotColor = Color(0x102F3954))
            .clip(RoundedCornerShape(18.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            if (app.icon != null) Image(app.icon, null, Modifier.size(42.dp))
            else Icon(Icons.Outlined.Android, null, Modifier.size(32.dp), tint = AccentBlue)
            if (app.isWorkProfile) Icon(Icons.Outlined.WorkOutline, "Work profile", Modifier.align(Alignment.BottomEnd)
                .size(17.dp).background(Color.White, CircleShape).padding(2.dp), tint = TextSecondary)
        }
        Text(app.label, color = TextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
