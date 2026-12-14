package emy.partners.lawapp.presentation.components.basics

import androidx.compose.runtime.Composable

@Composable
expect fun rememberGalleryImagePicker(
    onImagePicked: (PickedFile?) -> Unit,
): () -> Unit
