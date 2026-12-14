package emy.partners.lawapp.presentation.share

import android.content.Intent
import emy.partners.lawapp.data.local.AndroidAppContext

actual fun sharePublishedContent(title: String, description: String, mediaUrl: String?) {
    val context = AndroidAppContext.getOrNull() ?: return
    val payload = buildShareText(title, description, mediaUrl)
    if (payload.isBlank()) return
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title.trim().ifBlank { "LawApp50" })
        putExtra(Intent.EXTRA_TEXT, payload)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val chooser = Intent.createChooser(send, title.trim().ifBlank { "Partager" }).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}
