package com.vectogram.core.stickers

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
import com.vectogram.core.model.TimelineMessage
import com.vectogram.core.model.UserPreferences
import com.vectogram.core.model.VerificationState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DefaultStickerRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockServer: MockWebServer
    private lateinit var okHttpClient: OkHttpClient
    private lateinit var fakeMatrix: FakeMatrixClientRepository
    private lateinit var fakePrefs: FakePreferencesRepository

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
        okHttpClient = OkHttpClient.Builder().build()
        fakeMatrix = FakeMatrixClientRepository()
        fakePrefs = FakePreferencesRepository()
    }

    @After
    fun tearDown() {
        mockServer.shutdown()
    }

    private fun createRepository(storageDir: File = tempFolder.newFolder("ds"), cacheDir: File = tempFolder.newFolder("cache")): DefaultStickerRepository {
        val baseUrl = mockServer.url("").toString().trimEnd('/')
        val discoveryService = TelegramStickerDiscoveryService(
            okHttpClient = okHttpClient,
            botTokenProvider = { fakePrefs.preferences.value.telegramBotToken },
            telegramWebBaseUrl = baseUrl,
            telegramApiBaseUrl = baseUrl,
        )
        return DefaultStickerRepository(
            storageDir = storageDir,
            cacheDir = cacheDir,
            matrixRepository = fakeMatrix,
            preferencesRepository = fakePrefs,
            okHttpClient = okHttpClient,
            discoveryService = discoveryService,
        )
    }

    @Test
    fun `saveStickerPack uploads missing mxcUrl caches mapping writes Matrix account data and removes cleanly`() = runTest {
        val stickerBytes = byteArrayOf(0x52, 0x49, 0x46, 0x46, 0x10, 0x20, 0x30)
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "image/webp")
                .setBody(Buffer().write(stickerBytes)),
        )

        val repo = createRepository()
        val remoteUrl = mockServer.url("/stickers/cat_1.webp").toString()
        val pack = StickerPack(
            shortName = "Cats",
            title = "Cute Cats",
            source = StickerPackRef.SOURCE_TELEGRAM,
            packUrl = "https://t.me/addstickers/Cats",
            stickers = listOf(
                StickerItem(
                    id = "cat_1",
                    body = "🐱",
                    emoji = "🐱",
                    mxcUrl = null,
                    remoteUrl = remoteUrl,
                    mimeType = "image/webp",
                    packRef = StickerPackRef(shortName = "Cats", title = "Cute Cats"),
                ),
            ),
        )

        val saveResult = repo.saveStickerPack(pack)
        assertTrue(saveResult.isSuccess)
        val saved = saveResult.getOrThrow()
        assertTrue(saved.isSaved)
        assertEquals(1, repo.savedPacks.value.size)

        val savedSticker = saved.stickers.single()
        assertTrue(savedSticker.mxcUrl?.startsWith("mxc://") == true)
        assertNotNull(savedSticker.localCachePath)
        assertTrue(File(savedSticker.localCachePath!!).exists())
        assertEquals("Cats", savedSticker.packRef.shortName)
        assertEquals("https://t.me/addstickers/Cats", savedSticker.packRef.packUrl)

        // Verify Matrix Account Data write-back for both event types
        val vectogramAccountData = fakeMatrix.accountData[MatrixStickerPackCodec.EVENT_TYPE_VECTOGRAM_PACKS]
        val poniesAccountData = fakeMatrix.accountData[MatrixStickerPackCodec.EVENT_TYPE_PONIES_USER_EMOTES]
        assertNotNull(vectogramAccountData)
        assertNotNull(poniesAccountData)
        assertEquals(1, MatrixStickerPackCodec.decodeVectogramPacks(vectogramAccountData!!).size)
        assertEquals(1, MatrixStickerPackCodec.decodePoniesUserEmotes(poniesAccountData!!).size)

        // Verify ensureStickerMxcUploaded hits remoteUrl -> mxcUrl cache without re-uploading
        val uploadsBefore = fakeMatrix.uploadCount
        val unuploadedCopy = savedSticker.copy(mxcUrl = null, localCachePath = null)
        val ensured = repo.ensureStickerMxcUploaded(unuploadedCopy)
        assertTrue(ensured.isSuccess)
        assertEquals(savedSticker.mxcUrl, ensured.getOrThrow().mxcUrl)
        assertEquals(uploadsBefore, fakeMatrix.uploadCount)

        // Remove pack and verify removal persisted + synced back
        assertTrue(repo.removeStickerPack("Cats").isSuccess)
        assertTrue(repo.savedPacks.value.isEmpty())
    }

    @Test
    fun `favorites recents and syncFromMatrixAccountData work end to end`() = runTest {
        val syncedPack = StickerPack(
            shortName = "SpacePack",
            title = "Space Pack",
            source = StickerPackRef.SOURCE_TELEGRAM,
            packUrl = "https://t.me/addstickers/SpacePack",
            isSaved = true,
            stickers = listOf(
                StickerItem(
                    id = "rocket_1",
                    body = "🚀",
                    emoji = "🚀",
                    mxcUrl = "mxc://matrix.org/rocket_1",
                    remoteUrl = "https://cdn4.telesco.pe/file/rocket_1.webp",
                    packRef = StickerPackRef(
                        shortName = "SpacePack",
                        title = "Space Pack",
                        packUrl = "https://t.me/addstickers/SpacePack",
                    ),
                ),
            ),
        )
        fakeMatrix.accountData[MatrixStickerPackCodec.EVENT_TYPE_VECTOGRAM_PACKS] =
            MatrixStickerPackCodec.encodeVectogramPacks(listOf(syncedPack))

        val repo = createRepository()
        repo.syncFromMatrixAccountData()

        assertEquals(1, repo.savedPacks.value.size)
        assertEquals("SpacePack", repo.savedPacks.value.first().shortName)

        val sticker = syncedPack.stickers.first()
        assertEquals(true, repo.toggleFavoriteSticker(sticker).getOrThrow())
        assertEquals(1, repo.favoriteStickers.value.size)
        assertEquals(false, repo.toggleFavoriteSticker(sticker).getOrThrow())
        assertTrue(repo.favoriteStickers.value.isEmpty())

        repo.recordStickerUsed(sticker)
        assertEquals(listOf(sticker), repo.recentStickers.value)

        repo.recordEmojiUsed("🔥")
        repo.recordEmojiUsed("🚀")
        repo.recordEmojiUsed("🔥")
        assertEquals(listOf("🔥", "🚀"), repo.recentEmojis.value)
    }

    @Test
    fun `discoverTelegramPackByNameOrUrl marks already saved pack as isSaved true`() = runTest {
        val html = """
            <html>
            <head><meta property="og:title" content="Saved Pack"></head>
            <body>
                <div class="tgme_page_title">Saved Pack</div>
                <img src="https://cdn4.telesco.pe/file/s1.webp" data-emoji="🌟" />
            </body>
            </html>
        """.trimIndent()
        mockServer.enqueue(MockResponse().setResponseCode(200).setBody(html))

        val repo = createRepository()
        repo.saveStickerPack(
            StickerPack(
                shortName = "SavedPack",
                title = "Saved Pack",
                stickers = listOf(
                    StickerItem(
                        id = "SavedPack_1",
                        body = "🌟",
                        emoji = "🌟",
                        mxcUrl = "mxc://matrix.org/saved_1",
                        remoteUrl = "https://cdn4.telesco.pe/file/s1.webp",
                        packRef = StickerPackRef(shortName = "SavedPack"),
                    ),
                ),
            ),
        )

        val discovered = repo.discoverTelegramPackByNameOrUrl("SavedPack")
        assertTrue(discovered is StickerDiscoveryResult.Found)
        val found = (discovered as StickerDiscoveryResult.Found).pack
        assertTrue(found.isSaved)
        assertEquals("mxc://matrix.org/saved_1", found.stickers.first().mxcUrl)
    }

    private class FakePreferencesRepository : PreferencesRepository {
        private val _prefs = MutableStateFlow(UserPreferences())
        override val preferences: StateFlow<UserPreferences> = _prefs
        override suspend fun setThemeMode(mode: AppThemeMode) {}
        override suspend fun setLanguage(language: AppLanguage) {}
        override suspend fun setTelegramBotToken(token: String) {
            _prefs.value = _prefs.value.copy(telegramBotToken = token)
        }
        override suspend fun setPreferSafPicker(enabled: Boolean) {}
        override suspend fun setAutoDownloadImages(enabled: Boolean) {}
        override suspend fun setSendByEnter(enabled: Boolean) {}
    }

    private class FakeMatrixClientRepository : MatrixClientRepository {
        val accountData = mutableMapOf<String, String>()
        var uploadCount = 0

        override val authState: StateFlow<AuthSessionState> = MutableStateFlow(AuthSessionState.LoggedOut)
        override val verificationState: StateFlow<VerificationState> = MutableStateFlow(VerificationState.Idle)
        override val rooms: StateFlow<List<RoomSummary>> = MutableStateFlow(emptyList())

        override suspend fun restoreSession(): Boolean = false
        override suspend fun discoverHomeserver(input: String): Result<String> = Result.success(input)
        override suspend fun loginWithPassword(homeserver: String, username: String, password: String): LoginResult =
            LoginResult.Error("stub")
        override suspend fun logout() {}
        override suspend fun startInitialSync() {}
        override suspend fun recoverKeys(recoveryKey: String): Result<Unit> = Result.success(Unit)
        override suspend fun createRecoveryKey(): Result<String> = Result.success("key")
        override suspend fun resetRecoveryKey(): Result<String> = Result.success("key")
        override suspend fun refreshSecurityStatus(): Result<Unit> = Result.success(Unit)
        override suspend fun requestSelfVerification(): Result<Unit> = Result.success(Unit)
        override suspend fun requestUserVerification(userId: String): Result<Unit> = Result.success(Unit)
        override suspend fun acceptVerification(flowId: String): Result<Unit> = Result.success(Unit)
        override suspend fun startSasVerification(flowId: String): Result<Unit> = Result.success(Unit)
        override suspend fun confirmSasMatch(flowId: String): Result<Unit> = Result.success(Unit)
        override suspend fun mismatchSas(flowId: String): Result<Unit> = Result.success(Unit)
        override suspend fun cancelVerification(flowId: String): Result<Unit> = Result.success(Unit)
        override fun clearVerificationState() {}
        override suspend fun searchUsers(query: String, limit: Int): Result<List<MatrixUserProfile>> =
            Result.success(emptyList())
        override suspend fun createOrOpenDirectChat(userId: String): Result<String> = Result.success("!room:org")
        override suspend fun createGroupRoom(request: CreateRoomRequest): Result<String> = Result.success("!room:org")
        override suspend fun openSavedMessagesRoom(): Result<String> = Result.success("!saved:org")
        override suspend fun toggleRoomPinned(roomId: String): Result<Unit> = Result.success(Unit)
        override suspend fun toggleRoomMuted(roomId: String): Result<Unit> = Result.success(Unit)
        override suspend fun leaveRoom(roomId: String): Result<Unit> = Result.success(Unit)
        override fun observeRoom(roomId: String): Flow<RoomSummary?> = emptyFlow()
        override fun observeTimeline(roomId: String): Flow<List<TimelineMessage>> = emptyFlow()
        override suspend fun loadOlderMessages(roomId: String, pageSize: Int): Result<Boolean> = Result.success(false)
        override suspend fun markRoomAsRead(roomId: String, eventId: String?) {}
        override suspend fun saveDraft(roomId: String, text: String) {}
        override suspend fun sendTextMessage(roomId: String, plainText: String, formattedHtml: String?, replyToEventId: String?): Result<Unit> =
            Result.success(Unit)
        override suspend fun editMessage(roomId: String, eventId: String, newPlainText: String, newFormattedHtml: String?): Result<Unit> =
            Result.success(Unit)
        override suspend fun redactMessage(roomId: String, eventId: String, reason: String?): Result<Unit> =
            Result.success(Unit)
        override suspend fun toggleReaction(roomId: String, eventId: String, emoji: String): Result<Unit> =
            Result.success(Unit)
        override suspend fun sendAttachment(roomId: String, request: AttachmentUploadRequest, replyToEventId: String?): Result<Unit> =
            Result.success(Unit)
        override suspend fun sendSticker(roomId: String, sticker: StickerItem, replyToEventId: String?): Result<Unit> =
            Result.success(Unit)
        override suspend fun uploadMediaBytes(bytes: ByteArray, fileName: String, mimeType: String): Result<String> {
            uploadCount++
            return Result.success("mxc://test.matrix.org/upload_${uploadCount}_$fileName")
        }
        override fun downloadMedia(mxcUrl: String, suggestedFileName: String, mimeType: String?): Flow<DownloadProgress> =
            emptyFlow()
        override fun resolveMxcUrl(mxcUrl: String?, width: Int?, height: Int?): String? = mxcUrl
        override suspend fun getAccountData(eventType: String): Result<String?> =
            Result.success(accountData[eventType])
        override suspend fun setAccountData(eventType: String, jsonContent: String): Result<Unit> {
            accountData[eventType] = jsonContent
            return Result.success(Unit)
        }
        override suspend fun getRoomImagePacks(roomId: String): Result<List<StickerPack>> =
            Result.success(emptyList())
    }
}
