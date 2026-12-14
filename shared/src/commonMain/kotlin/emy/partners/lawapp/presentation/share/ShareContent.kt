package emy.partners.lawapp.presentation.share

fun buildShareText(title: String, description: String, mediaUrl: String?): String {
    return buildString {
        title.trim().takeIf { it.isNotBlank() && it != "Sans titre" }?.let { appendLine(it) }
        description.trim().takeIf { it.isNotBlank() }?.let { appendLine(it) }
        mediaUrl?.trim()?.takeIf { it.isNotBlank() }?.let { append(it) }
    }.trim()
}

expect fun sharePublishedContent(title: String, description: String, mediaUrl: String?)
