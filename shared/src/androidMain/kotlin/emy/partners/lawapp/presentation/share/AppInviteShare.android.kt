package emy.partners.lawapp.presentation.share

import android.content.Intent
import androidx.core.content.FileProvider
import emy.partners.lawapp.data.local.AndroidAppContext
import java.io.File

private const val FILE_PROVIDER_AUTHORITY = "emy.partners.lawapp.fileprovider"

actual fun shareLawAppInvite(imageBytes: ByteArray?) {
    val context = AndroidAppContext.getOrNull() ?: return
    val caption = lawAppInviteShareText()
    val send = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_SUBJECT, "Découvrez LAWAPP50 !")
        putExtra(Intent.EXTRA_TEXT, caption)
        val bytes = imageBytes?.takeIf { it.isNotEmpty() }
        if (bytes != null) {
            val mime = detectShareImageMime(bytes, null) ?: "image/jpeg"
            val directory = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(directory, shareImageFileName(mime))
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file)
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri("LawApp50", uri)
        } else {
            type = "text/plain"
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val chooser = Intent.createChooser(send, "Partager LawApp50").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(chooser) }.onFailure {
        val textOnly = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Découvrez LAWAPP50 !")
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent.createChooser(textOnly, "Partager LawApp50").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
