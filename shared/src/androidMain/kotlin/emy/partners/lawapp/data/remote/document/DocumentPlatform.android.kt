package emy.partners.lawapp.data.remote.document

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import emy.partners.lawapp.data.local.AndroidAppContext
import java.io.ByteArrayOutputStream
import java.io.File

private const val MAX_PAGE_EDGE = 1600

actual fun convertImageBytesToPdf(imageBytes: ByteArray): ByteArray? {
    if (imageBytes.isEmpty()) return null
    val bitmap = decodeScaledBitmap(imageBytes) ?: return null
    return runCatching {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(
                bitmap.width.coerceAtLeast(1),
                bitmap.height.coerceAtLeast(1),
                1,
            ).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            document.finishPage(page)
            ByteArrayOutputStream().use { output ->
                document.writeTo(output)
                output.toByteArray()
            }
        } finally {
            document.close()
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }.getOrNull()
}

actual fun writeCacheFile(bytes: ByteArray, fileName: String): String? {
    if (bytes.isEmpty()) return null
    val context = AndroidAppContext.getOrNull() ?: return null
    return runCatching {
        val file = exploreCacheFile(context.cacheDir, fileName) ?: return@runCatching null
        file.writeBytes(bytes)
        file.absolutePath
    }.getOrNull()
}

actual fun cachedCacheFile(fileName: String): String? {
    val context = AndroidAppContext.getOrNull() ?: return null
    val file = exploreCacheFile(context.cacheDir, fileName) ?: return null
    return file.takeIf { it.exists() && it.length() > 0L }?.absolutePath
}

private fun exploreCacheFile(cacheDir: File, fileName: String): File? {
    val directory = File(cacheDir, "explore-docs").apply { mkdirs() }
    val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "document.pdf" }
    return File(directory, safeName)
}

private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width <= 0 || height <= 0) return null
    var sample = 1
    val longest = maxOf(width, height)
    while (longest / sample > MAX_PAGE_EDGE) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}
