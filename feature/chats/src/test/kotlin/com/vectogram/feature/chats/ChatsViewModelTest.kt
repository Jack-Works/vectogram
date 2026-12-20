package com.vectogram.feature.chats

import com.vectogram.core.model.AppLanguage
import com.vectogram.core.model.AppThemeMode
import com.vectogram.core.model.AttachmentUploadRequest
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.CreateRoomRequest
import com.vectogram.core.model.DownloadProgress
import com.vectogram.core.model.LoginResult
import com.vectogram.core.model.MatrixClientRepository
import com.vectogram.core.model.MatrixUserProfile
import com.vectogram.core.model.PreferencesRepository
import com.vectogram.core.model.RoomSummary
import com.vectogram.core.model.StickerDiscoveryResult
import com.vectogram.core.model.StickerItem
import com.vectogram.core.model.StickerPack
import com.vectogram.core.model.StickerPackRef
import com.vectogram.core.model.StickerRepository
import com.vectogram.core.model.TimelineMessage
import com.vectogram.core.model.UserPreferences
import com.vectogram.core.model.UserSession
import com.vectogram.core.model.VerificationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var matrixRepo: FakeMatrixClientRepository
    private lateinit var prefsRepo: FakePreferencesRepository
    private lateinit var stickerRepo: FakeStickerRepository
    private lateinit var viewModel: ChatsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        matrixRepo = FakeMatrixClientRepository()
        prefsRepo = FakePreferencesRepository()
        stickerRepo = FakeStickerRepository()
        viewModel = ChatsViewModel(
            matrixRepository = matrixRepo,
            preferencesRepository = prefsRepo,
            stickerRepository = stickerRepo,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rooms are sorted with pinned first then timestamp descending`() = runTest(testDispatcher) {
        matrixRepo.rooms.value = listOf(
            RoomSummary(roomId = "!r1:m", name = "Old Unpinned", isPinned = false, lastMessageTimestamp = 100L),
            RoomSummary(roomId = "!r2:m", name = "Pinned Older", isPinned = true, lastMessageTimestamp = 200L),
            RoomSummary(roomId = "!r3:m", name = "Newest Unpinned", isPinned = false, lastMessageTimestamp = 500L),
            RoomSummary(roomId = "!r4:m", name = "Pinned Newer", isPinned = true, lastMessageTimestamp = 400L),
        )
        advanceUntilIdle()

        val orderedIds = viewModel.uiState.value.rooms.map { it.roomId }
        assertEquals(listOf("!r4:m", "!r2:m", "!r3:m", "!r1:m"), orderedIds)

        // Pinning r1 moves it into pinned section sorted by timestamp
        viewModel.togglePin("!r1:m")
        advanceUntilIdle()

        val afterPinIds = viewModel.uiState.value.rooms.map { it.roomId }
        assertEquals(listOf("!r4:m", "!r2:m", "!r1:m", "!r3:m"), afterPinIds)
    }

    @Test
    fun `inline search filters local rooms immediately and debounces remote user search by 300ms`() =
        runTest(testDispatcher) {
            matrixRepo.rooms.value = listOf(
                RoomSummary(
                    roomId = "!alice:m",
                    name = "Alice Chen",
                    directUserId = "@alice:matrix.org",
                    lastMessagePreview = "See you at lunch",
                    lastMessageTimestamp = 300L,
                ),
                RoomSummary(
                    roomId = "!dev:m",
                    name = "Vectogram Dev",
                    topic = "Rust SDK discussions",
                    lastMessagePreview = "New build ready",
                    lastMessageTimestamp = 200L,
                ),
            )
            matrixRepo.directoryUsers = listOf(
                MatrixUserProfile(userId = "@alice:matrix.org", displayName = "Alice Chen"),
                MatrixUserProfile(userId = "@alex:matrix.org", displayName = "Alex Kim"),
                MatrixUserProfile(userId = "@bob:matrix.org", displayName = "Bob Lin"),
            )
            advanceUntilIdle()

            viewModel.onSearchActiveChange(true)
            viewModel.onSearchQueryChange("al")
            runCurrent()

            // Local filter is synchronous (matches Alice Chen)
            assertEquals(listOf("!alice:m"), viewModel.uiState.value.filteredRooms.map { it.roomId })
            // Remote search has not fired yet before 300ms
            assertEquals(0, matrixRepo.searchUsersCalls.size)
            assertTrue(viewModel.uiState.value.isSearchingUsers)

            // Typing again at 150ms cancels the earlier debounce
            advanceTimeBy(150L)
            viewModel.onSearchQueryChange("ali")
            runCurrent()
            assertEquals(0, matrixRepo.searchUsersCalls.size)

            // Advancing past 300ms executes only the latest query
            advanceTimeBy(300L)
            runCurrent()
            assertEquals(listOf("ali"), matrixRepo.searchUsersCalls)
            assertFalse(viewModel.uiState.value.isSearchingUsers)
            assertEquals(listOf("@alice:matrix.org"), viewModel.uiState.value.remoteUsers.map { it.userId })

            // Direct Matrix ID detection
            viewModel.onSearchQueryChange("@bob:matrix.org")
            runCurrent()
            assertEquals("@bob:matrix.org", viewModel.uiState.value.directConnectUserId)

            // Deactivating search clears query and remote users
            viewModel.onSearchActiveChange(false)
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isSearchActive)
            assertEquals("", viewModel.uiState.value.searchQuery)
            assertTrue(viewModel.uiState.value.remoteUsers.isEmpty())
            assertNull(viewModel.uiState.value.directConnectUserId)
        }

    @Test
    fun `new group form tracks fields, member selection, creation and reset`() = runTest(testDispatcher) {
        val alice = MatrixUserProfile(userId = "@alice:matrix.org", displayName = "Alice")
        val bob = MatrixUserProfile(userId = "@bob:matrix.org", displayName = "Bob")
        matrixRepo.directoryUsers = listOf(alice, bob)

        assertFalse(viewModel.uiState.value.newGroupForm.canCreate)
        assertTrue(viewModel.uiState.value.newGroupForm.isEncrypted)

        viewModel.onGroupNameChange("Matrix Friends")
        viewModel.onGroupTopicChange("Weekend planning")
        viewModel.onGroupEncryptedChange(false)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.newGroupForm.canCreate)
        assertFalse(viewModel.uiState.value.newGroupForm.isEncrypted)

        // Search and select members
        viewModel.onGroupMemberQueryChange("ali")
        advanceTimeBy(350L)
        runCurrent()
        assertEquals(listOf(alice), viewModel.uiState.value.newGroupForm.memberSearchResults)

        viewModel.toggleGroupMember(alice)
        viewModel.addGroupMemberById("@charlie:example.org")
        advanceUntilIdle()
        assertEquals(
            listOf("@alice:matrix.org", "@charlie:example.org"),
            viewModel.uiState.value.newGroupForm.selectedMembers.map { it.userId },
        )

        // Toggle existing member removes it
        viewModel.toggleGroupMember(alice)
        advanceUntilIdle()
        assertEquals(
            listOf("@charlie:example.org"),
            viewModel.uiState.value.newGroupForm.selectedMembers.map { it.userId },
        )

        // Create group submits expected request and resets form
        var createdRoomId: String? = null
        viewModel.createGroup { createdRoomId = it }
        advanceUntilIdle()

        assertEquals("!created_group:matrix.org", createdRoomId)
        val submitted = matrixRepo.lastCreatedGroupRequest
        assertEquals("Matrix Friends", submitted?.name)
        assertEquals("Weekend planning", submitted?.topic)
        assertEquals(listOf("@charlie:example.org"), submitted?.inviteUserIds)
        assertEquals(false, submitted?.isEncrypted)

        // Form is reset after successful creation
        assertEquals("", viewModel.uiState.value.newGroupForm.name)
        assertTrue(viewModel.uiState.value.newGroupForm.selectedMembers.isEmpty())
        assertTrue(viewModel.uiState.value.newGroupForm.isEncrypted)
    }

    @Test
    fun `new group creation failure preserves form and exposes error message`() = runTest(testDispatcher) {
        matrixRepo.createGroupError = IllegalStateException("Server rejected room creation")
        viewModel.onGroupNameChange("Fail Room")
        advanceUntilIdle()

        var callbackInvoked = false
        viewModel.createGroup { callbackInvoked = true }
        advanceUntilIdle()

        assertFalse(callbackInvoked)
        assertFalse(viewModel.uiState.value.newGroupForm.isCreating)
        assertEquals("Fail Room", viewModel.uiState.value.newGroupForm.name)
        assertEquals("Server rejected room creation", viewModel.uiState.value.newGroupForm.errorMessage)
    }

    @Test
    fun `theme cycling rotates white to dark gray to pure black and back`() = runTest(testDispatcher) {
        assertEquals(AppThemeMode.WHITE, viewModel.uiState.value.preferences.themeMode)

        viewModel.cycleThemeMode()
        advanceUntilIdle()
        assertEquals(AppThemeMode.DARK_GRAY, viewModel.uiState.value.preferences.themeMode)

        viewModel.cycleThemeMode()
        advanceUntilIdle()
        assertEquals(AppThemeMode.PURE_BLACK, viewModel.uiState.value.preferences.themeMode)

        viewModel.cycleThemeMode()
        advanceUntilIdle()
        assertEquals(AppThemeMode.WHITE, viewModel.uiState.value.preferences.themeMode)
    }

    @Test
    fun `sticker pack discovery save and remove update uiState`() = runTest(testDispatcher) {
        val samplePack = StickerPack(
            shortName = "CatsPack",
            title = "Cute Cats",
            stickers = listOf(
                StickerItem(
                    id = "s1",
                    body = "cat_wave",
                    emoji = "🐱",
                    remoteUrl = "https://cdn.example/cat.webp",
                    packRef = StickerPackRef(shortName = "CatsPack", title = "Cute Cats"),
                ),
            ),
        )
        stickerRepo.packsByQuery["CatsPack"] = samplePack

        viewModel.onStickerQueryChange("CatsPack")
        viewModel.discoverStickerPack()
        advanceUntilIdle()

        val found = viewModel.uiState.value.stickerDiscovery as StickerPackDiscoveryUiState.Found
        assertEquals("CatsPack", found.pack.shortName)
        assertTrue(found.fromTelegramServer)

        viewModel.saveStickerPack(found.pack)
        advanceUntilIdle()
        assertEquals(listOf("CatsPack"), viewModel.uiState.value.savedStickerPacks.map { it.shortName })

        viewModel.removeStickerPack("CatsPack")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.savedStickerPacks.isEmpty())

        viewModel.discoverStickerPack("MissingPack")
        advanceUntilIdle()
        val notFound = viewModel.uiState.value.stickerDiscovery as StickerPackDiscoveryUiState.NotFound
        assertEquals("MissingPack", notFound.query)
    }

    @Test
    fun `isLikelyMatrixUserId validates format strictly`() {
        assertTrue(isLikelyMatrixUserId("@alice:matrix.org"))
        assertTrue(isLikelyMatrixUserId("  @bob_1:example.co.uk  "))
        assertFalse(isLikelyMatrixUserId("alice:matrix.org"))
        assertFalse(isLikelyMatrixUserId("@alice"))
        assertFalse(isLikelyMatrixUserId("@:matrix.org"))
        assertFalse(isLikelyMatrixUserId("@alice:"))
        assertFalse(isLikelyMatrixUserId("@alice bob:matrix.org"))
    }
}

private class FakeMatrixClientRepository : MatrixClientRepository {
    override val authState = MutableStateFlow<AuthSessionState>(
        AuthSessionState.Ready(
            UserSession(
                userId = "@me:matrix.org",
                displayName = "Me",
                homeserverUrl = "https://matrix.org",
                deviceId = "DEV001",
                isVerified = true,
            ),
        ),
    )
    override val verificationState = MutableStateFlow<VerificationState>(VerificationState.Idle)
    override val rooms = MutableStateFlow<List<RoomSummary>>(emptyList())

    var directoryUsers: List<MatrixUserProfile> = emptyList()
    val searchUsersCalls = mutableListOf<String>()
    var lastCreatedGroupRequest: CreateRoomRequest? = null
    var createGroupError: Throwable? = null

    override suspend fun restoreSession(): Boolean = true
    override suspend fun discoverHomeserver(input: String): Result<String> = Result.success(input)
    override suspend fun loginWithPassword(homeserver: String, username: String, password: String): LoginResult =
        LoginResult.Error("Not implemented")

    override suspend fun logout() {
        authState.value = AuthSessionState.LoggedOut
    }

    override suspend fun startInitialSync() = Unit
    override suspend fun recoverKeys(recoveryKey: String): Result<Unit> = Result.success(Unit)
    override suspend fun createRecoveryKey(): Result<String> = Result.success("KEY")
    override suspend fun resetRecoveryKey(): Result<String> = Result.success("KEY")
    override suspend fun refreshSecurityStatus(): Result<Unit> = Result.success(Unit)
    override suspend fun requestSelfVerification(): Result<Unit> = Result.success(Unit)
    override suspend fun requestUserVerification(userId: String): Result<Unit> = Result.success(Unit)
    override suspend fun acceptVerification(flowId: String): Result<Unit> = Result.success(Unit)
    override suspend fun startSasVerification(flowId: String): Result<Unit> = Result.success(Unit)
    override suspend fun confirmSasMatch(flowId: String): Result<Unit> = Result.success(Unit)
    override suspend fun mismatchSas(flowId: String): Result<Unit> = Result.success(Unit)
    override suspend fun cancelVerification(flowId: String): Result<Unit> = Result.success(Unit)
    override fun clearVerificationState() = Unit

    override suspend fun searchUsers(query: String, limit: Int): Result<List<MatrixUserProfile>> {
        searchUsersCalls += query
        val matched = directoryUsers.filter {
            it.displayName.contains(query, ignoreCase = true) ||
                it.userId.contains(query, ignoreCase = true)
        }.take(limit)
        return Result.success(matched)
    }

    override suspend fun createOrOpenDirectChat(userId: String): Result<String> =
        Result.success("!dm_${userId.removePrefix("@")}")

    override suspend fun createGroupRoom(request: CreateRoomRequest): Result<String> {
        createGroupError?.let { return Result.failure(it) }
        lastCreatedGroupRequest = request
        return Result.success("!created_group:matrix.org")
    }

    override suspend fun openSavedMessagesRoom(): Result<String> = Result.success("!saved:matrix.org")

    override suspend fun toggleRoomPinned(roomId: String): Result<Unit> {
        rooms.update { list ->
            list.map { if (it.roomId == roomId) it.copy(isPinned = !it.isPinned) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleRoomMuted(roomId: String): Result<Unit> {
        rooms.update { list ->
            list.map { if (it.roomId == roomId) it.copy(isMuted = !it.isMuted) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun leaveRoom(roomId: String): Result<Unit> {
        rooms.update { list -> list.filterNot { it.roomId == roomId } }
        return Result.success(Unit)
    }

    override fun observeRoom(roomId: String): Flow<RoomSummary?> =
        flowOf(rooms.value.firstOrNull { it.roomId == roomId })

    override fun observeTimeline(roomId: String): Flow<List<TimelineMessage>> = emptyFlow()
    override suspend fun loadOlderMessages(roomId: String, pageSize: Int): Result<Boolean> = Result.success(false)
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

    override suspend fun redactMessage(roomId: String, eventId: String, reason: String?): Result<Unit> =
        Result.success(Unit)

    override suspend fun toggleReaction(roomId: String, eventId: String, emoji: String): Result<Unit> =
        Result.success(Unit)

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

    override suspend fun uploadMediaBytes(bytes: ByteArray, fileName: String, mimeType: String): Result<String> =
        Result.success("mxc://matrix.org/test")

    override fun downloadMedia(mxcUrl: String, suggestedFileName: String, mimeType: String?): Flow<DownloadProgress> =
        flowOf(DownloadProgress.Idle)

    override fun resolveMxcUrl(mxcUrl: String?, width: Int?, height: Int?): String? = mxcUrl
    override suspend fun getAccountData(eventType: String): Result<String?> = Result.success(null)
    override suspend fun setAccountData(eventType: String, jsonContent: String): Result<Unit> = Result.success(Unit)
    override suspend fun getRoomImagePacks(roomId: String): Result<List<StickerPack>> = Result.success(emptyList())
}

private class FakePreferencesRepository : PreferencesRepository {
    private val _preferences = MutableStateFlow(UserPreferences())
    override val preferences: StateFlow<UserPreferences> = _preferences

    override suspend fun setThemeMode(mode: AppThemeMode) {
        _preferences.update { it.copy(themeMode = mode) }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        _preferences.update { it.copy(language = language) }
    }

    override suspend fun setTelegramBotToken(token: String) {
        _preferences.update { it.copy(telegramBotToken = token) }
    }

    override suspend fun setPreferSafPicker(enabled: Boolean) {
        _preferences.update { it.copy(preferSafPicker = enabled) }
    }

    override suspend fun setAutoDownloadImages(enabled: Boolean) {
        _preferences.update { it.copy(autoDownloadImages = enabled) }
    }

    override suspend fun setSendByEnter(enabled: Boolean) {
        _preferences.update { it.copy(sendByEnter = enabled) }
    }
}

private class FakeStickerRepository : StickerRepository {
    private val _savedPacks = MutableStateFlow<List<StickerPack>>(emptyList())
    override val savedPacks: StateFlow<List<StickerPack>> = _savedPacks
    override val favoriteStickers = MutableStateFlow<List<StickerItem>>(emptyList())
    override val recentStickers = MutableStateFlow<List<StickerItem>>(emptyList())
    override val recentEmojis = MutableStateFlow<List<String>>(emptyList())

    val packsByQuery = mutableMapOf<String, StickerPack>()

    override suspend fun syncFromMatrixAccountData() = Unit

    override suspend fun discoverStickerPackForSticker(sticker: StickerItem): StickerDiscoveryResult =
        discoverTelegramPackByNameOrUrl(sticker.packRef.shortName)

    override suspend fun discoverTelegramPackByNameOrUrl(input: String): StickerDiscoveryResult {
        val pack = packsByQuery[input]
        return if (pack != null) {
            StickerDiscoveryResult.Found(pack = pack, fromTelegramServer = true)
        } else {
            StickerDiscoveryResult.NotFound(query = input, reason = "Pack not found")
        }
    }

    override suspend fun saveStickerPack(pack: StickerPack): Result<StickerPack> {
        val saved = pack.copy(isSaved = true)
        _savedPacks.update { list -> list.filterNot { it.shortName == saved.shortName } + saved }
        return Result.success(saved)
    }

    override suspend fun removeStickerPack(shortName: String): Result<Unit> {
        _savedPacks.update { list -> list.filterNot { it.shortName == shortName } }
        return Result.success(Unit)
    }

    override suspend fun toggleFavoriteSticker(sticker: StickerItem): Result<Boolean> = Result.success(true)
    override suspend fun recordStickerUsed(sticker: StickerItem) = Unit
    override suspend fun recordEmojiUsed(emoji: String) = Unit
    override suspend fun ensureStickerMxcUploaded(sticker: StickerItem): Result<StickerItem> = Result.success(sticker)
}
