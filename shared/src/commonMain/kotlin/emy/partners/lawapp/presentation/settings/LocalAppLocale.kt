package emy.partners.lawapp.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import emy.partners.lawapp.data.local.AppLanguage

expect object LocalAppLocale {
    val current: String
        @Composable get

    @Composable
    fun Provider(value: String?, content: @Composable () -> Unit)
}

@Composable
fun ProvideAppLocale(language: AppLanguage, content: @Composable () -> Unit) {
    key(language.code) {
        LocalAppLocale.Provider(language.code, content)
    }
}
