package com.neural.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThinkingOrb(onTap: () -> Unit, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "Orb breathing")
    val breath by transition.animateFloat(0.96f, 1.04f,
        infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "Orb scale")
    val glow by transition.animateFloat(0.30f, 0.60f,
        infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "Orb glow")
    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    Canvas(modifier.size(44.dp).semantics { contentDescription = "Assistant orb. Tap for voice assistant. Hold for ChatGPT." }
        .combinedClickable(role = Role.Button, onClickLabel = "Ask voice assistant", onLongClickLabel = "Open ChatGPT",
            onClick = {
                if (!pulse.isRunning) scope.launch {
                    pulse.animateTo(1f, tween(160))
                    pulse.animateTo(0f, tween(240))
                    onTap()
                }
            }, onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress()
            }).graphicsLayer { scaleX = breath; scaleY = breath }) {
        val radius = size.minDimension * 0.43f
        val centerPoint = center
        drawCircle(Brush.radialGradient(listOf(Color(0xFF818CF8).copy(alpha = glow + pulse.value * 0.22f), Color.Transparent),
            centerPoint, size.minDimension * 0.60f), size.minDimension * 0.60f)
        drawCircle(Brush.sweepGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFF472B6),
            Color(0xFF818CF8), Color(0xFF38BDF8)), centerPoint), radius)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFBCEFFF), Color(0xFF38BDF8).copy(alpha = 0.65f), Color.Transparent),
            Offset(size.width * 0.32f, size.height * 0.30f), radius * 1.25f), radius)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFBBFE0).copy(alpha = 0.85f), Color.Transparent),
            Offset(size.width * 0.70f, size.height * 0.71f), radius), radius)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.10f), Color.Transparent),
            Offset(size.width * 0.35f, size.height * 0.27f), radius * 0.65f), radius)
        drawCircle(Color.White.copy(alpha = pulse.value * 0.65f), radius)
    }
}
