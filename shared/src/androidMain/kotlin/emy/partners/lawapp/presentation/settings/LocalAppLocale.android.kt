package emy.partners.lawapp.presentation.settings

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

actual object LocalAppLocale {
    actual val current: String
        @Composable get() = LocalConfiguration.current.locales[0].toLanguageTag()

    @Composable
    actual fun Provider(value: String?, content: @Composable () -> Unit) {
        val context = LocalContext.current
        val configuration = LocalConfiguration.current
        val new = when (value) {
            null -> configuration.locales[0]
            else -> Locale.forLanguageTag(value.replace('_', '-'))
        }
        Locale.setDefault(new)
        val localizedConfiguration = remember(configuration, new) {
            Configuration(configuration).apply { setLocale(new) }
        }
        val localizedContext = remember(context, localizedConfiguration) {
            object : ContextWrapper(context) {
                private val localizedResources =
                    context.createConfigurationContext(localizedConfiguration).resources
                override fun getResources(): Resources = localizedResources
            }
        }
        CompositionLocalProvider(
            LocalConfiguration provides localizedConfiguration,
            LocalContext provides localizedContext,
        ) {
            content()
        }
    }
}
