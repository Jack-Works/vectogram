package com.vectogram.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.model.MessageKind
import com.vectogram.core.model.ReactionItem
import com.vectogram.core.model.TimelineMessage
import com.vectogram.core.design.R as DesignR

val QuickReactionEmojis: List<String> = listOf("👍", "❤️", "🔥", "😂", "😮", "😢", "🎉")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageReactionsRow(
    reactions: List<ReactionItem>,
    onToggleReaction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (reactions.isEmpty()) return
    val colors = VectogramTheme.colors

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        reactions.forEach { reaction ->
            val bg = if (reaction.isSentByMe) colors.reactionChipSelectedBg else colors.reactionChipBg
            val fg = if (reaction.isSentByMe) colors.reactionChipSelectedText else colors.reactionChipText
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .clickable { onToggleReaction(reaction.key) }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = reaction.key,
                    fontSize = 13.5.sp,
                )
                Text(
                    text = reaction.count.toString(),
                    color = fg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * Floating Telegram-style quick reaction strip + contextual action menu shown on message tap / long-press.
 */
@Composable
fun MessageContextOverlay(
    message: TimelineMessage,
    isStickerFavorited: Boolean,
    onDismiss: () -> Unit,
    onSelectReaction: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: (() -> Unit)?,
    onToggleFavoriteSticker: (() -> Unit)?,
    onViewStickerPack: (() -> Unit)?,
    onSaveAttachmentViaSaf: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val colors = VectogramTheme.colors
    val myReactions = remember(message.reactions) {
        message.reactions.filter { it.isSentByMe }.mapTo(mutableSetOf()) { it.key }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 248.dp, max = 320.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            horizontalAlignment = if (message.isMine) Alignment.End else Alignment.Start,
        ) {
            // Floating quick emoji reaction pill
            if (message.kind !is MessageKind.Redacted && message.kind !is MessageKind.Notice) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surface,
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QuickReactionEmojis.forEach { emoji ->
                            val selected = emoji in myReactions
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) colors.primaryAccent.copy(alpha = 0.2f) else Color.Transparent,
                                    )
                                    .clickable { onSelectReaction(emoji) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = emoji,
                                    fontSize = 22.sp,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Action menu card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(min = 224.dp, max = 280.dp),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ContextActionRow(
                        icon = VectogramIcons.Reply,
                        label = stringResource(DesignR.string.action_reply),
                        tint = colors.textPrimary,
                        onClick = onReply,
                    )

                    if (onCopy != null) {
                        ContextActionRow(
                            icon = VectogramIcons.Copy,
                            label = stringResource(DesignR.string.action_copy),
                            tint = colors.textPrimary,
                            onClick = onCopy,
                        )
                    }

                    if (onToggleFavoriteSticker != null) {
                        ContextActionRow(
                            icon = if (isStickerFavorited) VectogramIcons.FavoritesFilled else VectogramIcons.Favorites,
                            label = if (isStickerFavorited) {
                                stringResource(DesignR.string.action_remove_fav_sticker)
                            } else {
                                stringResource(DesignR.string.action_save_sticker)
                            },
                            tint = colors.textPrimary,
                            onClick = onToggleFavoriteSticker,
                        )
                    }

                    if (onViewStickerPack != null) {
                        ContextActionRow(
                            icon = VectogramIcons.StickerFold,
                            label = stringResource(DesignR.string.action_view_sticker_pack),
                            tint = colors.primaryAccent,
                            onClick = onViewStickerPack,
                        )
                    }

                    if (onSaveAttachmentViaSaf != null) {
                        ContextActionRow(
                            icon = VectogramIcons.Download,
                            label = stringResource(DesignR.string.action_save_as),
                            tint = colors.textPrimary,
                            onClick = onSaveAttachmentViaSaf,
                        )
                    }

                    if (onEdit != null) {
                        ContextActionRow(
                            icon = VectogramIcons.Edit,
                            label = stringResource(DesignR.string.action_edit),
                            tint = colors.textPrimary,
                            onClick = onEdit,
                        )
                    }

                    if (onDelete != null) {
                        HorizontalDivider(
                            color = colors.divider,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                        ContextActionRow(
                            icon = VectogramIcons.Delete,
                            label = stringResource(DesignR.string.action_delete),
                            tint = colors.danger,
                            onClick = onDelete,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}
