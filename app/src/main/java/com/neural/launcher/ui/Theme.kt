package com.neural.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val TextPrimary = Color(0xFF1E2638)
val TextSecondary = Color(0xFF5E687E)
val TextMuted = Color(0xFF949EB2)
val AccentBlue = Color(0xFF4A6CF7)
val PillBorder = Color(0xFFDCE4F0)
val meshBackgroundBrush = Brush.verticalGradient(
    0f to Color(0xFFF6F8FC), 0.48f to Color(0xFFEDF2F9), 1f to Color(0xFFE3EAF5),
)
val TabularStyle = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun NeuralTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AccentBlue, onPrimary = Color.White,
            background = Color(0xFFF6F8FC), onBackground = TextPrimary,
            surface = Color.White, onSurface = TextPrimary,
            onSurfaceVariant = TextSecondary, outline = PillBorder,
        ),
        typography = Typography(
            headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
                fontSize = 26.sp, lineHeight = 31.sp, letterSpacing = (-0.5).sp),
            bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 19.sp),
            labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
                fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 1.5.sp),
        ),
        content = content,
    )
}
