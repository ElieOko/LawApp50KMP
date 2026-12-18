package emy.partners.lawapp.presentation.components.basics

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun PlatformPdfViewer(
    uri: String,
    modifier: Modifier = Modifier
)

internal fun resolvePdfPageIndex(query: String, pageCount: Int): Int? {
    if (pageCount <= 0) return null
    val page = query.trim().filter { it.isDigit() }.toIntOrNull() ?: return null
    if (page < 1) return null
    return (page - 1).coerceAtMost(pageCount - 1)
}

