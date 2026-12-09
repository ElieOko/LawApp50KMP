package emy.partners.lawapp.presentation.themes

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Schéma complet : les rôles non définis de Material 3 retombent sur un violet
 * (secondaryContainer) qui teintait les puces et les boutons tonals.
 */
fun lawAppColorScheme(dark: Boolean): ColorScheme = if (dark) {
    darkColorScheme(
        primary = Color(0xFF60A5FA),
        onPrimary = Color(0xFF0B1220),
        primaryContainer = Color(0xFF1E3A5F),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF93C5FD),
        onSecondary = Color(0xFF0B1220),
        secondaryContainer = Color(0xFF1E293B),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFF4ADE80),
        onTertiary = Color(0xFF052E16),
        tertiaryContainer = Color(0xFF14532D),
        onTertiaryContainer = Color(0xFFDCFCE7),
        background = Color(0xFF0B1220),
        onBackground = Color(0xFFE2E8F0),
        surface = Color(0xFF111827),
        onSurface = Color(0xFFE2E8F0),
        surfaceVariant = Color(0xFF1F2937),
        onSurfaceVariant = Color(0xFFCBD5E1),
        outline = Color(0xFF94A3B8),
        outlineVariant = Color(0xFF334155),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF7F1D1D),
        onErrorContainer = Color(0xFFFEE2E2),
        surfaceTint = Color(0xFF60A5FA),
    )
} else {
    lightColorScheme(
        primary = BlueDark,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6E6FA),
        onPrimaryContainer = Color(0xFF0A2544),
        secondary = Color(0xFF3E5C82),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE3ECF7),
        onSecondaryContainer = Color(0xFF1A2C44),
        tertiary = Color(0xFF1F7A46),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD7F5E3),
        onTertiaryContainer = Color(0xFF0C3D22),
        background = Color(0xFFE8EEF7),
        onBackground = Color(0xFF0F172A),
        surface = Color.White,
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFF64748B),
        outlineVariant = Color(0xFFD6DEE8),
        error = Color(0xFFB91C1C),
        onError = Color.White,
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF7F1D1D),
        surfaceTint = BlueDark,
    )
}
