package emy.partners.lawapp.data.remote.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

object GoogleAuthRedirects {
    private val pending = mutableListOf<String>()
    private var listener: ((String) -> Unit)? = null

    fun publish(url: String?) {
        if (url.isNullOrBlank() || !url.startsWith("$GoogleAuthCallbackScheme://")) return
        val current = listener
        if (current != null) current(url) else pending += url
    }

    fun subscribe(onUrl: (String) -> Unit): () -> Unit {
        listener = onUrl
        pending.toList().forEach(onUrl)
        pending.clear()
        return {
            if (listener === onUrl) listener = null
        }
    }
}

@Composable
actual fun GoogleAuthSession(
    url: String,
    modifier: Modifier,
    onCapture: (GoogleAuthCapture) -> Unit,
) {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onCapture)
    DisposableEffect(url) {
        val unsubscribe = GoogleAuthRedirects.subscribe { incoming ->
            callback.value(googleAuthCapture(incoming))
        }
        val uri = Uri.parse(url)
        val activity = context.findActivity()
        val launched = runCatching {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(activity ?: context, uri)
        }
        if (launched.isFailure) {
            val view = Intent(Intent.ACTION_VIEW, uri)
            if (activity == null) view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { (activity ?: context).startActivity(view) }
                .onFailure { callback.value(GoogleAuthCapture.Missing) }
        }
        onDispose { unsubscribe() }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
