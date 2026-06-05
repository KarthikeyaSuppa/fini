package com.fini.presentation.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fini.presentation.theme.GlassSurface
import com.fini.presentation.theme.FiniGold
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun FloatingDockNavBar(
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = BottomTab.entries
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val iconSizePx = with(density) { 22.dp.toPx() }
    val scope = rememberCoroutineScope()

    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    var dockTouchX by remember { mutableFloatStateOf(-1f) }
    var dockActive by remember { mutableStateOf(false) }

    // One Animatable per tab — stable order (enum.entries is fixed)
    val scaleAnimatables = remember { tabs.map { Animatable(1f) } }

    // Update scales whenever touch position changes
    LaunchedEffect(dockTouchX, dockActive) {
        tabs.forEachIndexed { index, _ ->
            val target = if (dockActive && containerWidthPx > 0f && dockTouchX >= 0f) {
                val slotWidth = containerWidthPx / tabs.size
                val iconCenter = slotWidth * (index + 0.5f)
                dockIconScale(iconCenter, dockTouchX, slotWidth * 1.6f)
            } else 1f
            scope.launch {
                scaleAnimatables[index].animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
            cornerRadius = 32.dp,
            bgAlphaDark = 0.66f,
        ) {}

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 10.dp, vertical = 0.dp)
                .onGloballyPositioned { containerWidthPx = it.size.width.toFloat() }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            dockActive = true
                            dockTouchX = offset.x
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            dockTouchX = change.position.x
                        },
                        onDragEnd = {
                            if (dockActive && containerWidthPx > 0f) {
                                val idx = ((dockTouchX / containerWidthPx) * tabs.size)
                                    .toInt()
                                    .coerceIn(0, tabs.size - 1)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tabs[idx])
                            }
                            dockActive = false
                            dockTouchX = -1f
                        },
                        onDragCancel = {
                            dockActive = false
                            dockTouchX = -1f
                        },
                    )
                },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val scale by scaleAnimatables[index].asState()
                val yOffset = -(scale - 1f) * iconSizePx * 0.55f
                val isFloating = dockActive && scale > 1.15f

                DockIconItem(
                    tab = tab,
                    scale = scale,
                    yOffset = yOffset,
                    isFloating = isFloating,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DockIconItem(
    tab: BottomTab,
    scale: Float,
    yOffset: Float,
    isFloating: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, label) = tabIconAndLabel(tab)
    val tint = if (isFloating) FiniGold
               else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationY = yOffset
                },
        ) {
            Box(
                modifier = Modifier
                    .size(if (isFloating) 40.dp else 36.dp)
                    .background(
                        color = if (isFloating) FiniGold.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun tabIconAndLabel(tab: BottomTab): Pair<ImageVector, String> = when (tab) {
    BottomTab.CategoriesAndAdd -> Icons.Default.AddCard to "Add"
    BottomTab.Budget -> Icons.Default.AccountBalance to "Budget"
    BottomTab.Analytics -> Icons.Default.BarChart to "Analytics"
    BottomTab.Settings -> Icons.Default.Settings to "Settings"
}

private fun dockIconScale(iconCenterX: Float, touchX: Float, range: Float): Float {
    val dist = abs(iconCenterX - touchX)
    return if (dist < range) {
        val t = 1f - dist / range
        1f + 0.5f * t * t   // max 1.5× at dead center (tasteful, avoids clipping)
    } else 1f
}
