package com.vectogram.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vectogram.core.model.AttachmentUploadRequest
import com.vectogram.core.model.DownloadProgress
import com.vectogram.core.model.MatrixClientRepository
import com.vectogram.core.model.MessageKind
import com.vectogram.core.model.PreferencesRepository
import com.vectogram.core.model.RoomSummary
import com.vectogram.core.model.StickerDiscoveryResult
import com.vectogram.core.model.StickerItem
import com.vectogram.core.model.StickerPack
import com.vectogram.core.model.StickerPackRef
import com.vectogram.core.model.StickerRepository
import com.vectogram.core.model.TimelineMessage
import com.vectogram.core.model.UserPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ChatBottomPanel {
    NONE,
    EMOJI,
    STICKERS,
}

sealed interface StickerDiscoveryUiState {
    data object Hidden : StickerDiscoveryUiState
    data class Loading(val query: String) : StickerDiscoveryUiState
    data class Loaded(
        val pack: StickerPack,
        val fromTelegramServer: Boolean,
        val isSaved: Boolean,
    ) : StickerDiscoveryUiState

    data class NotFound(
        val query: String,
        val reason: String,
    ) : StickerDiscoveryUiState
}

data class ImageLightboxState(
    val mxcUrl: String,
    val displayUrl: String?,
    val localPath: String?,
    val fileName: String,
    val mimeType: String,
    val caption: String?,
)

sealed interface ChatNotice {
    data object Copied : ChatNotice
    data object PackSaved : ChatNotice
    data class Error(val message: String) : ChatNotice
}

data class ChatUiState(
    val roomId: String,
    val room: RoomSummary? = null,
    val messages: List<TimelineMessage> = emptyList(),
    val displayItems: List<ChatListItem> = emptyList(),
    val composerText: String = "",
    val replyingTo: TimelineMessage? = null,
    val editingMessage: TimelineMessage? = null,
    val highlightedEventId: String? = null,
    val activeContextMessage: TimelineMessage? = null,
    val lightboxImage: ImageLightboxState? = null,
    val downloads: Map<String, DownloadProgress> = emptyMap(),
    val bottomPanel: ChatBottomPanel = ChatBottomPanel.NONE,
    val stickerDiscovery: StickerDiscoveryUiState = StickerDiscoveryUiState.Hidden,
    val showStickerImportDialog: Boolean = false,
    val savedStickerPacks: List<StickerPack> = emptyList(),
    val favoriteStickers: List<StickerItem> = emptyList(),
    val recentStickers: List<StickerItem> = emptyList(),
    val recentEmojis: List<String> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val isLoadingOlder: Boolean = false,
    val hasMoreHistory: Boolean = true,
    val isSending: Boolean = false,
    val initialReadEventId: String? = null,
    val initialReadResolved: Boolean = false,
    val notice: ChatNotice? = null,
)

class ChatViewModel(
    private val roomId: String,
    private val matrixRepository: MatrixClientRepository,
    private val stickerRepository: StickerRepository,
    private val preferencesRepository: PreferencesRepository,
    private val draftDebounceMs: Long = 350L,
    private val highlightDurationMs: Long = 1600L,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState(roomId = roomId))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var draftInitialized = false
    private var draftSaveJob: Job? = null
    private var highlightJob: Job? = null
    private var discoveryJob: Job? = null
    private val activeDownloadJobs = mutableMapOf<String, Job>()
    private var lastMarkedReadEventId: String? = null
    private var lastMarkedReadTimestamp: Long = 0L
    private var markReadJob: Job? = null
    private var readLocatePagesLoaded: Int = 0

    init {
        loadInitialReadMarker()
        observeRoom()
        observeTimeline()
        observeStickers()
        observePreferences()
    }

    private fun loadInitialReadMarker() {
        viewModelScope.launch {
            val readEventId = runCatching { matrixRepository.getOwnLastReadEventId(roomId) }.getOrNull()
            _uiState.update { state ->
                state.copy(
                    initialReadEventId = readEventId,
                    initialReadResolved = true,
                )
            }
            if (!readEventId.isNullOrBlank()) {
                maybePaginateToFindReadEvent(readEventId)
            }
        }
    }

    private fun maybePaginateToFindReadEvent(targetEventId: String) {
        viewModelScope.launch {
            // If there are unread messages beyond the initially cached page, pull up to 3 pages
            // so we can position the viewport right below the user's last read message.
            while (readLocatePagesLoaded < 3) {
                val current = _uiState.value
                if (current.messages.any { it.eventId == targetEventId }) break
                if (!current.hasMoreHistory) break
                if (current.isLoadingOlder) {
                    delay(120L)
                    continue
                }
                readLocatePagesLoaded += 1
                _uiState.update { it.copy(isLoadingOlder = true) }
                val hasMore = matrixRepository.loadOlderMessages(roomId, pageSize = 40)
                    .getOrDefault(false)
                _uiState.update { it.copy(isLoadingOlder = false, hasMoreHistory = hasMore) }
                delay(80L)
            }
        }
    }

    private fun observeRoom() {
        viewModelScope.launch {
            matrixRepository.observeRoom(roomId).collectLatest { room ->
                _uiState.update { state ->
                    val draftFromRoom = room?.draftText
                    val shouldRestoreDraft = !draftInitialized && !draftFromRoom.isNullOrEmpty() && state.composerText.isEmpty()
                    if (room != null) draftInitialized = true
                    state.copy(
                        room = room,
                        composerText = if (shouldRestoreDraft) draftFromRoom.orEmpty() else state.composerText,
                        displayItems = buildChatListItems(
                            messages = state.messages,
                            isDirectChat = room?.isDirect == true,
                        ),
                    )
                }
            }
        }
    }

    private fun observeTimeline() {
        viewModelScope.launch {
            matrixRepository.observeTimeline(roomId).collectLatest { timeline ->
                val isDirect = _uiState.value.room?.isDirect == true
                val items = buildChatListItems(messages = timeline, isDirectChat = isDirect)
                _uiState.update { state ->
                    state.copy(
                        messages = timeline,
                        displayItems = items,
                    )
                }
            }
        }
    }

    /**
     * Advances the room's read receipt only up to the bottom-most message actually visible to the user,
     * preserving unread history below the viewport until the user scrolls through it.
     */
    fun onVisibleBottomMessageChanged(message: TimelineMessage) {
        val state = _uiState.value
        if (!state.initialReadResolved) return
        if (message.eventId == lastMarkedReadEventId) return
        if (message.timestamp < lastMarkedReadTimestamp) return

        // Do not overwrite a newer initial read marker with an older visible message
        val initialReadId = state.initialReadEventId
        if (!initialReadId.isNullOrBlank()) {
            val initialMsg = state.messages.firstOrNull { it.eventId == initialReadId }
            if (initialMsg != null && message.timestamp < initialMsg.timestamp) {
                return
            }
        }

        lastMarkedReadEventId = message.eventId
        lastMarkedReadTimestamp = message.timestamp
        markReadJob?.cancel()
        markReadJob = viewModelScope.launch {
            delay(350L)
            runCatching { matrixRepository.markRoomAsRead(roomId, message.eventId) }
        }
    }

    private fun observeStickers() {
        viewModelScope.launch {
            stickerRepository.savedPacks.collectLatest { packs ->
                _uiState.update { state ->
                    val updatedDiscovery = when (val current = state.stickerDiscovery) {
                        is StickerDiscoveryUiState.Loaded -> current.copy(
                            isSaved = packs.any { it.shortName.equals(current.pack.shortName, ignoreCase = true) },
                        )
                        else -> current
                    }
                    state.copy(
                        savedStickerPacks = packs,
                        stickerDiscovery = updatedDiscovery,
                    )
                }
            }
        }
        viewModelScope.launch {
            stickerRepository.favoriteStickers.collectLatest { favs ->
                _uiState.update { it.copy(favoriteStickers = favs) }
            }
        }
        viewModelScope.launch {
            stickerRepository.recentStickers.collectLatest { recent ->
                _uiState.update { it.copy(recentStickers = recent) }
            }
        }
        viewModelScope.launch {
            stickerRepository.recentEmojis.collectLatest { emojis ->
                _uiState.update { it.copy(recentEmojis = emojis) }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.preferences.collectLatest { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
    }

    fun onComposerTextChanged(newText: String) {
        draftInitialized = true
        _uiState.update { it.copy(composerText = newText) }
        if (_uiState.value.editingMessage == null) {
            scheduleDraftSave(newText)
        }
    }

    private fun scheduleDraftSave(text: String) {
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            if (draftDebounceMs > 0L) delay(draftDebounceMs)
            runCatching { matrixRepository.saveDraft(roomId, text) }
        }
    }

    fun sendCurrentText() {
        val state = _uiState.value
        val plain = state.composerText.trim()
        if (plain.isEmpty() || state.isSending) return

        val formattedHtml = markdownToMatrixHtml(plain)
        val editing = state.editingMessage
        val replyTarget = state.replyingTo

        draftSaveJob?.cancel()
        _uiState.update {
            it.copy(
                composerText = "",
                replyingTo = null,
                editingMessage = null,
                isSending = true,
            )
        }

        viewModelScope.launch {
            val result = if (editing != null) {
                matrixRepository.editMessage(
                    roomId = roomId,
                    eventId = editing.eventId,
                    newPlainText = plain,
                    newFormattedHtml = formattedHtml,
                )
            } else {
                matrixRepository.sendTextMessage(
                    roomId = roomId,
                    plainText = plain,
                    formattedHtml = formattedHtml,
                    replyToEventId = replyTarget?.eventId,
                )
            }
            if (editing == null) {
                runCatching { matrixRepository.saveDraft(roomId, "") }
            }
            _uiState.update { current ->
                current.copy(
                    isSending = false,
                    notice = result.exceptionOrNull()?.message?.let { ChatNotice.Error(it) } ?: current.notice,
                )
            }
        }
    }

    fun startReply(message: TimelineMessage) {
        _uiState.update {
            it.copy(
                replyingTo = message,
                editingMessage = null,
                activeContextMessage = null,
            )
        }
    }

    fun cancelReply() {
        _uiState.update { it.copy(replyingTo = null) }
    }

    fun startEdit(message: TimelineMessage) {
        val textBody = (message.kind as? MessageKind.Text)?.body ?: return
        val cleanBody = stripPlainReplyFallback(textBody, message.replyTo != null)
        _uiState.update {
            it.copy(
                editingMessage = message,
                replyingTo = null,
                composerText = cleanBody,
                activeContextMessage = null,
            )
        }
    }

    fun cancelEdit() {
        _uiState.update {
            it.copy(
                editingMessage = null,
                composerText = "",
            )
        }
    }

    fun deleteMessage(message: TimelineMessage) {
        _uiState.update { it.copy(activeContextMessage = null) }
        viewModelScope.launch {
            val result = matrixRepository.redactMessage(roomId, message.eventId)
            result.exceptionOrNull()?.message?.let { err ->
                _uiState.update { it.copy(notice = ChatNotice.Error(err)) }
            }
        }
    }

    fun toggleReaction(eventId: String, emoji: String) {
        _uiState.update { it.copy(activeContextMessage = null) }
        viewModelScope.launch {
            val result = matrixRepository.toggleReaction(roomId, eventId, emoji)
            result.exceptionOrNull()?.message?.let { err ->
                _uiState.update { it.copy(notice = ChatNotice.Error(err)) }
            }
        }
    }

    fun openContextMenu(message: TimelineMessage) {
        _uiState.update { it.copy(activeContextMessage = message) }
    }

    fun dismissContextMenu() {
        _uiState.update { it.copy(activeContextMessage = null) }
    }

    fun triggerHighlight(eventId: String) {
        highlightJob?.cancel()
        _uiState.update { it.copy(highlightedEventId = eventId) }
        highlightJob = viewModelScope.launch {
            delay(highlightDurationMs)
            _uiState.update { current ->
                if (current.highlightedEventId == eventId) {
                    current.copy(highlightedEventId = null)
                } else {
                    current
                }
            }
        }
    }

    fun setBottomPanel(panel: ChatBottomPanel) {
        _uiState.update { it.copy(bottomPanel = panel) }
    }

    fun toggleBottomPanel(panel: ChatBottomPanel) {
        _uiState.update { state ->
            state.copy(
                bottomPanel = if (state.bottomPanel == panel) ChatBottomPanel.NONE else panel,
            )
        }
    }

    fun onEmojiSelected(emoji: String) {
        onComposerTextChanged(_uiState.value.composerText + emoji)
        viewModelScope.launch {
            runCatching { stickerRepository.recordEmojiUsed(emoji) }
        }
    }

    fun sendSticker(sticker: StickerItem) {
        val replyToId = _uiState.value.replyingTo?.eventId
        _uiState.update { it.copy(replyingTo = null, activeContextMessage = null) }
        viewModelScope.launch {
            val uploadedResult = stickerRepository.ensureStickerMxcUploaded(sticker)
            val uploadedSticker = uploadedResult.getOrElse { err ->
                _uiState.update {
                    it.copy(notice = ChatNotice.Error(err.message ?: "Sticker upload failed"))
                }
                return@launch
            }
            val sendResult = matrixRepository.sendSticker(
                roomId = roomId,
                sticker = uploadedSticker,
                replyToEventId = replyToId,
            )
            if (sendResult.isSuccess) {
                runCatching { stickerRepository.recordStickerUsed(uploadedSticker) }
            } else {
                sendResult.exceptionOrNull()?.message?.let { err ->
                    _uiState.update { it.copy(notice = ChatNotice.Error(err)) }
                }
            }
        }
    }

    fun sendAttachment(request: AttachmentUploadRequest) {
        val replyToId = _uiState.value.replyingTo?.eventId
        _uiState.update { it.copy(replyingTo = null) }
        viewModelScope.launch {
            val result = matrixRepository.sendAttachment(
                roomId = roomId,
                request = request,
                replyToEventId = replyToId,
            )
            result.exceptionOrNull()?.message?.let { err ->
                _uiState.update { it.copy(notice = ChatNotice.Error(err)) }
            }
        }
    }

    fun downloadMedia(
        mxcUrl: String,
        suggestedFileName: String,
        mimeType: String? = null,
        onDownloaded: ((DownloadProgress.Downloaded) -> Unit)? = null,
    ) {
        val existing = _uiState.value.downloads[mxcUrl]
        if (existing is DownloadProgress.Downloaded) {
            onDownloaded?.invoke(existing)
            return
        }
        if (activeDownloadJobs[mxcUrl]?.isActive == true) return

        activeDownloadJobs[mxcUrl] = viewModelScope.launch {
            matrixRepository.downloadMedia(
                mxcUrl = mxcUrl,
                suggestedFileName = suggestedFileName,
                mimeType = mimeType,
            ).collect { progress ->
                _uiState.update { state ->
                    state.copy(downloads = state.downloads + (mxcUrl to progress))
                }
                if (progress is DownloadProgress.Downloaded) {
                    onDownloaded?.invoke(progress)
                }
            }
        }
    }

    fun openImageLightbox(image: MessageKind.Image) {
        val displayUrl = image.localPath
            ?: image.resolvedUrl
            ?: matrixRepository.resolveMxcUrl(image.mxcUrl)
            ?: image.thumbnailUrl
        val fileName = image.body.takeIf { it.isNotBlank() && !it.contains('/') } ?: "image.jpg"
        _uiState.update {
            it.copy(
                lightboxImage = ImageLightboxState(
                    mxcUrl = image.mxcUrl,
                    displayUrl = displayUrl,
                    localPath = image.localPath,
                    fileName = fileName,
                    mimeType = image.mimeType ?: "image/jpeg",
                    caption = image.body.takeIf { it.isNotBlank() },
                ),
            )
        }
    }

    fun dismissImageLightbox() {
        _uiState.update { it.copy(lightboxImage = null) }
    }

    fun onStickerTapped(stickerKind: MessageKind.Sticker) {
        val stickerItem = stickerKind.toStickerItem()
        val query = stickerItem.packRef.title?.takeIf { it.isNotBlank() }
            ?: stickerItem.packRef.shortName
        discoveryJob?.cancel()
        _uiState.update {
            it.copy(
                activeContextMessage = null,
                stickerDiscovery = StickerDiscoveryUiState.Loading(query = query),
            )
        }
        discoveryJob = viewModelScope.launch {
            val result = stickerRepository.discoverStickerPackForSticker(stickerItem)
            applyDiscoveryResult(result)
        }
    }

    fun discoverTelegramPackByInput(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        discoveryJob?.cancel()
        _uiState.update {
            it.copy(
                showStickerImportDialog = false,
                stickerDiscovery = StickerDiscoveryUiState.Loading(query = trimmed),
            )
        }
        discoveryJob = viewModelScope.launch {
            val result = stickerRepository.discoverTelegramPackByNameOrUrl(trimmed)
            applyDiscoveryResult(result)
        }
    }

    private fun applyDiscoveryResult(result: StickerDiscoveryResult) {
        _uiState.update { state ->
            when (result) {
                is StickerDiscoveryResult.Found -> {
                    val isSaved = result.pack.isSaved ||
                        state.savedStickerPacks.any {
                            it.shortName.equals(result.pack.shortName, ignoreCase = true)
                        }
                    state.copy(
                        stickerDiscovery = StickerDiscoveryUiState.Loaded(
                            pack = result.pack,
                            fromTelegramServer = result.fromTelegramServer,
                            isSaved = isSaved,
                        ),
                    )
                }

                is StickerDiscoveryResult.NotFound -> {
                    state.copy(
                        stickerDiscovery = StickerDiscoveryUiState.NotFound(
                            query = result.query,
                            reason = result.reason,
                        ),
                    )
                }
            }
        }
    }

    fun dismissStickerDiscovery() {
        discoveryJob?.cancel()
        _uiState.update { it.copy(stickerDiscovery = StickerDiscoveryUiState.Hidden) }
    }

    fun setShowStickerImportDialog(show: Boolean) {
        _uiState.update { it.copy(showStickerImportDialog = show) }
    }

    fun saveStickerPack(pack: StickerPack) {
        viewModelScope.launch {
            val result = stickerRepository.saveStickerPack(pack)
            _uiState.update { state ->
                if (result.isSuccess) {
                    val savedPack = result.getOrNull() ?: pack.copy(isSaved = true)
                    val updatedDiscovery = when (val disc = state.stickerDiscovery) {
                        is StickerDiscoveryUiState.Loaded -> {
                            if (disc.pack.shortName.equals(savedPack.shortName, ignoreCase = true)) {
                                disc.copy(pack = savedPack, isSaved = true)
                            } else {
                                disc
                            }
                        }
                        else -> disc
                    }
                    state.copy(
                        stickerDiscovery = updatedDiscovery,
                        notice = ChatNotice.PackSaved,
                    )
                } else {
                    state.copy(
                        notice = result.exceptionOrNull()?.message?.let { ChatNotice.Error(it) }
                            ?: state.notice,
                    )
                }
            }
        }
    }

    fun removeStickerPack(shortName: String) {
        viewModelScope.launch {
            val result = stickerRepository.removeStickerPack(shortName)
            _uiState.update { state ->
                if (result.isSuccess) {
                    val updatedDiscovery = when (val disc = state.stickerDiscovery) {
                        is StickerDiscoveryUiState.Loaded -> {
                            if (disc.pack.shortName.equals(shortName, ignoreCase = true)) {
                                disc.copy(isSaved = false)
                            } else {
                                disc
                            }
                        }
                        else -> disc
                    }
                    state.copy(stickerDiscovery = updatedDiscovery)
                } else {
                    state.copy(
                        notice = result.exceptionOrNull()?.message?.let { ChatNotice.Error(it) }
                            ?: state.notice,
                    )
                }
            }
        }
    }

    fun toggleFavoriteSticker(sticker: StickerItem) {
        _uiState.update { it.copy(activeContextMessage = null) }
        viewModelScope.launch {
            val result = stickerRepository.toggleFavoriteSticker(sticker)
            result.exceptionOrNull()?.message?.let { err ->
                _uiState.update { it.copy(notice = ChatNotice.Error(err)) }
            }
        }
    }

    fun loadOlderMessages() {
        val state = _uiState.value
        if (state.isLoadingOlder || !state.hasMoreHistory) return
        _uiState.update { it.copy(isLoadingOlder = true) }
        viewModelScope.launch {
            val result = matrixRepository.loadOlderMessages(roomId)
            _uiState.update { current ->
                current.copy(
                    isLoadingOlder = false,
                    hasMoreHistory = result.getOrDefault(current.hasMoreHistory),
                    notice = result.exceptionOrNull()?.message?.let { ChatNotice.Error(it) } ?: current.notice,
                )
            }
        }
    }

    fun togglePinRoom() {
        viewModelScope.launch {
            matrixRepository.toggleRoomPinned(roomId)
        }
    }

    fun toggleMuteRoom() {
        viewModelScope.launch {
            matrixRepository.toggleRoomMuted(roomId)
        }
    }

    fun leaveRoom(onLeft: () -> Unit) {
        viewModelScope.launch {
            val result = matrixRepository.leaveRoom(roomId)
            if (result.isSuccess) {
                onLeft()
            } else {
                result.exceptionOrNull()?.message?.let { err ->
                    _uiState.update { it.copy(notice = ChatNotice.Error(err)) }
                }
            }
        }
    }

    fun notifyCopied() {
        _uiState.update { it.copy(notice = ChatNotice.Copied) }
    }

    fun notifyError(message: String) {
        _uiState.update { it.copy(notice = ChatNotice.Error(message)) }
    }

    fun consumeNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun resolveMxcUrl(mxcUrl: String?, width: Int? = null, height: Int? = null): String? =
        matrixRepository.resolveMxcUrl(mxcUrl, width, height)

    companion object {
        fun factory(
            roomId: String,
            matrixRepository: MatrixClientRepository,
            stickerRepository: StickerRepository,
            preferencesRepository: PreferencesRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChatViewModel(
                    roomId = roomId,
                    matrixRepository = matrixRepository,
                    stickerRepository = stickerRepository,
                    preferencesRepository = preferencesRepository,
                ) as T
            }
        }
    }
}

fun MessageKind.Sticker.toStickerItem(): StickerItem {
    val fallbackPack = packInfo ?: StickerPackRef(
        shortName = body.trim().ifBlank { mxcUrl.substringAfterLast('/') },
        title = body.takeIf { it.isNotBlank() },
        source = StickerPackRef.SOURCE_TELEGRAM,
        emoji = emoji,
    )
    return StickerItem(
        id = packInfo?.stickerId ?: mxcUrl.ifBlank { body },
        body = body.ifBlank { emoji ?: "sticker" },
        emoji = emoji ?: packInfo?.emoji ?: "🙂",
        mxcUrl = mxcUrl.takeIf { it.isNotBlank() },
        remoteUrl = resolvedUrl,
        width = width ?: 512,
        height = height ?: 512,
        mimeType = mimeType ?: "image/webp",
        packRef = fallbackPack,
    )
}
