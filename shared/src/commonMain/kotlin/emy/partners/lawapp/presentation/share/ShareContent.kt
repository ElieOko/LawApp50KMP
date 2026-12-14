package emy.partners.lawapp.presentation.share

import emy.partners.lawapp.data.remote.createFileHttpClient
import emy.partners.lawapp.data.remote.document.looksLikeJson
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess

fun buildShareText(title: String, description: String): String {
    return buildString {
        title.trim().takeIf { it.isNotBlank() && it != "Sans titre" }?.let { appendLine(it) }
        description.trim().takeIf { it.isNotBlank() }?.let { append(it) }
    }.trim()
}

fun guessShareImageMime(url: String?): String? {
    val path = url.orEmpty().substringBefore('?').substringBefore('#').lowercase()
    return when {
        path.endsWith(".png") -> "image/png"
        path.endsWith(".webp") -> "image/webp"
        path.endsWith(".gif") -> "image/gif"
        path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".jfif") -> "image/jpeg"
        else -> null
    }
}

fun detectShareImageMime(bytes: ByteArray, url: String?): String? {
    guessShareImageMime(url)?.let { return it }
    if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return "image/jpeg"
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    ) {
        return "image/png"
    }
    if (bytes.size >= 6 &&
        bytes[0] == 0x47.toByte() &&
        bytes[1] == 0x49.toByte() &&
        bytes[2] == 0x46.toByte()
    ) {
        return "image/gif"
    }
    if (bytes.size >= 12 &&
        bytes[8] == 0x57.toByte() &&
        bytes[9] == 0x45.toByte() &&
        bytes[10] == 0x42.toByte() &&
        bytes[11] == 0x50.toByte()
    ) {
        return "image/webp"
    }
    return null
}

fun shareImageFileName(mime: String): String = when (mime) {
    "image/png" -> "lawapp-share.png"
    "image/webp" -> "lawapp-share.webp"
    "image/gif" -> "lawapp-share.gif"
    else -> "lawapp-share.jpg"
}

internal suspend fun downloadShareMedia(url: String): ByteArray? {
    val client = createFileHttpClient()
    return try {
        val response = client.get(url)
        val bytes = runCatching { response.bodyAsBytes() }.getOrDefault(ByteArray(0))
        if (!response.status.isSuccess() || bytes.isEmpty() || bytes.looksLikeJson()) {
            null
        } else {
            bytes
        }
    } catch (_: Throwable) {
        null
    } finally {
        client.close()
    }
}

/**
 * Shares caption text and, for images, the actual picture file.
 * Never attaches the remote storage URL (Google Cloud / CDN).
 */
expect fun sharePublishedContent(
    title: String,
    description: String,
    mediaUrl: String?,
    shareImage: Boolean,
)
