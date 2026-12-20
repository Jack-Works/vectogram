package com.vectogram.core.model

import kotlinx.serialization.Serializable

@Serializable
data class RoomSummary(
    val roomId: String,
    val name: String,
    val avatarMxcUrl: String? = null,
    val resolvedAvatarUrl: String? = null,
    val topic: String? = null,
    val isDirect: Boolean = false,
    val isEncrypted: Boolean = false,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isSavedMessages: Boolean = false,
    val unreadCount: Int = 0,
    val highlightCount: Int = 0,
    val memberCount: Int = 1,
    val lastMessagePreview: String = "",
    val lastMessageSender: String? = null,
    val lastMessageTimestamp: Long = 0L,
    val lastMessageStatus: DeliveryStatus = DeliveryStatus.SENT,
    val isLastMessageFromMe: Boolean = false,
    val draftText: String? = null,
    val directUserId: String? = null,
    val isOnline: Boolean = false,
)

@Serializable
data class MatrixUserProfile(
    val userId: String,
    val displayName: String,
    val avatarMxcUrl: String? = null,
    val resolvedAvatarUrl: String? = null,
)

@Serializable
data class CreateRoomRequest(
    val name: String,
    val topic: String = "",
    val inviteUserIds: List<String> = emptyList(),
    val isDirect: Boolean = false,
    val isEncrypted: Boolean = true,
    val isPublic: Boolean = false,
)

@Serializable
data class RoomMemberProfile(
    val userId: String,
    val displayName: String,
    val avatarMxcUrl: String? = null,
    val resolvedAvatarUrl: String? = null,
    val powerLevel: Long = 0L,
    val isOwner: Boolean = false,
    val isAdmin: Boolean = false,
    val membership: String = "join",
)

@Serializable
data class RoomDetails(
    val summary: RoomSummary,
    val canonicalAlias: String? = null,
    val members: List<RoomMemberProfile> = emptyList(),
)
