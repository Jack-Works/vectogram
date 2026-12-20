package com.vectogram.core.design

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.vectogram.core.model.AttachmentType
import com.vectogram.core.model.AttachmentUploadRequest
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Privacy-safe attachment & camera capture controller using Android Storage Access Framework (SAF)
 * and system Camera intents via FileProvider — zero storage or camera runtime permissions required.
 */
@Stable
class SafMediaController internal constructor(
    private val launchPickMedia: () -> Unit,
    private val launchPickFile: () -> Unit,
    private val launchTakePhoto: () -> Unit,
    private val launchRecordVideo: () -> Unit,
    private val launchSaveDocument: (fileName: String, mimeType: String, onUriReady: (Uri) -> Unit) -> Unit,
) {
    fun pickVisualMediaSaf() = launchPickMedia()
    fun pickAnyFileSaf() = launchPickFile()
    fun takePhotoSafely() = launchTakePhoto()
    fun recordVideoSafely() = launchRecordVideo()
    fun saveDocumentViaSaf(fileName: String, mimeType: String, onUriReady: (Uri) -> Unit) =
        launchSaveDocument(fileName, mimeType, onUriReady)
}

@Composable
fun rememberSafMediaController(
    onAttachmentReady: (AttachmentUploadRequest) -> Unit,
): SafMediaController {
    val context = LocalContext.current
    val latestCallback by rememberUpdatedState(onAttachmentReady)
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var pendingSaveCallback by remember { mutableStateOf<((Uri) -> Unit)?>(null) }

    val openMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            latestCallback(buildAttachmentRequest(context, uri, forceFile = false))
        }
    }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            latestCallback(buildAttachmentRequest(context, uri, forceFile = true))
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCaptureUri
        val file = pendingCaptureFile
        if (success && uri != null) {
            latestCallback(
                AttachmentUploadRequest(
                    uriString = uri.toString(),
                    fileName = file?.name ?: "photo.jpg",
                    mimeType = "image/jpeg",
                    sizeBytes = file?.length() ?: 0L,
                    attachmentType = AttachmentType.IMAGE,
                ),
            )
        }
        pendingCaptureUri = null
        pendingCaptureFile = null
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
    ) { success ->
        val uri = pendingCaptureUri
        val file = pendingCaptureFile
        if (success && uri != null) {
            latestCallback(
                AttachmentUploadRequest(
                    uriString = uri.toString(),
                    fileName = file?.name ?: "video.mp4",
                    mimeType = "video/mp4",
                    sizeBytes = file?.length() ?: 0L,
                    attachmentType = AttachmentType.VIDEO,
                ),
            )
        }
        pendingCaptureUri = null
        pendingCaptureFile = null
    }

    var pendingCreateMime by remember { mutableStateOf("application/octet-stream") }
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        if (uri != null) {
            pendingSaveCallback?.invoke(uri)
        }
        pendingSaveCallback = null
    }

    return remember(context) {
        SafMediaController(
            launchPickMedia = {
                openMediaLauncher.launch(arrayOf("image/*", "video/*"))
            },
            launchPickFile = {
                openFileLauncher.launch(arrayOf("*/*"))
            },
            launchTakePhoto = {
                val file = createTempCaptureFile(context, "IMG_", ".jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                pendingCaptureFile = file
                pendingCaptureUri = uri
                takePictureLauncher.launch(uri)
            },
            launchRecordVideo = {
                val file = createTempCaptureFile(context, "VID_", ".mp4")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                pendingCaptureFile = file
                pendingCaptureUri = uri
                captureVideoLauncher.launch(uri)
            },
            launchSaveDocument = { fileName, mimeType, onUriReady ->
                pendingCreateMime = mimeType
                pendingSaveCallback = onUriReady
                createDocumentLauncher.launch(fileName)
            },
        )
    }
}

private fun createTempCaptureFile(context: Context, prefix: String, suffix: String): File {
    val dir = File(context.cacheDir, "captures").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return File(dir, "$prefix$stamp$suffix")
}

private fun buildAttachmentRequest(
    context: Context,
    uri: Uri,
    forceFile: Boolean,
): AttachmentUploadRequest {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    var name = "attachment"
    var size = 0L
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
    val type = when {
        forceFile -> AttachmentType.FILE
        mime.startsWith("image/") -> AttachmentType.IMAGE
        mime.startsWith("video/") -> AttachmentType.VIDEO
        mime.startsWith("audio/") -> AttachmentType.AUDIO
        else -> AttachmentType.FILE
    }
    return AttachmentUploadRequest(
        uriString = uri.toString(),
        fileName = name,
        mimeType = mime,
        sizeBytes = size,
        attachmentType = type,
    )
}
