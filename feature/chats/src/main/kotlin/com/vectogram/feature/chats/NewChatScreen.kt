package com.vectogram.feature.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.model.MatrixUserProfile

/**
 * Telegram Android 12.1.1 New Message / Contacts & Matrix User Directory search screen.
 */
@Composable
fun NewChatScreen(
    viewModel: ChatsViewModel,
    onBack: () -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenNewGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VectogramTheme.colors

    DisposableEffect(Unit) {
        onDispose {
            viewModel.onSearchActiveChange(false)
        }
    }

    val knownContacts = remember(uiState.rooms) {
        uiState.rooms
            .filter { it.isDirect && !it.isSavedMessages && !it.directUserId.isNullOrBlank() }
            .distinctBy { it.directUserId }
            .map { room ->
                MatrixUserProfile(
                    userId = room.directUserId.orEmpty(),
                    displayName = room.name,
                    avatarMxcUrl = room.avatarMxcUrl,
                    resolvedAvatarUrl = room.resolvedAvatarUrl,
                )
            }
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.windowBackground,
        topBar = {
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
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = VectogramIcons.Back,
                            contentDescription = stringResource(DesignR.string.common_back),
                            tint = colors.topBarContent,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(DesignR.string.new_chat_title),
                        color = colors.topBarContent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primaryAccent,
                    trackColor = colors.divider,
                )
            }

            // Telegram-style inline directory search field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = VectogramIcons.Search,
                    contentDescription = null,
                    tint = colors.textHint,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (uiState.searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(DesignR.string.search_users_hint),
                            color = colors.textHint,
                            fontSize = 15.sp,
                        )
                    }
                    BasicTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(colors.primaryAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                uiState.directConnectUserId?.let { userId ->
                                    viewModel.openDirectChat(userId, onOpenRoom)
                                }
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (uiState.isSearchingUsers) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.primaryAccent,
                    )
                } else if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.onSearchQueryChange("") },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Close,
                            contentDescription = stringResource(DesignR.string.common_close),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.divider)

            val activeError = uiState.errorMessage ?: uiState.searchError
            if (!activeError.isNullOrBlank()) {
                ErrorNoticeStrip(
                    message = activeError,
                    onDismiss = viewModel::clearError,
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (uiState.searchQuery.isBlank()) {
                    item(key = "action_new_group") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenNewGroup)
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.primaryAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = VectogramIcons.Contacts,
                                    contentDescription = null,
                                    tint = colors.primaryAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(DesignR.string.drawer_new_group),
                                color = colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
                    }

                    if (knownContacts.isNotEmpty()) {
                        item(key = "known_contacts_header") {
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
                            items = knownContacts,
                            key = { "known_${it.userId}" },
                        ) { contact ->
                            DirectoryUserRow(
                                user = contact,
                                onClick = { viewModel.openDirectChat(contact.userId, onOpenRoom) },
                            )
                        }
                    }

                    item(key = "search_prompt_hint") {
                        Text(
                            text = stringResource(DesignR.string.search_users_empty),
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 32.dp),
                        )
                    }
                } else {
                    val directId = uiState.directConnectUserId
                    if (directId != null) {
                        item(key = "direct_open_$directId") {
                            DirectMatrixUserActionRow(
                                userId = directId,
                                onClick = { viewModel.openDirectChat(directId, onOpenRoom) },
                            )
                        }
                    }

                    items(
                        items = uiState.remoteUsers,
                        key = { "dir_${it.userId}" },
                    ) { user ->
                        DirectoryUserRow(
                            user = user,
                            onClick = { viewModel.openDirectChat(user.userId, onOpenRoom) },
                        )
                    }

                    if (!uiState.isSearchingUsers && uiState.remoteUsers.isEmpty() && directId == null) {
                        item(key = "dir_no_results") {
                            Text(
                                text = stringResource(DesignR.string.search_users_no_results),
                                color = colors.textSecondary,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
