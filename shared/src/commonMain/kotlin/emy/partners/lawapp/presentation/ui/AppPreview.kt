package emy.partners.lawapp.presentation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.local.AppUiSettings
import emy.partners.lawapp.presentation.settings.AppUiController
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.themes.lawAppColorScheme
import emy.partners.lawapp.presentation.themes.tekoTypography

@Composable
fun LawAppPreview(
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = lawAppColorScheme(dark)
    CompositionLocalProvider(
        LocalAppUiController provides AppUiController(
            settings = AppUiSettings(darkMode = dark, language = AppLanguage.French),
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tekoTypography(),
        ) {
            ProvideNoRipple(content = content)
        }
    }
}
