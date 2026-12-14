package emy.partners.lawapp.presentation.components.basics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDate
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIWindow
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberGalleryImagePicker(
    onImagePicked: (PickedFile?) -> Unit,
): () -> Unit {
    val callback = rememberUpdatedState(onImagePicked)
    val delegate = remember {
        GalleryPickerDelegate { file -> callback.value(file) }
    }
    return remember(delegate) {
        {
            val picker = UIImagePickerController().apply {
                sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
                allowsEditing = false
                this.delegate = delegate
            }
            topViewController()?.presentViewController(picker, animated = true, completion = null)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class GalleryPickerDelegate(
    private val onPicked: (PickedFile?) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>,
    ) {
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        picker.dismissViewControllerAnimated(true, completion = null)
        if (image == null) {
            onPicked(null)
            return
        }
        val data = UIImageJPEGRepresentation(image, 0.92)
        val path = NSTemporaryDirectory() + "lawapp_avatar_${NSDate().timeIntervalSince1970}.jpg"
        val wrote = data?.writeToFile(path, atomically = true) == true
        if (!wrote) {
            onPicked(null)
            return
        }
        onPicked(PickedFile(name = "avatar.jpg", uri = path, mimeType = "image/jpeg"))
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        onPicked(null)
    }
}

private fun topViewController(): platform.UIKit.UIViewController? {
    val window = UIApplication.sharedApplication.keyWindow
        ?: UIApplication.sharedApplication.windows.firstOrNull() as? UIWindow
    var current = window?.rootViewController
    while (current?.presentedViewController != null) {
        current = current?.presentedViewController
    }
    return current
}
