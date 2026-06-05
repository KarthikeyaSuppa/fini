package com.fini.presentation.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Glassmorphism colours
private val GlassDarkBg = Color(0xFF101827)
private val GlassDarkShineTo = Color.White.copy(alpha = 0.08f)
private val GlassDarkBorder = Color.White.copy(alpha = 0.16f)

private val GlassLightBg = Color.White
private val GlassLightShineTo = Color.White.copy(alpha = 0.40f)
private val GlassLightBorder = Color(0xFF000000).copy(alpha = 0.12f)

/**
 * Card with frosted-glass appearance.
 * Replaces the standard Material3 Card throughout the app.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = LocalIsDark.current
    val bgColor = if (dark) GlassDarkBg.copy(alpha = 0.70f) else GlassLightBg.copy(alpha = 0.96f)
    val shineColor = if (dark) GlassDarkShineTo else GlassLightShineTo
    val borderColor = if (dark) GlassDarkBorder else Color(0xFF000000).copy(alpha = 0.15f)
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.12f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .border(1.dp, borderColor, shape)
    ) {
        Box(Modifier.matchParentSize().background(bgColor))
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to shineColor,
                    0.46f to Color.Transparent,
                )
            )
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.04f else 0.18f), Color.Transparent)
                )
            )
        )
        Column(content = content)
    }
}

/**
 * Surface with glassmorphism — flat (no shadow), for nav bars and headers.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    bgAlphaDark: Float = 0.74f,
    bgAlphaLight: Float = 0.92f,
    content: @Composable () -> Unit,
) {
    val dark = LocalIsDark.current
    val bgColor = if (dark) GlassDarkBg.copy(alpha = bgAlphaDark) else GlassLightBg.copy(alpha = bgAlphaLight)
    val shineColor = if (dark) Color.White.copy(0.03f) else Color.White.copy(0.40f)
    val borderColor = if (dark) Color.White.copy(0.08f) else Color.Black.copy(0.08f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(0.20f), spotColor = Color.Black.copy(0.15f))
            .clip(shape)
            .border(1.dp, borderColor, shape)
    ) {
        Box(Modifier.matchParentSize().background(bgColor))
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to shineColor,
                    0.35f to Color.Transparent,
                )
            )
        )
        content()
    }
}

/** Glassmorphism Modifier for arbitrary Boxes */
@Composable
fun Modifier.glassBackground(
    cornerRadius: Dp = 16.dp,
): Modifier {
    val dark = LocalIsDark.current
    val bgColor = if (dark) GlassDarkBg.copy(0.82f) else GlassLightBg.copy(0.82f)
    val borderColor = if (dark) GlassDarkBorder else GlassLightBorder
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(bgColor)
        .border(1.dp, borderColor, shape)
}

/**
 * A single drifting "blob" of colour in the aurora-mesh background.
 * Centre slowly orbits its base position; radius is a fraction of the larger
 * screen dimension. Alphas are deliberately low so text contrast is never harmed.
 */
private data class AuroraBlob(
    val color: Color,
    val baseX: Float,
    val baseY: Float,
    val radiusFrac: Float,
    val ampX: Float,
    val ampY: Float,
    val phase: Float,
)

/**
 * Full-screen background: a soft base gradient with several procedurally drawn,
 * slowly drifting colour blobs (an "aurora mesh"). Fully Compose-drawn — no image
 * assets, crisp at any resolution, and theme-aware. Set [animated] = false for a
 * static render (e.g. reduced-motion or dense/scroll-heavy screens).
 */
@Composable
fun FiniBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = LocalIsDark.current
    val baseGradient = if (dark) {
        Brush.verticalGradient(
            listOf(Color(0xFF08111F), Color(0xFF101827), Color(0xFF06080D))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFFBFCFF), Color(0xFFF5F0E8), Color(0xFFE7E0D1))
        )
    }

    // Low alphas keep the mesh decorative, never distracting.
    val a = if (dark) 1f else 0.55f
    val blobs = remember(dark) {
        listOf(
            AuroraBlob(FiniGold.copy(alpha = 0.20f * a), 0.18f, 0.12f, 0.70f, 0.05f, 0.04f, 0f),
            AuroraBlob(FiniBlueAccent.copy(alpha = 0.18f * a), 0.85f, 0.78f, 0.80f, 0.06f, 0.05f, 1.7f),
            AuroraBlob(FiniTeal.copy(alpha = 0.14f * a), 0.10f, 0.85f, 0.62f, 0.05f, 0.05f, 3.1f),
            AuroraBlob(FiniViolet.copy(alpha = 0.13f * a), 0.92f, 0.18f, 0.58f, 0.04f, 0.05f, 4.6f),
        )
    }

    val angle = if (animated) {
        val transition = rememberInfiniteTransition(label = "aurora")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 26_000, easing = LinearEasing),
            ),
            label = "auroraAngle",
        )
        t
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseGradient)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)
            blobs.forEach { b ->
                val cx = w * b.baseX + w * b.ampX * kotlin.math.sin(angle + b.phase)
                val cy = h * b.baseY + h * b.ampY * kotlin.math.cos(angle + b.phase)
                val r = maxDim * b.radiusFrac
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(b.color, Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r,
                    )
                )
            }
        }
        content()
    }
}

@Composable
fun GlassScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier = modifier.padding(vertical = 8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
fun GlassBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDark.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp, maxLines = 1) },
        modifier = modifier,
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
            labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            selectedContainerColor = FiniGold.copy(alpha = 0.20f),
            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

@Composable
fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    Text(
        text = text.uppercase(),
        modifier = modifier,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = if (dark) FiniGold.copy(alpha = 0.92f) else Color(0xFF856404),
    )
}

val FiniNumberTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
    )

@Composable
fun GlassBubble(
    isUser: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = LocalIsDark.current
    val bgColor = if (isUser) {
        if (dark) FiniGold.copy(alpha = 0.20f) else FiniGold.copy(alpha = 0.12f)
    } else {
        if (dark) GlassDarkBg.copy(alpha = 0.70f) else GlassLightBg.copy(alpha = 0.78f)
    }
    val shineColor = if (dark) GlassDarkShineTo else GlassLightShineTo
    val borderColor = if (isUser) {
        FiniGold.copy(alpha = if (dark) 0.32f else 0.45f)
    } else {
        if (dark) GlassDarkBorder else GlassLightBorder
    }
    val shape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isUser) 16.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 16.dp,
    )

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, borderColor, shape)
    ) {
        Box(Modifier.matchParentSize().background(bgColor))
        if (!isUser) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to shineColor,
                        0.46f to Color.Transparent,
                    )
                )
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = if (dark) 0.04f else 0.18f), Color.Transparent)
                    )
                )
            )
        }
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            content = content
        )
    }
}

// ── Shimmer / Skeleton Loading ─────────────────────────────────────────────────

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
) {
    val dark = LocalIsDark.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -600f,
        targetValue  = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
        ),
        label = "shimmerX",
    )
    val baseColor = if (dark) Color(0xFF1E2535) else Color(0xFFE8E8F0)
    val shineColor = if (dark) Color(0xFF2E3A50).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.9f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(baseColor, shineColor, baseColor),
                    start = Offset(shimmerX, 0f),
                    end   = Offset(shimmerX + 600f, 200f),
                ),
            )
    )
}

@Composable
fun SkeletonLine(
    width: Dp,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier,
) = ShimmerBox(modifier = modifier.width(width).height(height), cornerRadius = height / 2)

@Composable
fun SkeletonTransactionCard(modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    val baseColor = if (dark) Color(0xFF1A2232) else Color(0xFFEEEEF5)
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(baseColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(modifier = Modifier.width(120.dp).height(14.dp), cornerRadius = 7.dp)
                ShimmerBox(modifier = Modifier.width(80.dp).height(10.dp), cornerRadius = 5.dp)
            }
            ShimmerBox(modifier = Modifier.width(70.dp).height(16.dp), cornerRadius = 4.dp)
        }
    }
}

@Composable
fun SkeletonSummaryCard(modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    val baseColor = if (dark) Color(0xFF1A2232) else Color(0xFFEEEEF5)
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, shape)
            .clip(shape)
            .background(baseColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(Modifier.width(50.dp).height(12.dp), cornerRadius = 6.dp)
                ShimmerBox(Modifier.width(90.dp).height(20.dp), cornerRadius = 6.dp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(Modifier.width(40.dp).height(12.dp), cornerRadius = 6.dp)
                ShimmerBox(Modifier.width(100.dp).height(22.dp), cornerRadius = 6.dp)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(Modifier.width(60.dp).height(12.dp), cornerRadius = 6.dp)
                ShimmerBox(Modifier.width(90.dp).height(20.dp), cornerRadius = 6.dp)
            }
        }
    }
}
