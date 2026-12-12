package emy.partners.lawapp.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

actual object LocalAppLocale {
    private const val LANG_KEY = "AppleLanguages"
    private val LocalTag = staticCompositionLocalOf {
        NSLocale.preferredLanguages.first() as String
    }

    actual val current: String
        @Composable get() = LocalTag.current

    @Composable
    actual fun Provider(value: String?, content: @Composable () -> Unit) {
        if (value == null) {
            NSUserDefaults.standardUserDefaults.removeObjectForKey(LANG_KEY)
        } else {
            NSUserDefaults.standardUserDefaults.setObject(arrayListOf(value), LANG_KEY)
        }
        val new = NSLocale.preferredLanguages.first() as String
        CompositionLocalProvider(LocalTag provides new) {
            content()
        }
    }
}
