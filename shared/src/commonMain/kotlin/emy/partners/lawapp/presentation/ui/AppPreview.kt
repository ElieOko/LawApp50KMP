package emy.partners.lawapp.presentation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.local.AppUiSettings
import emy.partners.lawapp.presentation.settings.AppUiController
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.themes.BlueDark
import emy.partners.lawapp.presentation.themes.tekoTypography

@Composable
fun LawAppPreview(
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF60A5FA),
            onPrimary = Color.White,
            background = Color(0xFF0B1220),
            onBackground = Color(0xFFE2E8F0),
            surface = Color(0xFF111827),
            onSurface = Color(0xFFE2E8F0),
            surfaceVariant = Color(0xFF1F2937),
            onSurfaceVariant = Color(0xFF94A3B8),
            error = Color(0xFFF87171),
        )
    } else {
        lightColorScheme(
            primary = BlueDark,
            onPrimary = Color.White,
            background = Color(0xFFE8EEF7),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF475569),
            error = Color(0xFFB91C1C),
        )
    }
    CompositionLocalProvider(
        LocalAppUiController provides AppUiController(
            settings = AppUiSettings(darkMode = dark, language = AppLanguage.French),
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tekoTypography(),
            content = content,
        )
    }
}
