package com.fini.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val FiniGreen = Color(0xFF00C853)
private val FiniRed = Color(0xFFE53935)
private val FiniBlue = Color(0xFF4AA3DF)
private val FiniAmber = Color(0xFFD4AF37)
private val FiniSurface = Color(0xFF070B12)
private val FiniSurfaceVariant = Color(0xFF111827)
private val FiniOnSurface = Color(0xFFF8FAFC)

private val DarkColorScheme = darkColorScheme(
    primary = FiniAmber,
    secondary = FiniBlue,
    tertiary = FiniGreen,
    error = FiniRed,
    background = FiniSurface,
    surface = FiniSurfaceVariant,
    surfaceVariant = Color(0xFF172033),
    primaryContainer = FiniAmber.copy(alpha = 0.18f),
    secondaryContainer = FiniBlue.copy(alpha = 0.18f),
    tertiaryContainer = FiniGreen.copy(alpha = 0.16f),
    errorContainer = FiniRed.copy(alpha = 0.16f),
    onPrimary = Color(0xFF17130A),
    onSecondary = Color(0xFFF8FAFC),
    onTertiary = Color(0xFF0D1A0E),
    onBackground = FiniOnSurface,
    onSurface = FiniOnSurface,
    onSurfaceVariant = Color(0xFFCBD5E1),
    onPrimaryContainer = FiniAmber,
    onSecondaryContainer = FiniBlue,
    onTertiaryContainer = FiniGreen,
    onErrorContainer = FiniRed,
)

// Complete light color scheme — every slot defined to prevent invisible text
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF705500),           // Darker amber
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE082),
    onPrimaryContainer = Color(0xFF241A00),
    secondary = Color(0xFF004BA0),         // Deeper blue
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E2FF),
    onSecondaryContainer = Color(0xFF001A41),
    tertiary = Color(0xFF1B5E20),          // Deeper green
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB1F1B3),
    onTertiaryContainer = Color(0xFF002106),
    error = Color(0xFFB00020),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FF),         // Slightly more tinted white
    onBackground = Color(0xFF001F28),       // Very dark blue-black
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF001F28),
    surfaceVariant = Color(0xFFE7E2D3),     // Slightly warmer variant
    onSurfaceVariant = Color(0xFF494631),
    outline = Color(0xFF7A7767),
    outlineVariant = Color(0xFFCAC4D0),
    inverseSurface = Color(0xFF00344F),
    inverseOnSurface = Color(0xFFE5F2FF),
    inversePrimary = Color(0xFFD4AF37),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF856404),
)

val LocalIsDark = staticCompositionLocalOf { true }

@Composable
fun FiniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalIsDark provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

// Semantic colors accessible across composables
val DebitRed = FiniRed
val CreditGreen = FiniGreen
val WarningAmber = FiniAmber
val FiniGold = FiniAmber
val FiniBlueAccent = FiniBlue
val BudgetOkGreen = Color(0xFF4CAF50)
val BudgetWarnAmber = Color(0xFFFFB300)
val BudgetOverRed = Color(0xFFF44336)

// Aurora-mesh accent palette — used by FiniBackground's procedural blobs.
val FiniTeal = Color(0xFF2DD4BF)
val FiniViolet = Color(0xFF8B5CF6)
