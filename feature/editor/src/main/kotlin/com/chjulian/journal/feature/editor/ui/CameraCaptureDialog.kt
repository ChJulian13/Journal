package com.chjulian.journal.feature.editor.ui

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
fun CameraCaptureDialog(
    defaultSaveToGallery: Boolean = true,
    onPhotoCaptured: (tempFilePath: String, saveToDeviceGallery: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasRequestedOnce by remember { mutableStateOf(false) }
    var permissionState by remember {
        mutableStateOf(context.resolvePermissionState(Manifest.permission.CAMERA, false))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasRequestedOnce = true
        permissionState = if (granted) {
            PermissionUiState.GRANTED
        } else {
            context.resolvePermissionState(Manifest.permission.CAMERA, hasRequestedOnce = true)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = context.resolvePermissionState(
                    Manifest.permission.CAMERA,
                    hasRequestedOnce = hasRequestedOnce,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black,
        ) {
            when (permissionState) {
                PermissionUiState.RATIONALE,
                PermissionUiState.PERMANENTLY_DENIED,
                -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding(),
                        contentAlignment = Alignment.Center,
                    ) {
                        PermissionRequestBlock(
                            icon = Icons.Rounded.PhotoCamera,
                            title = stringResource(StringsR.string.editor_camera_permission_title),
                            rationaleMessage = stringResource(StringsR.string.editor_camera_permission_rationale),
                            deniedMessage = stringResource(StringsR.string.editor_camera_permission_denied),
                            isPermanentlyDenied = permissionState == PermissionUiState.PERMANENTLY_DENIED,
                            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            onOpenSettings = context::openAppSettings,
                            onDismiss = onDismiss,
                            contentColor = Color.White,
                            secondaryColor = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }

                PermissionUiState.GRANTED -> {
                    CameraPreviewContent(
                        defaultSaveToGallery = defaultSaveToGallery,
                        onPhotoCaptured = onPhotoCaptured,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewContent(
    defaultSaveToGallery: Boolean,
    onPhotoCaptured: (tempFilePath: String, saveToDeviceGallery: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var saveToGallery by remember(defaultSaveToGallery) { mutableStateOf(defaultSaveToGallery) }
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(lensFacing, lifecycleOwner) {
        errorMessage = null
        val provider = try {
            awaitCameraProvider(context)
        } catch (_: Throwable) {
            errorMessage = context.getString(StringsR.string.editor_camera_error_start)
            return@LaunchedEffect
        }
        cameraProviderRef = provider

        val preferredSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        val selector = when {
            provider.hasCamera(preferredSelector) -> preferredSelector
            provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
            provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
            else -> {
                errorMessage = context.getString(StringsR.string.editor_camera_error_unavailable)
                return@LaunchedEffect
            }
        }

        val preview = Preview.Builder().build().apply {
            setSurfaceProvider(mainExecutor) { request ->
                surfaceRequest = request
            }
        }
        val capture = ImageCapture.Builder()
            .setFlashMode(flashMode)
            .build()

        runCatching {
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            imageCapture = capture
        }.onFailure {
            errorMessage = context.getString(StringsR.string.editor_camera_error_preview)
        }
    }

    LaunchedEffect(flashMode, imageCapture) {
        imageCapture?.flashMode = flashMode
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                modifier = Modifier.fillMaxSize(),
            )
        }

        CameraTopControls(
            flashMode = flashMode,
            saveToGallery = saveToGallery,
            onToggleSaveToGallery = { saveToGallery = !saveToGallery },
            onClose = onDismiss,
            onCycleFlash = {
                flashMode = when (flashMode) {
                    ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                    else -> ImageCapture.FLASH_MODE_OFF
                }
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding(),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.errorContainer,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            CameraBottomControls(
                isCapturing = isCapturing,
                onSwitchCamera = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                        CameraSelector.LENS_FACING_FRONT
                    } else {
                        CameraSelector.LENS_FACING_BACK
                    }
                },
                onCapture = {
                    val capture = imageCapture ?: return@CameraBottomControls
                    if (isCapturing) return@CameraBottomControls
                    isCapturing = true
                    errorMessage = null
                    val cameraDir = File(context.cacheDir, "camera").apply {
                        if (!exists()) mkdirs()
                    }
                    val tempFile = File(cameraDir, "cap_${UUID.randomUUID()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                    capture.takePicture(
                        outputOptions,
                        mainExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                onPhotoCaptured(tempFile.absolutePath, saveToGallery)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                runCatching { tempFile.delete() }
                                errorMessage = context.getString(StringsR.string.editor_camera_error_capture)
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun CameraTopControls(
    flashMode: Int,
    saveToGallery: Boolean,
    onToggleSaveToGallery: () -> Unit,
    onClose: () -> Unit,
    onCycleFlash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flashIcon = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
        ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto
        else -> Icons.Rounded.FlashOff
    }
    val flashLabel = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> stringResource(StringsR.string.editor_camera_flash_on)
        ImageCapture.FLASH_MODE_AUTO -> stringResource(StringsR.string.editor_camera_flash_auto)
        else -> stringResource(StringsR.string.editor_camera_flash_off)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = onClose,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(StringsR.string.editor_camera_close_cd),
            )
        }
        Surface(
            onClick = onToggleSaveToGallery,
            shape = CircleShape,
            color = if (saveToGallery) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
            } else {
                Color.Black.copy(alpha = 0.45f)
            },
            contentColor = if (saveToGallery) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                Color.White
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (saveToGallery) Icons.Rounded.PhotoLibrary else Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (saveToGallery) {
                        stringResource(StringsR.string.editor_camera_save_gallery)
                    } else {
                        stringResource(StringsR.string.editor_camera_save_journal_only)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }
        FilledTonalIconButton(
            onClick = onCycleFlash,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
            ),
        ) {
            Icon(imageVector = flashIcon, contentDescription = flashLabel)
        }
    }
}

@Composable
private fun CameraBottomControls(
    isCapturing: Boolean,
    onSwitchCamera: () -> Unit,
    onCapture: () -> Unit,
) {
    val takePhotoCd = stringResource(StringsR.string.editor_camera_take_photo_cd)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.size(48.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .border(4.dp, Color.White, CircleShape)
                .semantics(mergeDescendants = true) {
                    contentDescription = takePhotoCd
                }
                .clickable(enabled = !isCapturing, role = Role.Button, onClick = onCapture),
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(if (isCapturing) Color.White.copy(alpha = 0.5f) else Color.White),
            )
        }
        FilledTonalIconButton(
            onClick = onSwitchCamera,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Cameraswitch,
                contentDescription = stringResource(StringsR.string.editor_camera_switch_cd),
            )
        }
    }
}

private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (throwable: Throwable) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(throwable)
                    }
                }
            },
            executor,
        )
    }
