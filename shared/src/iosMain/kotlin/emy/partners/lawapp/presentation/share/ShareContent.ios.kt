package emy.partners.lawapp.presentation.share

import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

actual fun sharePublishedContent(title: String, description: String, mediaUrl: String?) {
    val items = mutableListOf<Any>()
    val payload = buildShareText(title, description, mediaUrl)
    if (payload.isNotBlank()) items.add(payload)
    mediaUrl?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
        NSURL.URLWithString(raw)?.let(items::add)
    }
    if (items.isEmpty()) return
    val controller = UIActivityViewController(
        activityItems = items,
        applicationActivities = null,
    )
    val presenter = topViewController() ?: return
    controller.popoverPresentationController?.sourceView = presenter.view
    presenter.presentViewController(controller, animated = true, completion = null)
}

private fun topViewController(): UIViewController? {
    val windows = UIApplication.sharedApplication.windows.mapNotNull { it as? UIWindow }
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull()
    var current = window?.rootViewController
    while (current?.presentedViewController != null) {
        current = current?.presentedViewController
    }
    return current
}
