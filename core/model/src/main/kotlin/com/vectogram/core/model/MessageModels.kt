package com.vectogram.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeliveryStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED,
}

@Serializable
enum class AttachmentType {
    IMAGE,
    VIDEO,
    AUDIO,
    VOICE,
    FILE,
}

@Serializable
data class AttachmentUploadRequest(
    val uriString: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null,
    val attachmentType: AttachmentType,
    val caption: String? = null,
)

sealed interface DownloadProgress {
    data object Idle : DownloadProgress
    data class Downloading(val progress: Float) : DownloadProgress
    data class Downloaded(val localFilePath: String, val mimeType: String?) : DownloadProgress
    data class Failed(val message: String) : DownloadProgress
}

@Serializable
data class ReplyPreview(
    val eventId: String,
    val senderId: String,
    val senderName: String,
    val bodyPreview: String,
    val thumbnailUrl: String? = null,
    val isSticker: Boolean = false,
)

@Serializable
data class ReactionItem(
    val key: String,
    val count: Int,
    val isSentByMe: Boolean,
    val senderIds: List<String> = emptyList(),
)

sealed interface MessageKind {
    data class Text(
        val body: String,
        val formattedHtml: String? = null,
    ) : MessageKind

    data class Image(
        val body: String,
        val mxcUrl: String,
        val resolvedUrl: String? = null,
        val thumbnailUrl: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val mimeType: String? = null,
        val sizeBytes: Long? = null,
        val localPath: String? = null,
    ) : MessageKind

    data class Video(
        val body: String,
        val mxcUrl: String,
        val resolvedUrl: String? = null,
        val thumbnailUrl: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val durationMs: Long? = null,
        val mimeType: String? = null,
        val sizeBytes: Long? = null,
        val localPath: String? = null,
    ) : MessageKind

    data class Audio(
        val body: String,
        val mxcUrl: String,
        val resolvedUrl: String? = null,
        val durationMs: Long? = null,
        val mimeType: String? = null,
        val sizeBytes: Long? = null,
        val isVoice: Boolean = false,
        val waveform: List<Int> = emptyList(),
        val localPath: String? = null,
    ) : MessageKind

    data class File(
        val fileName: String,
        val mxcUrl: String,
        val resolvedUrl: String? = null,
        val mimeType: String? = null,
        val sizeBytes: Long? = null,
        val localPath: String? = null,
    ) : MessageKind

    data class Sticker(
        val body: String,
        val mxcUrl: String,
        val resolvedUrl: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val mimeType: String? = null,
        val emoji: String? = null,
        val packInfo: StickerPackRef? = null,
    ) : MessageKind

    data class Notice(val body: String) : MessageKind
    data object Redacted : MessageKind
    data class UnableToDecrypt(val sessionId: String? = null) : MessageKind
}

data class TimelineMessage(
    val eventId: String,
    val transactionId: String? = null,
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatarUrl: String? = null,
    val isMine: Boolean,
    val timestamp: Long,
    val kind: MessageKind,
    val replyTo: ReplyPreview? = null,
    val reactions: List<ReactionItem> = emptyList(),
    val status: DeliveryStatus = DeliveryStatus.SENT,
    val isEdited: Boolean = false,
    val canEdit: Boolean = false,
    val canRedact: Boolean = false,
)
