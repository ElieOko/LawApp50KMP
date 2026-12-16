package emy.partners.lawapp.presentation.share

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

actual fun shareLawAppInvite(imageBytes: ByteArray?) {
    val items = mutableListOf<Any>()
    items.add(lawAppInviteShareText())
    imageBytes?.toUiImage()?.let(items::add)
    val controller = UIActivityViewController(
        activityItems = items,
        applicationActivities = null,
    )
    val presenter = topViewController() ?: return
    controller.popoverPresentationController?.sourceView = presenter.view
    presenter.presentViewController(controller, animated = true, completion = null)
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toUiImage(): UIImage? {
    if (isEmpty()) return null
    val data = usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
    } ?: return null
    return UIImage.imageWithData(data)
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
