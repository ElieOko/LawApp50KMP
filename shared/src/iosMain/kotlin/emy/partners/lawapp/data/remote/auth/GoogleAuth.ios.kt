package emy.partners.lawapp.data.remote.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
private class GoogleNavigationDelegate : NSObject(), WKNavigationDelegateProtocol {
    var onCapture: (GoogleAuthCapture) -> Unit = {}
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val target = decidePolicyForNavigationAction.request.URL?.absoluteString
        val capture = googleAuthCapture(target)
        if (capture is GoogleAuthCapture.Tokens) onCapture(capture)
        decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
    }

    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        val target = webView.URL?.absoluteString ?: return
        webView.evaluateJavaScript("(function(){return document.body?document.body.innerText:'';})()") { result, _ ->
            val pageText = result as? String
            WKWebsiteDataStore.defaultDataStore().httpCookieStore.getAllCookies { cookies ->
                val header = (cookies as? List<*>)
                    ?.mapNotNull { it as? NSHTTPCookie }
                    ?.joinToString("; ") { "${it.name}=${it.value}" }
                onCapture(googleAuthCapture(target, pageText, header))
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun GoogleAuthWebView(
    url: String,
    modifier: Modifier,
    onCapture: (GoogleAuthCapture) -> Unit,
) {
    val delegate = remember { GoogleNavigationDelegate() }
    delegate.onCapture = onCapture
    UIKitView(
        modifier = modifier,
        factory = {
            WKWebView().apply {
                customUserAgent = GoogleAuthUserAgent
                navigationDelegate = delegate
                val nsUrl = NSURL.URLWithString(url) ?: return@apply
                loadRequest(NSURLRequest.requestWithURL(nsUrl))
            }
        },
        update = { webView ->
            webView.navigationDelegate = delegate
        },
    )
}
