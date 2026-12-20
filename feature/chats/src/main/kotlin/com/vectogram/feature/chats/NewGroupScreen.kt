package com.vectogram.feature.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramSwitch
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.design.TelegramAvatar
import com.vectogram.core.model.MatrixUserProfile

/**
 * Telegram Android 12.1.1 New Group screen:
 * group name, optional description, E2EE VectogramSwitch, multi-select member chips,
 * Matrix user directory picker, and Create Group circular FAB.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewGroupScreen(
    viewModel: ChatsViewModel,
    onBack: () -> Unit,
    onGroupCreated: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val form = uiState.newGroupForm
    val colors = VectogramTheme.colors

    val selectedIds = remember(form.selectedMembers) {
        form.selectedMembers.map { it.userId.lowercase() }.toSet()
    }

    val suggestedContacts = remember(uiState.rooms) {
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

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primaryAccent,
        unfocusedBorderColor = colors.divider,
        focusedLabelColor = colors.primaryAccent,
        unfocusedLabelColor = colors.textSecondary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.primaryAccent,
    )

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
                    IconButton(
                        onClick = {
                            viewModel.resetNewGroupForm()
                            onBack()
                        },
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Back,
                            contentDescription = stringResource(DesignR.string.common_back),
                            tint = colors.topBarContent,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(DesignR.string.new_group_title),
                        color = colors.topBarContent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (form.canCreate) {
                        viewModel.createGroup(onGroupCreated)
                    }
                },
                shape = CircleShape,
                containerColor = if (form.canCreate) {
                    colors.fabBackground
                } else {
                    colors.unreadBadgeMuted
                },
                contentColor = colors.fabContent,
                modifier = Modifier
                    .navigationBarsPadding()
                    .size(56.dp),
            ) {
                if (form.isCreating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = colors.fabContent,
                    )
                } else {
                    Icon(
                        imageVector = VectogramIcons.Check,
                        contentDescription = stringResource(DesignR.string.group_create_action),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            if (!form.errorMessage.isNullOrBlank()) {
                item(key = "group_error") {
                    ErrorNoticeStrip(
                        message = form.errorMessage,
                        onDismiss = viewModel::clearError,
                    )
                }
            }

            // Group identity header (avatar + name + description)
            item(key = "group_meta_form") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TelegramAvatar(
                            name = form.name.ifBlank { stringResource(DesignR.string.new_group_title) },
                            seed = form.name.ifBlank { "new_group" },
                            avatarUrl = null,
                            size = 60.dp,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        OutlinedTextField(
                            value = form.name,
                            onValueChange = viewModel::onGroupNameChange,
                            label = { Text(text = stringResource(DesignR.string.group_name_label)) },
                            singleLine = true,
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = form.topic,
                        onValueChange = viewModel::onGroupTopicChange,
                        label = { Text(text = stringResource(DesignR.string.group_topic_label)) },
                        maxLines = 3,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
            }

            // E2EE toggle row
            item(key = "group_e2ee_toggle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .clickable { viewModel.onGroupEncryptedChange(!form.isEncrypted) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (form.isEncrypted) VectogramIcons.Lock else VectogramIcons.Unlock,
                        contentDescription = null,
                        tint = if (form.isEncrypted) colors.verifiedGreen else colors.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = stringResource(DesignR.string.group_encrypted_toggle),
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    VectogramSwitch(
                        checked = form.isEncrypted,
                        onCheckedChange = viewModel::onGroupEncryptedChange,
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
            }

            // Selected member chips
            if (form.selectedMembers.isNotEmpty()) {
                item(key = "selected_members_chips") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(
                                DesignR.string.group_selected_members,
                                form.selectedMembers.size,
                            ),
                            color = colors.primaryAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            form.selectedMembers.forEach { member ->
                                SelectedMemberChip(
                                    member = member,
                                    onRemove = { viewModel.removeGroupMember(member.userId) },
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
                }
            }

            // Member search bar
            item(key = "member_search_bar") {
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
                        if (form.memberQuery.isEmpty()) {
                            Text(
                                text = stringResource(DesignR.string.search_users_hint),
                                color = colors.textHint,
                                fontSize = 15.sp,
                            )
                        }
                        BasicTextField(
                            value = form.memberQuery,
                            onValueChange = viewModel::onGroupMemberQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                            ),
                            cursorBrush = SolidColor(colors.primaryAccent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (form.isSearchingMembers) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primaryAccent,
                        )
                    } else if (form.memberQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.onGroupMemberQueryChange("") },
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
            }

            // Direct Matrix ID quick add
            val directMemberId = form.directAddMemberId
            if (directMemberId != null) {
                item(key = "direct_add_member_$directMemberId") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.addGroupMemberById(directMemberId) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = VectogramIcons.AddCircle,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = directMemberId,
                            color = colors.primaryAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
                }
            }

            val displayedUsers = if (form.memberQuery.isBlank()) {
                suggestedContacts
            } else {
                form.memberSearchResults
            }

            if (displayedUsers.isNotEmpty()) {
                items(
                    items = displayedUsers,
                    key = { "member_candidate_${it.userId}" },
                ) { user ->
                    val isSelected = selectedIds.contains(user.userId.lowercase())
                    DirectoryUserRow(
                        user = user,
                        onClick = { viewModel.toggleGroupMember(user) },
                        trailing = {
                            SelectionCircle(selected = isSelected)
                        },
                    )
                }
            } else if (form.memberQuery.isNotBlank() && !form.isSearchingMembers && directMemberId == null) {
                item(key = "group_search_no_results") {
                    Text(
                        text = stringResource(DesignR.string.search_users_no_results),
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                    )
                }
            } else if (form.memberQuery.isBlank() && suggestedContacts.isEmpty()) {
                item(key = "group_search_empty_hint") {
                    Text(
                        text = stringResource(DesignR.string.search_users_empty),
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedMemberChip(
    member: MatrixUserProfile,
    onRemove: () -> Unit,
) {
    val colors = VectogramTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.divider, RoundedCornerShape(18.dp))
            .clickable(onClick = onRemove)
            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TelegramAvatar(
            name = member.displayName.ifBlank { member.userId },
            seed = member.userId,
            avatarUrl = member.resolvedAvatarUrl,
            size = 24.dp,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = member.displayName.ifBlank { member.userId },
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = VectogramIcons.Close,
            contentDescription = stringResource(DesignR.string.common_close),
            tint = colors.textSecondary,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun SelectionCircle(selected: Boolean) {
    val colors = VectogramTheme.colors
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryAccent else colors.surface)
            .border(
                width = 1.5.dp,
                color = if (selected) colors.primaryAccent else colors.textHint,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = VectogramIcons.Check,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
