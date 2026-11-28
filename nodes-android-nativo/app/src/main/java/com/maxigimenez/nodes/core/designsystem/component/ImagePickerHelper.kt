package com.maxigimenez.nodes.core.designsystem.component

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.platform.AndroidImageCompressor

@Stable
class ImagePickerState(
    private val launchGallery: () -> Unit,
    private val launchCamera: () -> Unit
) {
    fun pickFromGallery() = launchGallery()
    fun takePhoto() = launchCamera()
}

@Composable
fun rememberImagePickerState(
    onImageSelected: (uriString: String) -> Unit,
    onCameraPermissionDenied: () -> Unit,
    onDismissPicker: () -> Unit = {}
): ImagePickerState {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageSelected(uri.toString())
        }
        onDismissPicker()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let { uri -> onImageSelected(uri.toString()) }
        }
        onDismissPicker()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = AndroidImageCompressor.createTempImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            onDismissPicker()
            onCameraPermissionDenied()
        }
    }

    return remember(context, onImageSelected, onCameraPermissionDenied, onDismissPicker) {
        ImagePickerState(
            launchGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            launchCamera = {
                val permission = Manifest.permission.CAMERA
                if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                    val uri = AndroidImageCompressor.createTempImageUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                } else {
                    cameraPermissionLauncher.launch(permission)
                }
            }
        )
    }
}

@Composable
fun ImageSourcePickerDialog(
    title: String,
    message: String,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onGalleryClick) {
                Text(stringResource(R.string.common_gallery))
            }
        },
        dismissButton = {
            TextButton(onClick = onCameraClick) {
                Text(stringResource(R.string.common_camera))
            }
        }
    )
}
