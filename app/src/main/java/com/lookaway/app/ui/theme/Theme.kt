package com.lookaway.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ── Brand Colors ─────────────────────────────────────────────────────────────
val LookAwayBlue = Color(0xFF4FC3F7)
val LookAwayPurple = Color(0xFF7C4DFF)
val LookAwayTeal = Color(0xFF00BFA5)
val LookAwayOrange = Color(0xFFFF6D00)

val RiskLow = Color(0xFF4CAF50)
val RiskMedium = Color(0xFFFFEB3B)
val RiskHigh = Color(0xFFFF9800)
val RiskCritical = Color(0xFFF44336)

// ── Dark Palette ──────────────────────────────────────────────────────────────
private val DarkColorScheme = darkColorScheme(
    primary = LookAwayBlue,
    onPrimary = Color(0xFF003549),
    primaryContainer = Color(0xFF004D66),
    onPrimaryContainer = Color(0xFFB3E5FC),
    secondary = LookAwayPurple,
    onSecondary = Color(0xFF1A0066),
    secondaryContainer = Color(0xFF311B92),
    onSecondaryContainer = Color(0xFFEDE7F6),
    tertiary = LookAwayTeal,
    background = Color(0xFF0A0E1A),
    onBackground = Color(0xFFE3E8FF),
    surface = Color(0xFF12172A),
    onSurface = Color(0xFFE3E8FF),
    surfaceVariant = Color(0xFF1C2340),
    outline = Color(0xFF4A5580)
)

// ── Light Palette ─────────────────────────────────────────────────────────────
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0277BD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB3E5FC),
    onPrimaryContainer = Color(0xFF003549),
    secondary = Color(0xFF6200EA),
    onSecondary = Color.White,
    background = Color(0xFFF5F7FF),
    onBackground = Color(0xFF0A0E1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0A0E1A),
    surfaceVariant = Color(0xFFE8EAFF),
    outline = Color(0xFF9099C0)
)

@Composable
fun LookAwayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LookAwayTypography,
        content = content
    )
}
