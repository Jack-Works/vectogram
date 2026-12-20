package com.vectogram.feature.auth

import com.vectogram.core.model.AppLanguage
import com.vectogram.core.model.AppThemeMode
import com.vectogram.core.model.AttachmentUploadRequest
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.CreateRoomRequest
import com.vectogram.core.model.DownloadProgress
import com.vectogram.core.model.InitialSyncStage
import com.vectogram.core.model.LoginResult
import com.vectogram.core.model.MatrixClientRepository
import com.vectogram.core.model.MatrixUserProfile
import com.vectogram.core.model.PreferencesRepository
import com.vectogram.core.model.RecoveryState
import com.vectogram.core.model.RoomSummary
import com.vectogram.core.model.SasEmoji
import com.vectogram.core.model.StickerItem
import com.vectogram.core.model.StickerPack
import com.vectogram.core.model.TimelineMessage
import com.vectogram.core.model.UserPreferences
import com.vectogram.core.model.UserSession
import com.vectogram.core.model.VerificationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeMatrix: FakeMatrixClientRepository
    private lateinit var fakePrefs: FakePreferencesRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        fakeMatrix = FakeMatrixClientRepository()
        fakePrefs = FakePreferencesRepository()
        viewModel = AuthViewModel(fakeMatrix, fakePrefs)
    }

    @Test
    fun selectPresetHomeserver_discoversServerSuccessfully() = runTest {
        fakeMatrix.discoverResult = Result.success("https://matrix-client.mozilla.org")

        viewModel.selectPresetHomeserver("mozilla.org")
        advanceUntilIdle()

        val state = viewModel.loginState.value
        assertEquals("mozilla.org", state.homeserver)
        assertEquals("https://matrix-client.mozilla.org", state.discoveredHomeserver)
        assertNull(state.homeserverError)
        assertFalse(state.isDiscoveringHomeserver)
        assertEquals("mozilla.org", fakeMatrix.lastDiscoveredInput)
    }

    @Test
    fun discoverHomeserver_failureSetsErrorAndClearsDiscoveredUrl() = runTest {
        fakeMatrix.discoverResult = Result.failure(IllegalStateException("Well-known lookup failed"))

        viewModel.onHomeserverChanged("invalid.example")
        viewModel.discoverHomeserver()
        advanceUntilIdle()

        val state = viewModel.loginState.value
        assertNull(state.discoveredHomeserver)
        assertEquals("Well-known lookup failed", state.homeserverError)
        assertFalse(state.isDiscoveringHomeserver)
    }

    @Test
    fun loginWithPassword_successClearsPasswordAndStartsInitialSync() = runTest {
        fakeMatrix.discoverResult = Result.success("https://matrix-client.matrix.org")
        val session = UserSession(
            userId = "@alice:matrix.org",
            displayName = "Alice",
            homeserverUrl = "https://matrix-client.matrix.org",
            deviceId = "DEV123",
            isVerified = false,
            recoveryState = RecoveryState.DISABLED,
        )
        fakeMatrix.loginResult = LoginResult.Success(session)

        viewModel.selectPresetHomeserver("matrix.org")
        viewModel.onUsernameChanged("alice")
        viewModel.onPasswordChanged("super-secret")
        advanceUntilIdle()

        assertTrue(viewModel.loginState.value.canSubmit)

        viewModel.loginWithPassword()
        advanceUntilIdle()

        val loginState = viewModel.loginState.value
        assertFalse(loginState.isLoggingIn)
        assertNull(loginState.loginError)
        assertEquals("", loginState.password)
        assertEquals("https://matrix-client.matrix.org", fakeMatrix.lastLoginHomeserver)
        assertEquals("alice", fakeMatrix.lastLoginUsername)
        assertEquals(1, fakeMatrix.initialSyncStartCount)
        assertTrue(viewModel.authState.value is AuthSessionState.SyncingInitial)
    }

    @Test
    fun loginWithPassword_errorSurfacesMessageAndPreservesInput() = runTest {
        fakeMatrix.loginResult = LoginResult.Error("Invalid username or password")

        viewModel.onHomeserverChanged("envs.net")
        viewModel.onUsernameChanged("@bob:envs.net")
        viewModel.onPasswordChanged("wrongpass")
        viewModel.loginWithPassword()
        advanceUntilIdle()

        val state = viewModel.loginState.value
        assertFalse(state.isLoggingIn)
        assertEquals("Invalid username or password", state.loginError)
        assertEquals("wrongpass", state.password)
        assertEquals(0, fakeMatrix.initialSyncStartCount)
    }

    @Test
    fun cycleThemeMode_cyclesThroughWhiteDarkGrayPureBlack() = runTest {
        assertEquals(AppThemeMode.WHITE, viewModel.preferences.value.themeMode)

        viewModel.cycleThemeMode()
        advanceUntilIdle()
        assertEquals(AppThemeMode.DARK_GRAY, viewModel.preferences.value.themeMode)

        viewModel.cycleThemeMode()
        advanceUntilIdle()
        assertEquals(AppThemeMode.PURE_BLACK, viewModel.preferences.value.themeMode)

        viewModel.cycleThemeMode()
        advanceUntilIdle()
        assertEquals(AppThemeMode.WHITE, viewModel.preferences.value.themeMode)
    }

    @Test
    fun setLanguage_updatesPreferences() = runTest {
        viewModel.setLanguage(AppLanguage.ZH_TW)
        advanceUntilIdle()
        assertEquals(AppLanguage.ZH_TW, viewModel.preferences.value.language)
    }

    @Test
    fun recoverKeys_successMarksRecoveredClearsInputAndRefreshesSecurityStatus() = runTest {
        fakeMatrix.recoverKeysResult = Result.success(Unit)

        viewModel.onRecoveryKeyInputChanged("  EsTc 1234 ABCD 5678  ")
        viewModel.recoverKeys()
        advanceUntilIdle()

        val secState = viewModel.securityState.value
        assertFalse(secState.isRecovering)
        assertTrue(secState.recoverySuccess)
        assertEquals("", secState.recoveryKeyInput)
        assertNull(secState.errorMessage)
        assertEquals("EsTc 1234 ABCD 5678", fakeMatrix.lastRecoveryKeySubmitted)
        assertEquals(1, fakeMatrix.refreshSecurityStatusCount)
    }

    @Test
    fun recoverKeys_failureSetsErrorMessage() = runTest {
        fakeMatrix.recoverKeysResult = Result.failure(IllegalArgumentException("Bad recovery key"))

        viewModel.onRecoveryKeyInputChanged("INVALID")
        viewModel.recoverKeys()
        advanceUntilIdle()

        val secState = viewModel.securityState.value
        assertFalse(secState.isRecovering)
        assertFalse(secState.recoverySuccess)
        assertEquals("Bad recovery key", secState.errorMessage)
        assertEquals("INVALID", secState.recoveryKeyInput)
    }

    @Test
    fun createAndResetRecoveryKey_exposesGeneratedKeyAndSupportsDismiss() = runTest {
        fakeMatrix.createRecoveryKeyResult = Result.success("EsTc NEW1 KEY2 3456")
        viewModel.createRecoveryKey()
        advanceUntilIdle()

        assertEquals("EsTc NEW1 KEY2 3456", viewModel.securityState.value.generatedRecoveryKey)
        assertEquals(1, fakeMatrix.refreshSecurityStatusCount)

        viewModel.dismissGeneratedRecoveryKey()
        assertNull(viewModel.securityState.value.generatedRecoveryKey)

        fakeMatrix.resetRecoveryKeyResult = Result.success("EsTc RST9 KEY8 7654")
        viewModel.resetRecoveryKey()
        advanceUntilIdle()

        assertEquals("EsTc RST9 KEY8 7654", viewModel.securityState.value.generatedRecoveryKey)
        assertEquals(2, fakeMatrix.refreshSecurityStatusCount)
    }

    @Test
    fun crossVerification_fullSasHappyPathTransitionsAndRefreshesStatus() = runTest {
        assertEquals(VerificationState.Idle, viewModel.verificationState.value)

        // 1. Request self-verification
        viewModel.requestSelfVerification()
        advanceUntilIdle()
        val requested = viewModel.verificationState.value as VerificationState.Requested
        assertEquals("flow-self-1", requested.flowId)
        assertFalse(requested.isIncoming)

        // 2. Accept verification
        viewModel.acceptVerification(requested.flowId)
        advanceUntilIdle()
        val ready = viewModel.verificationState.value as VerificationState.Ready
        assertEquals("flow-self-1", ready.flowId)

        // 3. Start SAS verification -> 7 emojis + 3 decimals
        viewModel.startSasVerification(ready.flowId)
        advanceUntilIdle()
        val sas = viewModel.verificationState.value as VerificationState.ShowingSas
        assertEquals("flow-self-1", sas.flowId)
        assertEquals(7, sas.emojis.size)
        assertEquals(listOf(1234, 5678, 9012), sas.decimals)

        // 4. Confirm SAS match -> WaitingForOther -> Completed
        viewModel.confirmSasMatch(sas.flowId)
        advanceUntilIdle()
        assertEquals(
            VerificationState.WaitingForOther(sas.flowId),
            viewModel.verificationState.value,
        )

        fakeMatrix.emitVerificationCompleted()
        advanceUntilIdle()
        assertEquals(VerificationState.Completed, viewModel.verificationState.value)
        assertEquals(1, fakeMatrix.refreshSecurityStatusCount)

        // 5. Clear state returns to Idle
        viewModel.clearVerificationState()
        assertEquals(VerificationState.Idle, viewModel.verificationState.value)
    }

    @Test
    fun crossVerification_mismatchAndCancelTransitionToCancelled() = runTest {
        viewModel.requestUserVerification("@bob:matrix.org")
        advanceUntilIdle()
        val requested = viewModel.verificationState.value as VerificationState.Requested
        assertEquals("@bob:matrix.org", requested.otherUserId)

        viewModel.acceptVerification(requested.flowId)
        advanceUntilIdle()
        viewModel.startSasVerification(requested.flowId)
        advanceUntilIdle()

        viewModel.mismatchSas(requested.flowId)
        advanceUntilIdle()
        val cancelled = viewModel.verificationState.value as VerificationState.Cancelled
        assertEquals("m.mismatched_sas", cancelled.reason)

        viewModel.clearVerificationState()
        assertEquals(VerificationState.Idle, viewModel.verificationState.value)

        viewModel.requestSelfVerification()
        advanceUntilIdle()
        val secondFlow = (viewModel.verificationState.value as VerificationState.Requested).flowId
        viewModel.cancelVerification(secondFlow)
        advanceUntilIdle()
        val userCancelled = viewModel.verificationState.value as VerificationState.Cancelled
        assertEquals("m.user", userCancelled.reason)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakePreferencesRepository : PreferencesRepository {
    private val _preferences = MutableStateFlow(UserPreferences())
    override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    override suspend fun setThemeMode(mode: AppThemeMode) {
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    override suspend fun setLanguage(language: AppLanguage) {
        _preferences.value = _preferences.value.copy(language = language)
    }

    override suspend fun setTelegramBotToken(token: String) {
        _preferences.value = _preferences.value.copy(telegramBotToken = token)
    }

    override suspend fun setPreferSafPicker(enabled: Boolean) {
        _preferences.value = _preferences.value.copy(preferSafPicker = enabled)
    }

    override suspend fun setAutoDownloadImages(enabled: Boolean) {
        _preferences.value = _preferences.value.copy(autoDownloadImages = enabled)
    }

    override suspend fun setSendByEnter(enabled: Boolean) {
        _preferences.value = _preferences.value.copy(sendByEnter = enabled)
    }
}

private class FakeMatrixClientRepository : MatrixClientRepository {
    private val _authState = MutableStateFlow<AuthSessionState>(AuthSessionState.LoggedOut)
    override val authState: StateFlow<AuthSessionState> = _authState.asStateFlow()

    private val _verificationState = MutableStateFlow<VerificationState>(VerificationState.Idle)
    override val verificationState: StateFlow<VerificationState> = _verificationState.asStateFlow()

    private val _rooms = MutableStateFlow<List<RoomSummary>>(emptyList())
    override val rooms: StateFlow<List<RoomSummary>> = _rooms.asStateFlow()

    var discoverResult: Result<String> = Result.success("https://matrix.org")
    var loginResult: LoginResult = LoginResult.Error("Unconfigured")
    var recoverKeysResult: Result<Unit> = Result.success(Unit)
    var createRecoveryKeyResult: Result<String> = Result.success("EsTc 0000")
    var resetRecoveryKeyResult: Result<String> = Result.success("EsTc 1111")

    var lastDiscoveredInput: String? = null
    var lastLoginHomeserver: String? = null
    var lastLoginUsername: String? = null
    var lastRecoveryKeySubmitted: String? = null
    var initialSyncStartCount: Int = 0
    var refreshSecurityStatusCount: Int = 0

    override suspend fun restoreSession(): Boolean = false

    override suspend fun discoverHomeserver(input: String): Result<String> {
        lastDiscoveredInput = input
        return discoverResult
    }

    override suspend fun loginWithPassword(
        homeserver: String,
        username: String,
        password: String,
    ): LoginResult {
        lastLoginHomeserver = homeserver
        lastLoginUsername = username
        return loginResult
    }

    override suspend fun logout() {
        _authState.value = AuthSessionState.LoggedOut
    }

    override suspend fun startInitialSync() {
        initialSyncStartCount++
        _authState.value = AuthSessionState.SyncingInitial(
            progress = 0.25f,
            stage = InitialSyncStage.FETCHING_KEYS,
            syncedRooms = 0,
            homeserver = lastLoginHomeserver.orEmpty(),
        )
    }

    override suspend fun recoverKeys(recoveryKey: String): Result<Unit> {
        lastRecoveryKeySubmitted = recoveryKey
        return recoverKeysResult
    }

    override suspend fun createRecoveryKey(): Result<String> = createRecoveryKeyResult

    override suspend fun resetRecoveryKey(): Result<String> = resetRecoveryKeyResult

    override suspend fun refreshSecurityStatus(): Result<Unit> {
        refreshSecurityStatusCount++
        return Result.success(Unit)
    }

    override suspend fun requestSelfVerification(): Result<Unit> {
        _verificationState.value = VerificationState.Requested(
            flowId = "flow-self-1",
            otherUserId = "@alice:matrix.org",
            otherDeviceId = "OTHER_DEV",
            isIncoming = false,
        )
        return Result.success(Unit)
    }

    override suspend fun requestUserVerification(userId: String): Result<Unit> {
        _verificationState.value = VerificationState.Requested(
            flowId = "flow-user-1",
            otherUserId = userId,
            otherDeviceId = null,
            isIncoming = false,
        )
        return Result.success(Unit)
    }

    override suspend fun acceptVerification(flowId: String): Result<Unit> {
        _verificationState.value = VerificationState.Ready(flowId = flowId)
        return Result.success(Unit)
    }

    override suspend fun startSasVerification(flowId: String): Result<Unit> {
        _verificationState.value = VerificationState.ShowingSas(
            flowId = flowId,
            emojis = listOf(
                SasEmoji("🐶", "Dog"),
                SasEmoji("🐱", "Cat"),
                SasEmoji("🦁", "Lion"),
                SasEmoji("🐴", "Horse"),
                SasEmoji("🦄", "Unicorn"),
                SasEmoji("🐷", "Pig"),
                SasEmoji("🐘", "Elephant"),
            ),
            decimals = listOf(1234, 5678, 9012),
        )
        return Result.success(Unit)
    }

    override suspend fun confirmSasMatch(flowId: String): Result<Unit> {
        _verificationState.value = VerificationState.WaitingForOther(flowId = flowId)
        return Result.success(Unit)
    }

    override suspend fun mismatchSas(flowId: String): Result<Unit> {
        _verificationState.value = VerificationState.Cancelled(reason = "m.mismatched_sas")
        return Result.success(Unit)
    }

    override suspend fun cancelVerification(flowId: String): Result<Unit> {
        _verificationState.value = VerificationState.Cancelled(reason = "m.user")
        return Result.success(Unit)
    }

    override fun clearVerificationState() {
        _verificationState.value = VerificationState.Idle
    }

    fun emitVerificationCompleted() {
        _verificationState.value = VerificationState.Completed
    }

    override suspend fun searchUsers(query: String, limit: Int): Result<List<MatrixUserProfile>> =
        Result.success(emptyList())

    override suspend fun createOrOpenDirectChat(userId: String): Result<String> =
        Result.success("!direct:matrix.org")

    override suspend fun createGroupRoom(request: CreateRoomRequest): Result<String> =
        Result.success("!group:matrix.org")

    override suspend fun openSavedMessagesRoom(): Result<String> =
        Result.success("!saved:matrix.org")

    override suspend fun toggleRoomPinned(roomId: String): Result<Unit> = Result.success(Unit)
    override suspend fun toggleRoomMuted(roomId: String): Result<Unit> = Result.success(Unit)
    override suspend fun leaveRoom(roomId: String): Result<Unit> = Result.success(Unit)
    override fun observeRoom(roomId: String): Flow<RoomSummary?> = emptyFlow()
    override fun observeTimeline(roomId: String): Flow<List<TimelineMessage>> = emptyFlow()
    override suspend fun loadOlderMessages(roomId: String, pageSize: Int): Result<Boolean> =
        Result.success(false)
    override suspend fun markRoomAsRead(roomId: String, eventId: String?) = Unit
    override suspend fun saveDraft(roomId: String, text: String) = Unit
    override suspend fun sendTextMessage(
        roomId: String,
        plainText: String,
        formattedHtml: String?,
        replyToEventId: String?,
    ): Result<Unit> = Result.success(Unit)
    override suspend fun editMessage(
        roomId: String,
        eventId: String,
        newPlainText: String,
        newFormattedHtml: String?,
    ): Result<Unit> = Result.success(Unit)
    override suspend fun redactMessage(
        roomId: String,
        eventId: String,
        reason: String?,
    ): Result<Unit> = Result.success(Unit)
    override suspend fun toggleReaction(
        roomId: String,
        eventId: String,
        emoji: String,
    ): Result<Unit> = Result.success(Unit)
    override suspend fun sendAttachment(
        roomId: String,
        request: AttachmentUploadRequest,
        replyToEventId: String?,
    ): Result<Unit> = Result.success(Unit)
    override suspend fun sendSticker(
        roomId: String,
        sticker: StickerItem,
        replyToEventId: String?,
    ): Result<Unit> = Result.success(Unit)
    override suspend fun uploadMediaBytes(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Result<String> = Result.success("mxc://matrix.org/test")
    override fun downloadMedia(
        mxcUrl: String,
        suggestedFileName: String,
        mimeType: String?,
    ): Flow<DownloadProgress> = emptyFlow()
    override fun resolveMxcUrl(mxcUrl: String?, width: Int?, height: Int?): String? = null
    override suspend fun getAccountData(eventType: String): Result<String?> = Result.success(null)
    override suspend fun setAccountData(eventType: String, jsonContent: String): Result<Unit> =
        Result.success(Unit)
    override suspend fun getRoomImagePacks(roomId: String): Result<List<StickerPack>> =
        Result.success(emptyList())
}
