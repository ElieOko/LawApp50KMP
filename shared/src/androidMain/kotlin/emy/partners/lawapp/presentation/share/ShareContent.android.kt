package emy.partners.lawapp.presentation.share

import android.content.Intent
import androidx.core.content.FileProvider
import emy.partners.lawapp.data.local.AndroidAppContext
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FILE_PROVIDER_AUTHORITY = "emy.partners.lawapp.fileprovider"
private val shareScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

actual fun sharePublishedContent(
    title: String,
    description: String,
    mediaUrl: String?,
    shareImage: Boolean,
) {
    val context = AndroidAppContext.getOrNull() ?: return
    val caption = buildShareText(title, description)
    shareScope.launch {
        val image = if (shareImage) {
            mediaUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                downloadShareMedia(url)?.let { bytes ->
                    val mime = detectShareImageMime(bytes, url) ?: return@let null
                    val directory = File(context.cacheDir, "share").apply { mkdirs() }
                    val file = File(directory, shareImageFileName(mime))
                    file.writeBytes(bytes)
                    mime to file
                }
            }
        } else {
            null
        }
        withContext(Dispatchers.Main) {
            val send = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_SUBJECT, title.trim().ifBlank { "LawApp50" })
                if (caption.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
                if (image != null) {
                    val uri = FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, image.second)
                    type = image.first
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = android.content.ClipData.newRawUri(title, uri)
                } else {
                    if (caption.isBlank()) return@withContext
                    type = "text/plain"
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(send, title.trim().ifBlank { "Partager" }).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { context.startActivity(chooser) }
        }
    }
}
