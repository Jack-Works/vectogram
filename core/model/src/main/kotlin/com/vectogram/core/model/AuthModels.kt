package com.vectogram.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class InitialSyncStage {
    CONNECTING,
    FETCHING_KEYS,
    SYNCING_ROOMS,
    DECRYPTING_TIMELINES,
    COMPLETED,
}

@Serializable
enum class RecoveryState {
    UNKNOWN,
    ENABLED,
    DISABLED,
    INCOMPLETE,
}

@Serializable
data class UserSession(
    val userId: String,
    val displayName: String,
    val avatarMxcUrl: String? = null,
    val resolvedAvatarUrl: String? = null,
    val homeserverUrl: String,
    val deviceId: String,
    val isVerified: Boolean = false,
    val recoveryState: RecoveryState = RecoveryState.UNKNOWN,
)

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object LoggedOut : AuthSessionState
    data class SyncingInitial(
        val progress: Float,
        val stage: InitialSyncStage,
        val syncedRooms: Int = 0,
        val homeserver: String = "",
    ) : AuthSessionState
    data class Ready(val session: UserSession) : AuthSessionState
}

sealed interface LoginResult {
    data class Success(val session: UserSession) : LoginResult
    data class Error(val message: String) : LoginResult
}

@Serializable
data class SasEmoji(
    val symbol: String,
    val description: String,
)

sealed interface VerificationState {
    data object Idle : VerificationState
    data class Requested(
        val flowId: String,
        val otherUserId: String,
        val otherDeviceId: String? = null,
        val isIncoming: Boolean,
    ) : VerificationState
    data class Ready(val flowId: String) : VerificationState
    data class ShowingSas(
        val flowId: String,
        val emojis: List<SasEmoji>,
        val decimals: List<Int> = emptyList(),
    ) : VerificationState
    data class WaitingForOther(val flowId: String) : VerificationState
    data object Completed : VerificationState
    data class Cancelled(val reason: String) : VerificationState
    data class Failed(val message: String) : VerificationState
}
