package emy.partners.lawapp.presentation.components.basics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberFilePickerLauncher(
    mimeTypes: List<String>,
    onFilesPicked: (List<PickedFile>) -> Unit
): () -> Unit = remember(mimeTypes) {
    {
        onFilesPicked(emptyList())
    }
}

