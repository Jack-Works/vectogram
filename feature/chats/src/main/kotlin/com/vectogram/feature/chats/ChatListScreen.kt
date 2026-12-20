package com.vectogram.feature.chats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vectogram.core.design.BridgeAwareUserNameText
import com.vectogram.core.design.LocalRenderBridgeUserSuffix
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.parseBridgeUserName
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.design.TelegramAvatar
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.DeliveryStatus
import com.vectogram.core.model.MatrixUserProfile
import com.vectogram.core.model.RoomSummary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Main Telegram Android 12.1.1 chat list screen with left ModalNavigationDrawer,
 * 56dp top bar with inline search (local rooms + Matrix user directory + direct @user:domain),
 * unverified-device warning banner, 72dp dense room rows, and 56dp circular compose FAB.
 */
@Composable
fun ChatListScreen(
    viewModel: ChatsViewModel,
    onOpenRoom: (String) -> Unit,
    onOpenNewChat: () -> Unit,
    onOpenNewGroup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenStickers: () -> Unit,
    onLoggedOut: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VectogramTheme.colors
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.drawerBackground,
                modifier = Modifier.width(304.dp),
            ) {
                TelegramDrawerContent(
                    session = uiState.session,
                    themeMode = uiState.preferences.themeMode,
                    onCycleTheme = viewModel::cycleThemeMode,
                    onNewGroup = {
                        scope.launch { drawerState.close() }
                        onOpenNewGroup()
                    },
                    onContacts = {
                        scope.launch { drawerState.close() }
                        onOpenNewChat()
                    },
                    onSavedMessages = {
                        scope.launch { drawerState.close() }
                        viewModel.openSavedMessages(onOpenRoom)
                    },
                    onStickers = {
                        scope.launch { drawerState.close() }
                        onOpenStickers()
                    },
                    onSecurity = {
                        scope.launch { drawerState.close() }
                        onOpenSecurity()
                    },
                    onSettings = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    },
                    onLogout = {
                        scope.launch { drawerState.close() }
                        viewModel.logout(onLoggedOut)
                    },
                )
            }
        },
    ) {
        Scaffold(
            containerColor = colors.windowBackground,
            topBar = {
                ChatListTopBar(
                    isSearchActive = uiState.isSearchActive,
                    searchQuery = uiState.searchQuery,
                    isSearchingUsers = uiState.isSearchingUsers,
                    authState = uiState.authState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onToggleSearch = { viewModel.onSearchActiveChange(it) },
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSubmitDirectId = {
                        uiState.directConnectUserId?.let { userId ->
                            viewModel.openDirectChat(userId, onOpenRoom)
                        }
                    },
                )
            },
            floatingActionButton = {
                if (!uiState.isSearchActive) {
                    FloatingActionButton(
                        onClick = onOpenNewChat,
                        shape = CircleShape,
                        containerColor = colors.fabBackground,
                        contentColor = colors.fabContent,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 6.dp,
                        ),
                        modifier = Modifier
                            .navigationBarsPadding()
                            .size(56.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.ComposePencil,
                            contentDescription = stringResource(DesignR.string.new_chat_title),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(colors.windowBackground),
            ) {
                if (uiState.isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primaryAccent,
                        trackColor = colors.divider,
                    )
                }

                if (uiState.session != null && !uiState.session!!.isVerified) {
                    UnverifiedDeviceBanner(onClick = onOpenSecurity)
                }

                if (!uiState.errorMessage.isNullOrBlank()) {
                    ErrorNoticeStrip(
                        message = uiState.errorMessage.orEmpty(),
                        onDismiss = viewModel::clearError,
                    )
                }

                val showInlineSearch = uiState.isSearchActive && uiState.searchQuery.isNotBlank()
                if (showInlineSearch) {
                    InlineSearchResultsList(
                        directUserId = uiState.directConnectUserId,
                        matchingRooms = uiState.filteredRooms,
                        remoteUsers = uiState.remoteUsers,
                        isSearchingUsers = uiState.isSearchingUsers,
                        onOpenDirectUser = { userId -> viewModel.openDirectChat(userId, onOpenRoom) },
                        onOpenRoom = { roomId ->
                            viewModel.onSearchActiveChange(false)
                            onOpenRoom(roomId)
                        },
                        onTogglePin = viewModel::togglePin,
                        onToggleMute = viewModel::toggleMute,
                        onLeaveRoom = viewModel::leaveRoom,
                    )
                } else if (uiState.rooms.isEmpty()) {
                    EmptyChatsPlaceholder(
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(
                            items = uiState.rooms,
                            key = { it.roomId },
                        ) { room ->
                            ChatRoomRow(
                                room = room,
                                onClick = { onOpenRoom(room.roomId) },
                                onTogglePin = { viewModel.togglePin(room.roomId) },
                                onToggleMute = { viewModel.toggleMute(room.roomId) },
                                onLeave = { viewModel.leaveRoom(room.roomId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatListTopBar(
    isSearchActive: Boolean,
    searchQuery: String,
    isSearchingUsers: Boolean,
    authState: AuthSessionState,
    onOpenDrawer: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitDirectId: () -> Unit,
) {
    val colors = VectogramTheme.colors
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.topBarBackground)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isSearchActive) {
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        imageVector = VectogramIcons.Menu,
                        contentDescription = stringResource(DesignR.string.chats_title),
                        tint = colors.topBarContent,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (authState) {
                            is AuthSessionState.Loading -> stringResource(DesignR.string.chats_connecting)
                            is AuthSessionState.SyncingInitial -> stringResource(DesignR.string.chats_updating)
                            else -> stringResource(DesignR.string.chats_title)
                        },
                        color = colors.topBarContent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = { onToggleSearch(true) }) {
                    Icon(
                        imageVector = VectogramIcons.Search,
                        contentDescription = stringResource(DesignR.string.common_search),
                        tint = colors.topBarContent,
                        modifier = Modifier.size(23.dp),
                    )
                }
            } else {
                IconButton(onClick = { onToggleSearch(false) }) {
                    Icon(
                        imageVector = VectogramIcons.Back,
                        contentDescription = stringResource(DesignR.string.common_back),
                        tint = colors.topBarContent,
                        modifier = Modifier.size(23.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(DesignR.string.chats_search_hint),
                            color = colors.textHint,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.topBarContent,
                            fontSize = 16.sp,
                        ),
                        cursorBrush = SolidColor(colors.primaryAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitDirectId() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }

                if (isSearchingUsers) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.primaryAccent,
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = VectogramIcons.Close,
                            contentDescription = stringResource(DesignR.string.common_close),
                            tint = colors.topBarSubtitle,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
    }
}

@Composable
private fun UnverifiedDeviceBanner(onClick: () -> Unit) {
    val colors = VectogramTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.warningBannerBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = VectogramIcons.Unlock,
            contentDescription = stringResource(DesignR.string.security_unverified_badge),
            tint = colors.warningBannerText,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(DesignR.string.security_unverified_banner),
            color = colors.warningBannerText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = VectogramIcons.ChevronForward,
            contentDescription = null,
            tint = colors.warningBannerText,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun ErrorNoticeStrip(
    message: String,
    onDismiss: () -> Unit,
) {
    val colors = VectogramTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.danger.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            color = colors.danger,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(28.dp),
        ) {
            Icon(
                imageVector = VectogramIcons.Close,
                contentDescription = stringResource(DesignR.string.common_close),
                tint = colors.danger,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun InlineSearchResultsList(
    directUserId: String?,
    matchingRooms: List<RoomSummary>,
    remoteUsers: List<MatrixUserProfile>,
    isSearchingUsers: Boolean,
    onOpenDirectUser: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onLeaveRoom: (String) -> Unit,
) {
    val colors = VectogramTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (directUserId != null) {
            item(key = "direct_connect_$directUserId") {
                DirectMatrixUserActionRow(
                    userId = directUserId,
                    onClick = { onOpenDirectUser(directUserId) },
                )
            }
        }

        if (matchingRooms.isNotEmpty()) {
            items(
                items = matchingRooms,
                key = { "local_${it.roomId}" },
            ) { room ->
                ChatRoomRow(
                    room = room,
                    onClick = { onOpenRoom(room.roomId) },
                    onTogglePin = { onTogglePin(room.roomId) },
                    onToggleMute = { onToggleMute(room.roomId) },
                    onLeave = { onLeaveRoom(room.roomId) },
                )
            }
        }

        if (remoteUsers.isNotEmpty() || isSearchingUsers) {
            item(key = "directory_section_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = stringResource(DesignR.string.drawer_contacts),
                        color = colors.primaryAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            items(
                items = remoteUsers,
                key = { "remote_${it.userId}" },
            ) { user ->
                DirectoryUserRow(
                    user = user,
                    onClick = { onOpenDirectUser(user.userId) },
                )
            }
        }

        if (!isSearchingUsers && directUserId == null && matchingRooms.isEmpty() && remoteUsers.isEmpty()) {
            item(key = "search_no_results") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(DesignR.string.search_users_no_results),
                        color = colors.textSecondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DirectMatrixUserActionRow(
    userId: String,
    onClick: () -> Unit,
) {
    val colors = VectogramTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.primaryAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VectogramIcons.Send,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(DesignR.string.search_direct_open, userId),
                color = colors.primaryAccent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 72.dp),
            thickness = 0.5.dp,
            color = colors.divider,
        )
    }
}

@Composable
internal fun DirectoryUserRow(
    user: MatrixUserProfile,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = VectogramTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelegramAvatar(
                name = user.displayName.ifBlank { user.userId },
                seed = user.userId,
                avatarUrl = user.resolvedAvatarUrl,
                size = 46.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BridgeAwareUserNameText(
                    rawName = user.displayName.ifBlank { user.userId },
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    badgeSize = 15.dp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = user.userId,
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 72.dp),
            thickness = 0.5.dp,
            color = colors.divider,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatRoomRow(
    room: RoomSummary,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors
    val renderBridgeSuffix = LocalRenderBridgeUserSuffix.current
    var menuExpanded by remember { mutableStateOf(false) }

    val draftPrefix = stringResource(DesignR.string.chats_draft_prefix)
    val youPrefix = stringResource(DesignR.string.chats_you_prefix)
    val encryptedEmpty = stringResource(DesignR.string.chats_encrypted_empty)

    val rowBackground = if (room.isPinned) {
        colors.surfaceElevated.copy(alpha = 0.55f)
    } else {
        colors.surface
    }

    val previewText = remember(
        room.draftText,
        room.lastMessagePreview,
        room.lastMessageSender,
        room.isLastMessageFromMe,
        room.isDirect,
        room.isEncrypted,
        renderBridgeSuffix,
        draftPrefix,
        youPrefix,
        encryptedEmpty,
        colors,
    ) {
        buildAnnotatedString {
            when {
                !room.draftText.isNullOrBlank() -> {
                    withStyle(SpanStyle(color = colors.draftText, fontWeight = FontWeight.Medium)) {
                        append(draftPrefix)
                    }
                    withStyle(SpanStyle(color = colors.textSecondary)) {
                        append(room.draftText)
                    }
                }
                room.lastMessagePreview.isNotBlank() -> {
                    when {
                        room.isLastMessageFromMe -> {
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Medium)) {
                                append(youPrefix)
                            }
                        }
                        !room.isDirect && !room.lastMessageSender.isNullOrBlank() -> {
                            val senderDisplay = parseBridgeUserName(
                                rawName = room.lastMessageSender!!,
                                enabled = renderBridgeSuffix,
                            ).displayName
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Medium)) {
                                append(senderDisplay)
                                append(": ")
                            }
                        }
                    }
                    withStyle(SpanStyle(color = colors.textSecondary)) {
                        append(room.lastMessagePreview)
                    }
                }
                room.isEncrypted -> {
                    withStyle(SpanStyle(color = colors.textHint)) {
                        append(encryptedEmpty)
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBackground)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 54dp Telegram avatar with optional online indicator
                Box(modifier = Modifier.size(54.dp)) {
                    TelegramAvatar(
                        name = room.name,
                        seed = room.roomId,
                        avatarUrl = room.resolvedAvatarUrl,
                        size = 54.dp,
                        isSavedMessages = room.isSavedMessages,
                    )
                    if (room.isOnline && room.isDirect && !room.isSavedMessages) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(colors.verifiedGreen)
                                .border(2.dp, rowBackground, CircleShape),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Top line: [Lock] Name [Muted] --- [Checkmarks] Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (room.isEncrypted) {
                                Icon(
                                    imageVector = VectogramIcons.Lock,
                                    contentDescription = null,
                                    tint = colors.verifiedGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            BridgeAwareUserNameText(
                                rawName = room.name,
                                color = colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                badgeSize = 15.dp,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (room.isMuted) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = VectogramIcons.VolumeOff,
                                    contentDescription = null,
                                    tint = colors.textHint,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (room.isLastMessageFromMe && room.draftText.isNullOrBlank() && room.lastMessageTimestamp > 0L) {
                                OutgoingStatusIcon(status = room.lastMessageStatus)
                            }
                            if (room.lastMessageTimestamp > 0L) {
                                Text(
                                    text = formatChatListTimestamp(room.lastMessageTimestamp),
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Bottom line: Draft / Sender + Preview --- Unread capsule / Pin
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = previewText,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (room.unreadCount > 0) {
                                val badgeBg = if (room.isMuted) {
                                    colors.unreadBadgeMuted
                                } else {
                                    colors.unreadBadge
                                }
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 22.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (room.unreadCount > 999) "999+" else room.unreadCount.toString(),
                                        color = colors.unreadBadgeText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            } else if (room.isPinned) {
                                Icon(
                                    imageVector = VectogramIcons.Pin,
                                    contentDescription = stringResource(DesignR.string.chats_pin),
                                    tint = colors.textHint,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(start = 78.dp),
                thickness = 0.5.dp,
                color = colors.divider,
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = colors.surface,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (room.isPinned) DesignR.string.chats_unpin else DesignR.string.chats_pin,
                        ),
                        color = colors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (room.isPinned) VectogramIcons.Unpin else VectogramIcons.Pin,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (room.isMuted) DesignR.string.chats_unmute else DesignR.string.chats_mute,
                        ),
                        color = colors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (room.isMuted) VectogramIcons.VolumeUp else VectogramIcons.VolumeOff,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onToggleMute()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(DesignR.string.chats_leave),
                        color = colors.danger,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = VectogramIcons.Delete,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(19.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onLeave()
                },
            )
        }
    }
}

@Composable
private fun OutgoingStatusIcon(status: DeliveryStatus) {
    val colors = VectogramTheme.colors
    when (status) {
        DeliveryStatus.SENDING -> Icon(
            imageVector = VectogramIcons.Recent,
            contentDescription = null,
            tint = colors.textHint,
            modifier = Modifier.size(13.dp),
        )
        DeliveryStatus.SENT -> Icon(
            imageVector = VectogramIcons.Check,
            contentDescription = null,
            tint = colors.outgoingCheckTint,
            modifier = Modifier.size(15.dp),
        )
        DeliveryStatus.DELIVERED,
        DeliveryStatus.READ,
        -> Icon(
            imageVector = VectogramIcons.DoubleCheck,
            contentDescription = null,
            tint = colors.outgoingCheckTint,
            modifier = Modifier.size(16.dp),
        )
        DeliveryStatus.FAILED -> Icon(
            imageVector = VectogramIcons.Info,
            contentDescription = null,
            tint = colors.danger,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun EmptyChatsPlaceholder(modifier: Modifier = Modifier) {
    val colors = VectogramTheme.colors
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VectogramIcons.Messages,
                contentDescription = null,
                tint = colors.primaryAccent,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(DesignR.string.chats_empty_title),
            color = colors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(DesignR.string.chats_empty_subtitle),
            color = colors.textSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun formatChatListTimestamp(
    timestampMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    if (timestampMillis <= 0L) return ""
    val msgDateTime = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
    val nowDateTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
    val msgDate = msgDateTime.toLocalDate()
    val today = nowDateTime.toLocalDate()
    val daysDiff = ChronoUnit.DAYS.between(msgDate, today)

    return when {
        daysDiff == 0L -> msgDateTime.format(DateTimeFormatter.ofPattern("HH:mm", locale))
        daysDiff in 1L..6L -> msgDateTime.format(DateTimeFormatter.ofPattern("EEE", locale))
        msgDate.year == today.year -> msgDateTime.format(DateTimeFormatter.ofPattern("MMM d", locale))
        else -> msgDateTime.format(DateTimeFormatter.ofPattern("yy/MM/dd", locale))
    }
}
