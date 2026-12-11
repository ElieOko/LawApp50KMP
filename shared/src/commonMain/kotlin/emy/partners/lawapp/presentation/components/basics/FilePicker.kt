package emy.partners.lawapp.presentation.components.basics

import androidx.compose.runtime.Composable

data class PickedFile(
    val name: String,
    val uri: String,
    val mimeType: String? = null
) {
    fun isImageLike(): Boolean {
        val mime = mimeType.orEmpty().lowercase()
        val haystack = "${uri.lowercase()} ${name.lowercase()}"
        return mime.startsWith("image/") ||
            haystack.contains(".png") ||
            haystack.contains(".jpg") ||
            haystack.contains(".jpeg") ||
            haystack.contains(".webp") ||
            haystack.contains(".gif")
    }

    fun isVideoLike(): Boolean {
        val mime = mimeType.orEmpty().lowercase()
        val haystack = "${uri.lowercase()} ${name.lowercase()}"
        return mime.startsWith("video/") ||
            haystack.contains(".mp4") ||
            haystack.contains(".mov") ||
            haystack.contains(".webm") ||
            haystack.contains(".mkv") ||
            haystack.contains(".avi")
    }

    fun isPdfLike(): Boolean {
        val mime = mimeType.orEmpty().lowercase()
        val haystack = "${uri.lowercase()} ${name.lowercase()}"
        return mime == "application/pdf" || haystack.contains(".pdf")
    }
}

val DefaultFilePickerMimeTypes = listOf(
    "image/*",
    "video/*",
    "application/pdf",
    "text/*",
    "*/*",
)

@Composable
fun rememberFilePickerLauncher(
    onFilesPicked: (List<PickedFile>) -> Unit
): () -> Unit = rememberFilePickerLauncher(
    mimeTypes = DefaultFilePickerMimeTypes,
    onFilesPicked = onFilesPicked,
)

@Composable
expect fun rememberFilePickerLauncher(
    mimeTypes: List<String>,
    onFilesPicked: (List<PickedFile>) -> Unit
): () -> Unit
