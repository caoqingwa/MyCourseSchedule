package com.example.courseschedule.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courseschedule.ui.navigation.Screen

@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
    screens: List<Screen>,
    modifier: Modifier = Modifier
) {
    val floatAnimSpec = spring<Float>(dampingRatio = 0.85f, stiffness = 400f)
    val colorAnimSpec = spring<androidx.compose.ui.graphics.Color>(dampingRatio = 0.85f, stiffness = 400f)
    val interactionSource = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val currentIndex = screens.indexOfFirst { currentRoute?.startsWith(it.baseRoute) == true }.coerceAtLeast(0)
    val thresholdPx = with(density) { 60.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 12.dp)
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .pointerInput(currentIndex, screens.size) {
                var accumulatedDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDragEnd = { accumulatedDrag = 0f },
                    onDragCancel = { accumulatedDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (kotlin.math.abs(accumulatedDrag) > thresholdPx) {
                            if (accumulatedDrag < 0 && currentIndex < screens.lastIndex) {
                                onNavigate(screens[currentIndex + 1])
                            } else if (accumulatedDrag > 0 && currentIndex > 0) {
                                onNavigate(screens[currentIndex - 1])
                            }
                            accumulatedDrag = 0f
                        }
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            screens.forEach { screen ->
                val selected = currentRoute?.startsWith(screen.baseRoute) == true
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = floatAnimSpec, label = "tabScale"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainer,
                    animationSpec = colorAnimSpec, label = "bg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = colorAnimSpec, label = "text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onNavigate(screen) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (density.fontScale < 1.6f) {
                            Icon(screen.icon, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(screen.title, color = textColor, fontSize = 13.sp, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
