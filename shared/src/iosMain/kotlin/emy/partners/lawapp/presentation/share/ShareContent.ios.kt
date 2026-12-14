package emy.partners.lawapp.presentation.share

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

private val shareScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

actual fun sharePublishedContent(
    title: String,
    description: String,
    mediaUrl: String?,
    shareImage: Boolean,
) {
    val caption = buildShareText(title, description)
    shareScope.launch {
        val items = mutableListOf<Any>()
        if (caption.isNotBlank()) items.add(caption)
        if (shareImage) {
            mediaUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                downloadShareMedia(url)?.let { bytes ->
                    val mime = detectShareImageMime(bytes, url)
                    val image = bytes.toUiImage()
                    when {
                        image != null -> items.add(image)
                        mime != null -> bytes.writeTempFile(shareImageFileName(mime))?.let(items::add)
                    }
                }
            }
        }
        if (items.isEmpty()) return@launch
        withContext(Dispatchers.Main) {
            val controller = UIActivityViewController(
                activityItems = items,
                applicationActivities = null,
            )
            val presenter = topViewController() ?: return@withContext
            controller.popoverPresentationController?.sourceView = presenter.view
            presenter.presentViewController(controller, animated = true, completion = null)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toUiImage(): UIImage? {
    if (isEmpty()) return null
    val data = usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
    } ?: return null
    return UIImage.imageWithData(data)
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.writeTempFile(fileName: String): NSURL? {
    if (isEmpty()) return null
    val path = NSTemporaryDirectory() + fileName
    val data = usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
    } ?: return null
    return if (data.writeToFile(path, atomically = true)) {
        NSURL.fileURLWithPath(path)
    } else {
        null
    }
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
