package emy.partners.lawapp.data.remote.document

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSMutableData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIGraphicsBeginPDFContextToData
import platform.UIKit.UIGraphicsBeginPDFPage
import platform.UIKit.UIGraphicsEndPDFContext
import platform.UIKit.UIImage
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
actual fun convertImageBytesToPdf(imageBytes: ByteArray): ByteArray? {
    if (imageBytes.isEmpty()) return null
    return runCatching {
        val imageData = imageBytes.toNSData()
        val image = UIImage.imageWithData(imageData) ?: return@runCatching null
        val size = image.size
        val pdfData = NSMutableData()
        UIGraphicsBeginPDFContextToData(
            pdfData,
            CGRectMake(0.0, 0.0, size.width, size.height),
            null,
        )
        UIGraphicsBeginPDFPage()
        image.drawInRect(CGRectMake(0.0, 0.0, size.width, size.height))
        UIGraphicsEndPDFContext()
        pdfData.toByteArray()
    }.getOrNull()
}

@OptIn(ExperimentalForeignApi::class)
actual fun writeCacheFile(bytes: ByteArray, fileName: String): String? {
    if (bytes.isEmpty()) return null
    return runCatching {
        val path = exploreCachePath(fileName) ?: return@runCatching null
        bytes.toNSData().writeToFile(path, atomically = true)
        path
    }.getOrNull()
}

actual fun cachedCacheFile(fileName: String): String? {
    val path = exploreCachePath(fileName) ?: return null
    return path.takeIf { NSFileManager.defaultManager.fileExistsAtPath(it) }
}

private fun exploreCachePath(fileName: String): String? {
    val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "document.pdf" }
    return NSTemporaryDirectory() + safeName
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.dataWithBytes(pinned.addressOf(0), this.size.toULong())
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val length = this.length.toInt()
    if (length <= 0) return ByteArray(0)
    return ByteArray(length).also { bytes ->
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), this.bytes, this.length)
        }
    }
}
