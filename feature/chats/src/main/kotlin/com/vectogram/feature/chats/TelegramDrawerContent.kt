package com.vectogram.feature.chats

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.design.TelegramAvatar
import com.vectogram.core.model.AppThemeMode
import com.vectogram.core.model.UserSession

/**
 * Classic Telegram Android 12.1.1 navigation drawer content:
 * solid colored header with 64dp avatar, nickname, Matrix ID, one-tap theme cycle
 * button (White -> Dark Gray -> Pure Black), followed by classic menu items.
 */
@Composable
fun TelegramDrawerContent(
    session: UserSession?,
    themeMode: AppThemeMode,
    onCycleTheme: () -> Unit,
    onNewGroup: () -> Unit,
    onContacts: () -> Unit,
    onSavedMessages: () -> Unit,
    onStickers: () -> Unit,
    onSecurity: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(304.dp)
            .background(colors.drawerBackground)
            .navigationBarsPadding(),
    ) {
        // Telegram 12.1.1 solid color-block drawer header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.drawerHeaderBackground)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                TelegramAvatar(
                    name = session?.displayName?.ifBlank { session.userId }
                        ?: stringResource(DesignR.string.app_name),
                    seed = session?.userId ?: "vectogram",
                    avatarUrl = session?.resolvedAvatarUrl,
                    size = 64.dp,
                )

                ThemeCycleHeaderButton(
                    themeMode = themeMode,
                    contentColor = colors.drawerHeaderContent,
                    onClick = onCycleTheme,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = session?.displayName?.ifBlank { session.userId }
                    ?: stringResource(DesignR.string.app_name),
                color = colors.drawerHeaderContent,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!session?.userId.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = session.userId,
                    color = colors.drawerHeaderContent.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            DrawerMenuItem(
                icon = VectogramIcons.Contacts,
                label = stringResource(DesignR.string.drawer_new_group),
                onClick = onNewGroup,
            )
            DrawerMenuItem(
                icon = VectogramIcons.Search,
                label = stringResource(DesignR.string.drawer_contacts),
                onClick = onContacts,
            )
            DrawerMenuItem(
                icon = VectogramIcons.Favorites,
                label = stringResource(DesignR.string.drawer_saved_messages),
                onClick = onSavedMessages,
            )
            DrawerMenuItem(
                icon = VectogramIcons.StickerFold,
                label = stringResource(DesignR.string.drawer_stickers),
                onClick = onStickers,
            )
            DrawerMenuItem(
                icon = if (session?.isVerified == true) VectogramIcons.Lock else VectogramIcons.Unlock,
                label = stringResource(DesignR.string.drawer_security),
                iconTint = if (session?.isVerified == true) colors.verifiedGreen else colors.textSecondary,
                showAlertDot = session != null && !session.isVerified,
                onClick = onSecurity,
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 0.7.dp,
                color = colors.divider,
            )

            DrawerMenuItem(
                icon = VectogramIcons.Settings,
                label = stringResource(DesignR.string.drawer_settings),
                onClick = onSettings,
            )
            DrawerMenuItem(
                icon = VectogramIcons.Close,
                label = stringResource(DesignR.string.drawer_logout),
                iconTint = colors.danger,
                labelColor = colors.danger,
                onClick = { showLogoutDialog = true },
            )
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = stringResource(DesignR.string.drawer_logout),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = session?.userId ?: stringResource(DesignR.string.app_name),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                ) {
                    Text(
                        text = stringResource(DesignR.string.common_confirm),
                        color = colors.danger,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = stringResource(DesignR.string.common_cancel),
                        color = colors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun ThemeCycleHeaderButton(
    themeMode: AppThemeMode,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val themeLabel = when (themeMode) {
        AppThemeMode.WHITE -> stringResource(DesignR.string.theme_white)
        AppThemeMode.DARK_GRAY -> stringResource(DesignR.string.theme_dark_gray)
        AppThemeMode.PURE_BLACK -> stringResource(DesignR.string.theme_pure_black)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        AnimatedContent(
            targetState = themeMode,
            label = "drawer_theme_cycle_icon",
        ) {
            Icon(
                imageVector = VectogramIcons.Theme,
                contentDescription = themeLabel,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = themeLabel,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    iconTint: Color = VectogramTheme.colors.textSecondary,
    labelColor: Color = VectogramTheme.colors.textPrimary,
    showAlertDot: Boolean = false,
) {
    val colors = VectogramTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(22.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showAlertDot) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(colors.danger),
            )
        }
    }
}
