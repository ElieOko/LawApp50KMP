package emy.partners.lawapp.presentation.components.basics

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberGalleryImagePicker(
    onImagePicked: (PickedFile?) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri == null) {
            onImagePicked(null)
            return@rememberLauncherForActivityResult
        }
        onImagePicked(
            PickedFile(
                name = uri.readDisplayName(context.contentResolver),
                uri = uri.toString(),
                mimeType = context.contentResolver.getType(uri) ?: "image/jpeg",
            )
        )
    }
    return remember(launcher) {
        {
            launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        }
    }
}

private fun Uri.readDisplayName(contentResolver: ContentResolver): String {
    var result = "photo.jpg"
    contentResolver.query(this, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex != -1 && cursor.moveToFirst()) {
            result = cursor.getString(nameIndex)
        }
    }
    return result
}
