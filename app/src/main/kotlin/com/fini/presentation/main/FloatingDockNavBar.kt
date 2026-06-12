package com.fini.presentation.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.fini.presentation.theme.FiniGreenAccent
import com.fini.presentation.theme.FiniGreenSoft
import com.fini.presentation.theme.FiniSpringBouncy
import com.fini.presentation.theme.FiniSpringSnappy
import com.fini.presentation.theme.GlassSurface
import com.fini.presentation.theme.LocalIsDark
import kotlinx.coroutines.launch
import kotlin.math.abs

private val DockBg = Color(0xFF0A1320)
private val InactiveIcon = Color.White.copy(alpha = 0.78f)

/** Dock slot descriptor — every slot opens a sheet (the game is the only "page" now). */
sealed interface DockSlot {
    data class SheetAction(val icon: ImageVector, val contentDescription: String, val onTap: () -> Unit) : DockSlot
    object Fab : DockSlot
}

/**
 * Slim floating dock (the game home owns the screen — no pager pages):
 *   History (clock) | Chat (bubble) | +FAB (Add) | Analytics (bars) | Settings (gear)
 *
 * - Each slot opens a full-screen sheet; the center FAB adds a transaction.
 * - Magnification-on-long-drag preserved from the original.
 */
@Composable
fun FloatingDockNavBar(
    onHistory: () -> Unit,
    onChat: () -> Unit,
    onAddTransaction: () -> Unit,
    onAnalytics: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val iconSizePx = with(density) { 22.dp.toPx() }
    val scope = rememberCoroutineScope()

    val slots: List<DockSlot> = listOf(
        DockSlot.SheetAction(Icons.Default.Schedule, "History", onHistory),
        DockSlot.SheetAction(Icons.Default.ChatBubble, "Chat", onChat),
        DockSlot.Fab,
        DockSlot.SheetAction(Icons.Default.BarChart, "Analytics", onAnalytics),
        DockSlot.SheetAction(Icons.Default.Settings, "Settings", onSettings),
    )

    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    var dockTouchX by remember { mutableFloatStateOf(-1f) }
    var dockActive by remember { mutableStateOf(false) }

    val scaleAnimatables = remember { slots.map { Animatable(1f) } }

    LaunchedEffect(dockTouchX, dockActive) {
        slots.forEachIndexed { index, _ ->
            val target = if (dockActive && containerWidthPx > 0f && dockTouchX >= 0f) {
                val slotWidth = containerWidthPx / slots.size
                val iconCenter = slotWidth * (index + 0.5f)
                dockIconScale(iconCenter, dockTouchX, slotWidth * 1.6f)
            } else {
                1f
            }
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth().height(72.dp),
            cornerRadius = 36.dp,
            bgAlphaDark = 0.82f,
        ) {}

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 8.dp)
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
                                val idx = ((dockTouchX / containerWidthPx) * slots.size)
                                    .toInt().coerceIn(0, slots.size - 1)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (val slot = slots[idx]) {
                                    is DockSlot.SheetAction -> slot.onTap()
                                    DockSlot.Fab -> onAddTransaction()
                                }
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
            slots.forEachIndexed { index, slot ->
                val scale by scaleAnimatables[index].asState()
                val yOffset = -(scale - 1f) * iconSizePx * 0.55f
                val isMagnified = dockActive && scale > 1.15f

                when (slot) {
                    is DockSlot.SheetAction -> {
                        SheetDockItem(
                            icon = slot.icon,
                            contentDescription = slot.contentDescription,
                            isActive = isMagnified,
                            scale = scale,
                            yOffset = yOffset,
                            onClick = slot.onTap,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DockSlot.Fab -> {
                        FabDockItem(
                            scale = scale,
                            yOffset = yOffset,
                            onClick = onAddTransaction,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetDockItem(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    scale: Float,
    yOffset: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = FiniSpringBouncy,
        label = "sheetDockPress",
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = scale * pressScale
                    scaleY = scale * pressScale
                    translationY = yOffset
                },
            contentAlignment = Alignment.Center,
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(FiniGreenAccent.copy(alpha = 0.32f), Color.Transparent),
                            ),
                        ),
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) {
                    FiniGreenSoft
                } else if (LocalIsDark.current) {
                    InactiveIcon
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun FabDockItem(
    scale: Float,
    yOffset: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = FiniSpringSnappy,
        label = "fabPress",
    )
    val fabShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 44.dp)
                .graphicsLayer {
                    scaleX = scale * pressScale
                    scaleY = scale * pressScale
                    translationY = yOffset
                }
                .shadow(elevation = 8.dp, shape = fabShape, spotColor = FiniGreenAccent.copy(0.50f), ambientColor = FiniGreenAccent.copy(0.30f))
                .clip(fabShape)
                .background(
                    Brush.linearGradient(
                        listOf(FiniGreenAccent, Color(0xFF16A34A)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add transaction",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

private fun dockIconScale(iconCenterX: Float, touchX: Float, range: Float): Float {
    val dist = abs(iconCenterX - touchX)
    return if (dist < range) {
        val t = 1f - dist / range
        1f + 0.5f * t * t
    } else {
        1f
    }
}
