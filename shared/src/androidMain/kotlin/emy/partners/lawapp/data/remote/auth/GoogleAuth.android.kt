package emy.partners.lawapp.data.remote.auth

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun GoogleAuthWebView(
    url: String,
    modifier: Modifier,
    onCapture: (GoogleAuthCapture) -> Unit,
) {
    val callback = rememberUpdatedState(onCapture)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = GoogleAuthUserAgent
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val target = request.url?.toString().orEmpty()
                        val capture = googleAuthCapture(
                            url = target,
                            cookieHeader = CookieManager.getInstance().getCookie(target),
                        )
                        if (capture is GoogleAuthCapture.Tokens) callback.value(capture)
                        return false
                    }

                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        val target = finishedUrl ?: return
                        val cookies = CookieManager.getInstance().getCookie(target)
                        view?.evaluateJavascript(
                            "(function(){return document.body?document.body.innerText:'';})()",
                        ) { raw ->
                            callback.value(googleAuthCapture(target, unwrapJsString(raw), cookies))
                        }
                    }
                }
                loadUrl(url)
            }
        },
    )
}
