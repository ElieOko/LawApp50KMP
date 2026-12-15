package emy.partners.lawapp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import emy.partners.lawapp.presentation.pages.auth.AuthPalette
import kotlin.test.Test
import kotlin.test.assertTrue

class AuthPaletteTest {

    @Test
    fun cityMenuTextStaysReadableInDarkMode() {
        val palette = AuthPalette.Dark
        assertTrue(
            contrastRatio(palette.menu, palette.textPrimary) >= 4.5f,
            "City suggestions must stay readable on the dark menu",
        )
        assertTrue(
            contrastRatio(palette.field, palette.textPrimary) >= 4.5f,
            "City field text must stay readable in dark mode",
        )
        assertTrue(
            contrastRatio(palette.menu, palette.accent) >= 3f,
            "Selected city accent must stay visible on the dark menu",
        )
    }

    @Test
    fun cityMenuTextStaysReadableInLightMode() {
        val palette = AuthPalette.Light
        assertTrue(contrastRatio(palette.menu, palette.textPrimary) >= 4.5f)
        assertTrue(contrastRatio(palette.field, palette.textPrimary) >= 4.5f)
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
