package com.fini.presentation.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fini.R
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// ── Design tokens — surfaces ───────────────────────────────────────────────────

private val GlassBg0 = Color(0xFF05080F) // deepest base
private val GlassBg1 = Color(0xFF0A1320) // screen base (nav, dock bg)
private val GlassBg2 = Color(0xFF0F1A2B) // raised card surface

private val GlassDarkBg = GlassBg1
private val GlassDarkBorder = Color.White.copy(alpha = 0.14f)
private val GlassDarkShineTo = Color.White.copy(alpha = 0.10f)

private val GlassLightBg = Color.White
private val GlassLightShineTo = Color.White.copy(alpha = 0.40f)
private val GlassLightBorder = Color.Black.copy(alpha = 0.12f)

// ── Accent palette — green-first (new design) ──────────────────────────────────

val FiniGreenAccent = Color(0xFF22C55E) // primary green — FAB, primary buttons, active states
val FiniGreenSoft = Color(0xFF34D399) // green highlight, success text
val FiniAmberWarm = Color(0xFFF5B544) // user chat bubble, warnings
val FiniRoseAccent = Color(0xFFFB7185) // over-budget, negative

// ── Text color tokens (t-1 → t-4, per design spec) ────────────────────────────

// Theme-aware: white-on-dark in dark mode, dark-on-light in light mode (reads onSurface).
val FiniTextPrimary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface // t-1 — headlines, primary body
val FiniTextSecondary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f) // t-2 — labels
val FiniTextTertiary: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f) // t-3 — captions
val FiniTextHint: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f) // t-4 — placeholder

// ── Fonts — Geist + Geist Mono via Google Fonts ───────────────────────────────

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val geistFont = GoogleFont("Geist")
private val geistMonoFont = GoogleFont("Geist Mono")

val GeistFontFamily: FontFamily = FontFamily(
    Font(googleFont = geistFont, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = geistFont, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = geistFont, fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = geistFont, fontProvider = fontProvider, weight = FontWeight.Bold),
)

val GeistMonoFontFamily: FontFamily = FontFamily(
    Font(googleFont = geistMonoFont, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = geistMonoFont, fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = geistMonoFont, fontProvider = fontProvider, weight = FontWeight.Bold),
)

// ── Typography scale — M3 Expressive ─────────────────────────────────────────

val FiniTitleXl = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.1).sp, fontFamily = GeistFontFamily)
val FiniTitleLg = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp, fontFamily = GeistFontFamily)
val FiniTitleMd = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp, fontFamily = GeistFontFamily)
val FiniTitleSm = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp, fontFamily = GeistFontFamily)
val FiniBodyStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, fontFamily = GeistFontFamily)
val FiniLabelSm = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = GeistFontFamily)
val FiniEyebrowStyle = TextStyle(
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.2.sp,
    fontFamily = GeistFontFamily,
)

// ── Spring animation specs ─────────────────────────────────────────────────────
// bouncySpring: entrances, chip squish — mirrors CSS cubic-bezier(0.34, 1.56, 0.64, 1)
// softSpring:   page transitions, progress fills, sheet slides
// snappySpring: toggles, FAB press

val FiniSpringBouncy = spring<Float>(dampingRatio = 0.55f, stiffness = 380f)
val FiniSpringDefault = spring<Float>(dampingRatio = 0.85f, stiffness = 280f)
val FiniSpringSnappy = spring<Float>(dampingRatio = 0.70f, stiffness = 600f)

// ── GlassCard ─────────────────────────────────────────────────────────────────

/**
 * Frosted-glass card. Default radius bumped to 28dp (M3 Expressive r-lg).
 * Glass bg = very dark surface + subtle white tint + top shine gradient.
 * Replaces Material3 Card throughout the app.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = LocalIsDark.current
    val baseColor = if (dark) GlassBg2.copy(alpha = 0.84f) else GlassLightBg.copy(alpha = 0.96f)
    val whiteTint = Color.White.copy(alpha = if (dark) 0.055f else 0.0f)
    val shineColor = if (dark) GlassDarkShineTo else GlassLightShineTo
    val borderColor = if (dark) GlassDarkBorder else GlassLightBorder
    val shadowAmbient = Color.Black.copy(alpha = if (dark) 0.35f else 0.12f)
    val shadowSpot = Color.Black.copy(alpha = if (dark) 0.50f else 0.20f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, ambientColor = shadowAmbient, spotColor = shadowSpot)
            .clip(shape)
            .border(1.dp, borderColor, shape),
    ) {
        Box(Modifier.matchParentSize().background(baseColor))
        if (dark) Box(Modifier.matchParentSize().background(whiteTint))
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0f to shineColor, 0.35f to Color.Transparent),
            ),
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.04f else 0.18f), Color.Transparent),
                ),
            ),
        )
        Column(content = content)
    }
}

// ── GlassSurface ──────────────────────────────────────────────────────────────

/**
 * Flat glass panel — for nav bars and headers.
 * Default radius 36dp (r-xl) matches the dock pill shape.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 36.dp,
    bgAlphaDark: Float = 0.82f,
    bgAlphaLight: Float = 0.92f,
    content: @Composable () -> Unit,
) {
    val dark = LocalIsDark.current
    val bg = if (dark) GlassBg1.copy(alpha = bgAlphaDark) else GlassLightBg.copy(alpha = bgAlphaLight)
    val shineColor = if (dark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.40f)
    val borderColor = if (dark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.08f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(0.20f), spotColor = Color.Black.copy(0.15f))
            .clip(shape)
            .border(1.dp, borderColor, shape),
    ) {
        Box(Modifier.matchParentSize().background(bg))
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0f to shineColor, 0.35f to Color.Transparent),
            ),
        )
        content()
    }
}

/** Glassmorphism Modifier for arbitrary Boxes — use when GlassCard column layout doesn't fit. */
@Composable
fun Modifier.glassBackground(cornerRadius: Dp = 16.dp): Modifier {
    val dark = LocalIsDark.current
    val bg = if (dark) GlassBg2.copy(0.82f) else GlassLightBg.copy(0.82f)
    val border = if (dark) GlassDarkBorder else GlassLightBorder
    val shape = RoundedCornerShape(cornerRadius)
    return this.clip(shape).background(bg).border(1.dp, border, shape)
}

// ── FiniBackground ────────────────────────────────────────────────────────────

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
 * Full-screen background: deep navy base + radial ambient overlays + 3 drifting colour blobs
 * (green, teal, amber) blended with Screen mode for an aurora-mesh effect.
 * Pass animated = false on scroll-heavy screens (History, Analytics) for perf.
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
            0f to GlassBg0,
            0.4f to GlassBg1,
            1f to GlassBg0,
        )
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFBFCFF), Color(0xFFF5F0E8), Color(0xFFE7E0D1)))
    }

    val a = if (dark) 1f else 0.55f
    val blobs = remember(dark) {
        listOf(
            AuroraBlob(Color(0xFF15803D).copy(alpha = 0.60f * a), 0.18f, 0.12f, 0.70f, 0.05f, 0.04f, 0.0f),
            AuroraBlob(Color(0xFF0F766E).copy(alpha = 0.55f * a), 0.85f, 0.78f, 0.75f, 0.06f, 0.05f, 1.7f),
            AuroraBlob(Color(0xFFB45309).copy(alpha = 0.45f * a), 0.30f, 0.85f, 0.60f, 0.05f, 0.05f, 3.1f),
        )
    }

    val angle = if (animated) {
        val transition = rememberInfiniteTransition(label = "aurora")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(animation = tween(26_000, easing = LinearEasing)),
            label = "auroraAngle",
        )
        t
    } else {
        0f
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)

            drawRect(brush = baseGradient)

            if (dark) {
                // Spec: radial ambient overlays on top of the base gradient
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1A22C55E), Color.Transparent),
                        center = Offset(w * 0.30f, h * 0.10f),
                        radius = w * 0.45f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x142DD4BF), Color.Transparent),
                        center = Offset(w * 0.80f, h * 0.80f),
                        radius = w * 0.45f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x0DF5B544), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.50f),
                        radius = w * 0.60f,
                    ),
                )
            }

            blobs.forEach { b ->
                val cx = w * b.baseX + w * b.ampX * sin(angle + b.phase)
                val cy = h * b.baseY + h * b.ampY * cos(angle + b.phase)
                val r = maxDim * b.radiusFrac
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(b.color, Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r,
                    ),
                    blendMode = BlendMode.Screen,
                )
            }
        }
        content()
    }
}

// ── GlassScreenHeader ─────────────────────────────────────────────────────────

@Composable
fun GlassScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier = modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = FiniLabelSm,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                title,
                style = FiniTitleLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

// ── GlassBadge ────────────────────────────────────────────────────────────────

@Composable
fun GlassBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    ) {
        Text(
            text = text,
            style = FiniLabelSm,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

// ── GlassFilterChip ───────────────────────────────────────────────────────────

/**
 * Glassmorphic filter chip.
 * Active state: green gradient bg + green border + subtle glow shadow.
 * Inactive state: semi-transparent white tint.
 * Spring-squish on press (bouncySpring, scale 0.92).
 */
@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val dark = LocalIsDark.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = FiniSpringBouncy,
        label = "chipScale",
    )
    val shape = RoundedCornerShape(14.dp)
    val activeBg = Brush.horizontalGradient(
        listOf(FiniGreenAccent.copy(alpha = 0.30f), FiniGreenAccent.copy(alpha = 0.18f)),
    )
    val inactiveBg = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
    val borderColor = if (selected) {
        FiniGreenAccent.copy(alpha = 0.55f)
    } else if (dark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }
    val labelColor = if (selected) {
        if (dark) Color(0xFFDCFCE7) else Color(0xFF15803D)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = shape,
                        ambientColor = FiniGreenAccent.copy(alpha = 0.25f),
                        spotColor = FiniGreenAccent.copy(alpha = 0.15f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(activeBg)
                } else {
                    Modifier.background(inactiveBg)
                },
            )
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(label, style = FiniLabelSm, color = labelColor, maxLines = 1)
        }
    }
}

// ── SectionEyebrow ────────────────────────────────────────────────────────────

@Composable
fun SectionEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = FiniEyebrowStyle,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
    )
}

// ── FiniNumberTextStyle ───────────────────────────────────────────────────────

val FiniNumberTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
    )

// ── GlassBubble ───────────────────────────────────────────────────────────────

/**
 * Asymmetric chat bubble. Tail position:
 *   bot  → bottom-left (border-radius: 22 22 22 8)
 *   user → bottom-right (border-radius: 22 22 8 22)
 * User bubble uses amber warm gradient; bot bubble uses frosted glass.
 */
@Composable
fun GlassBubble(
    isUser: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = LocalIsDark.current
    val bgColor = if (isUser) {
        if (dark) FiniAmberWarm.copy(alpha = 0.24f) else FiniAmberWarm.copy(alpha = 0.14f)
    } else {
        if (dark) GlassBg2.copy(alpha = 0.80f) else GlassLightBg.copy(alpha = 0.82f)
    }
    val borderColor = if (isUser) {
        FiniAmberWarm.copy(alpha = if (dark) 0.38f else 0.48f)
    } else {
        if (dark) GlassDarkBorder else GlassLightBorder
    }
    val shape = RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomStart = if (isUser) 22.dp else 8.dp,
        bottomEnd = if (isUser) 8.dp else 22.dp,
    )

    Box(modifier = modifier.clip(shape).border(1.dp, borderColor, shape)) {
        Box(Modifier.matchParentSize().background(bgColor))
        if (isUser) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(FiniAmberWarm.copy(alpha = 0.18f), Color.Transparent),
                    ),
                ),
            )
        } else {
            val shineColor = if (dark) GlassDarkShineTo else GlassLightShineTo
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(0f to shineColor, 0.46f to Color.Transparent),
                ),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = if (dark) 0.04f else 0.18f), Color.Transparent),
                    ),
                ),
            )
        }
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), content = content)
    }
}

// ── ShimmerBox / Skeleton ─────────────────────────────────────────────────────

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
) {
    val dark = LocalIsDark.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(animation = tween(1600, easing = LinearEasing)),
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
                    end = Offset(shimmerX + 600f, 200f),
                ),
            ),
    )
}

@Composable
fun SkeletonLine(width: Dp, height: Dp = 14.dp, modifier: Modifier = Modifier) =
    ShimmerBox(modifier = modifier.width(width).height(height), cornerRadius = height / 2)

@Composable
fun SkeletonTransactionCard(modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(if (dark) Color(0xFF1A2232) else Color(0xFFEEEEF5)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(Modifier.width(120.dp).height(14.dp), cornerRadius = 7.dp)
                ShimmerBox(Modifier.width(80.dp).height(10.dp), cornerRadius = 5.dp)
            }
            ShimmerBox(Modifier.width(70.dp).height(16.dp), cornerRadius = 4.dp)
        }
    }
}

@Composable
fun SkeletonSummaryCard(modifier: Modifier = Modifier) {
    val dark = LocalIsDark.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, shape)
            .clip(shape)
            .background(if (dark) Color(0xFF1A2232) else Color(0xFFEEEEF5)),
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

// ── AnimatedRupee — rolling odometer ─────────────────────────────────────────

/**
 * Displays a ₹ amount that rolls up from 0 on first composition (odometer effect).
 * Uses Geist Mono with tabular figures. Kicks off once via LaunchedEffect(target).
 */
@Composable
fun AnimatedRupee(
    target: Long,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    color: Color = Color(0xFFF5F7FA),
    durationMs: Int = 1400,
) {
    var animTarget by remember { mutableStateOf(0) }
    val v by animateIntAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMs, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "rupeeOdometer",
    )
    LaunchedEffect(target) {
        animTarget = target.toInt().coerceIn(0, Int.MAX_VALUE)
    }
    Text(
        text = "₹" + formatIndianNumber(v.toLong()),
        style = FiniNumberTextStyle.copy(fontSize = fontSize, fontWeight = fontWeight),
        color = color,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

// ── AnimatedBar — replaces LinearProgressIndicator / LinearProgressBar ────────

/**
 * Animated progress bar with spring fill and optional stagger delay.
 * Use everywhere instead of LinearProgressIndicator or LinearProgressBar.
 */
@Composable
fun AnimatedBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = FiniGreenAccent,
    height: Dp = 10.dp,
    delayMs: Int = 0,
) {
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        triggered = true
    }
    val animProg by animateFloatAsState(
        targetValue = if (triggered) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 280f),
        label = "barFill",
    )
    val halfH = height / 2
    val shape = RoundedCornerShape(halfH)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animProg)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.85f)))),
        )
    }
}

// ── CardEntrance — staggered spring entrance for list cards ──────────────────

/**
 * Wraps content in a spring entrance: scale 0.94→1, translateY 10→0.
 * Kicks off once on composition after [index]*60ms stagger.
 * Initial state is slightly scaled (never opacity 0) to avoid glitches.
 */
@Composable
fun CardEntrance(index: Int = 0, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = FiniSpringBouncy,
        label = "cardEntranceScale$index",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 28f,
        animationSpec = FiniSpringBouncy,
        label = "cardEntranceY$index",
    )
    LaunchedEffect(Unit) {
        delay(index * 60L)
        visible = true
    }
    Box(
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = offsetY
        },
    ) {
        content()
    }
}

// ── AgentBubble — green-tinted agent action card in chat ──────────────────────

@Composable
fun AgentBubble(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 8.dp, bottomEnd = 22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, FiniGreenAccent.copy(alpha = 0.30f), shape),
    ) {
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    listOf(FiniGreenAccent.copy(alpha = 0.18f), FiniGreenAccent.copy(alpha = 0.10f)),
                ),
            ),
        )
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), content = content)
    }
}

// ── Indian number formatting ───────────────────────────────────────────────────

/** Formats a Long using Indian numbering system: 12,34,567 */
fun formatIndianNumber(n: Long): String {
    if (n < 0) return "-" + formatIndianNumber(-n)
    if (n < 1_000) return n.toString()
    val s = n.toString()
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3)
    val sb = StringBuilder()
    var i = rest.length
    while (i > 0) {
        val chunk = maxOf(0, i - 2)
        if (sb.isNotEmpty()) sb.insert(0, ",")
        sb.insert(0, rest.substring(chunk, i))
        i = chunk
    }
    return "$sb,$last3"
}
