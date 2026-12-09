package emy.partners.lawapp.data.remote.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
private class GoogleAuthPresenter : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
    override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): UIWindow {
        return UIApplication.sharedApplication.keyWindow ?: UIWindow()
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun GoogleAuthSession(
    url: String,
    modifier: Modifier,
    onCapture: (GoogleAuthCapture) -> Unit,
) {
    val callback = rememberUpdatedState(onCapture)
    val presenter = remember { GoogleAuthPresenter() }
    DisposableEffect(url) {
        val nsUrl = NSURL.URLWithString(url)
        if (nsUrl == null) {
            callback.value(GoogleAuthCapture.Missing)
            return@DisposableEffect onDispose {}
        }
        var active = true
        val session = ASWebAuthenticationSession(
            uRL = nsUrl,
            callbackURLScheme = GoogleAuthCallbackScheme,
            completionHandler = { callbackUrl, error ->
                if (!active) return@ASWebAuthenticationSession
                val target = callbackUrl?.absoluteString
                when {
                    !target.isNullOrBlank() -> callback.value(googleAuthCapture(target))
                    error != null -> callback.value(GoogleAuthCapture.Cancelled)
                    else -> callback.value(GoogleAuthCapture.Missing)
                }
            },
        )
        session.presentationContextProvider = presenter
        session.prefersEphemeralWebBrowserSession = false
        if (!session.start()) {
            callback.value(GoogleAuthCapture.Missing)
        }
        onDispose {
            active = false
            session.cancel()
        }
    }
}
