package com.vectogram.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.design.TelegramAvatar
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.RecoveryState
import com.vectogram.core.model.UserSession

@Composable
fun SecurityCenterScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onOpenKeyRecovery: () -> Unit,
    modifier: Modifier = Modifier,
    showVerificationOverlay: Boolean = false,
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val securityState by viewModel.securityState.collectAsStateWithLifecycle()
    val session = (authState as? AuthSessionState.Ready)?.session

    SecurityCenterContent(
        session = session,
        securityState = securityState,
        onNavigateBack = onNavigateBack,
        onRefreshStatus = viewModel::refreshSecurityStatus,
        onOpenKeyRecovery = onOpenKeyRecovery,
        onStartSelfVerification = viewModel::requestSelfVerification,
        onCreateRecoveryKey = viewModel::createRecoveryKey,
        onResetRecoveryKey = viewModel::resetRecoveryKey,
        onDismissGeneratedKey = viewModel::dismissGeneratedRecoveryKey,
        modifier = modifier,
    )

    if (showVerificationOverlay) {
        CrossVerificationOverlay(viewModel = viewModel)
    }
}

@Composable
fun SecurityCenterContent(
    session: UserSession?,
    securityState: SecurityUiState,
    onNavigateBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenKeyRecovery: () -> Unit,
    onStartSelfVerification: () -> Unit,
    onCreateRecoveryKey: () -> Unit,
    onResetRecoveryKey: () -> Unit,
    onDismissGeneratedKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.windowBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            // Classic Telegram 56dp Top Bar
            Surface(
                color = colors.topBarBackground,
                shadowElevation = if (colors.isDark) 0.dp else 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = VectogramIcons.Back,
                            contentDescription = stringResource(DesignR.string.common_back),
                            tint = colors.topBarContent,
                        )
                    }

                    Text(
                        text = stringResource(DesignR.string.security_title),
                        color = colors.topBarContent,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )

                    IconButton(
                        onClick = onRefreshStatus,
                        enabled = !securityState.isRefreshingStatus,
                    ) {
                        if (securityState.isRefreshingStatus) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.primaryAccent,
                            )
                        } else {
                            Icon(
                                imageVector = VectogramIcons.Refresh,
                                contentDescription = stringResource(DesignR.string.common_retry),
                                tint = colors.topBarContent,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Warning banner when current device is not verified
                if (session != null && !session.isVerified) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.warningBannerBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Info,
                            contentDescription = null,
                            tint = colors.warningBannerText,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(DesignR.string.security_unverified_banner),
                            color = colors.warningBannerText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                // Account & Device Identity Card
                if (session != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(0.8.dp, colors.divider),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                TelegramAvatar(
                                    name = session.displayName.ifBlank { session.userId },
                                    seed = session.userId,
                                    avatarUrl = session.resolvedAvatarUrl,
                                    size = 56.dp,
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = session.displayName.ifBlank { session.userId },
                                        color = colors.textPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = session.userId,
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    VerificationBadge(isVerified = session.isVerified)
                                }
                            }

                            HorizontalDivider(color = colors.divider, thickness = 0.7.dp)

                            DeviceMetaRow(
                                label = stringResource(DesignR.string.settings_device_id),
                                value = session.deviceId,
                                isMonospace = true,
                            )

                            DeviceMetaRow(
                                label = stringResource(DesignR.string.settings_homeserver),
                                value = session.homeserverUrl,
                                isMonospace = false,
                            )
                        }
                    }
                }

                // Error feedback banner
                AnimatedVisibility(
                    visible = securityState.errorMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val errorText = securityState.errorMessage.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.danger.copy(alpha = 0.11f))
                            .border(
                                width = 1.dp,
                                color = colors.danger.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Info,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = errorText,
                            color = colors.danger,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                // Generated recovery key card (if user created/reset key right from Security Center)
                val generatedKey = securityState.generatedRecoveryKey
                if (generatedKey != null) {
                    GeneratedRecoveryKeyCard(
                        recoveryKey = generatedKey,
                        onDismiss = onDismissGeneratedKey,
                    )
                }

                // Action entries card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(0.8.dp, colors.divider),
                ) {
                    Column {
                        SecurityActionRow(
                            icon = VectogramIcons.Ok,
                            iconTint = colors.primaryAccent,
                            title = stringResource(DesignR.string.security_cross_verify),
                            isBusy = securityState.isVerificationBusy,
                            onClick = onStartSelfVerification,
                        )

                        HorizontalDivider(
                            color = colors.divider,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(start = 60.dp),
                        )

                        SecurityActionRow(
                            icon = VectogramIcons.Unlock,
                            iconTint = colors.verifiedGreen,
                            title = stringResource(DesignR.string.security_recover_keys),
                            isBusy = false,
                            onClick = onOpenKeyRecovery,
                        )

                        if (session == null || session.recoveryState != RecoveryState.ENABLED) {
                            HorizontalDivider(
                                color = colors.divider,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(start = 60.dp),
                            )

                            SecurityActionRow(
                                icon = VectogramIcons.Lock,
                                iconTint = colors.primaryAccent,
                                title = stringResource(DesignR.string.security_create_recovery),
                                isBusy = securityState.isGeneratingRecoveryKey,
                                onClick = onCreateRecoveryKey,
                            )
                        }

                        if (session == null || session.recoveryState != RecoveryState.DISABLED) {
                            HorizontalDivider(
                                color = colors.divider,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(start = 60.dp),
                            )

                            SecurityActionRow(
                                icon = VectogramIcons.Refresh,
                                iconTint = colors.danger,
                                title = stringResource(DesignR.string.security_reset_recovery),
                                isBusy = securityState.isGeneratingRecoveryKey,
                                onClick = onResetRecoveryKey,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationBadge(isVerified: Boolean) {
    val colors = VectogramTheme.colors
    val badgeColor = if (isVerified) colors.verifiedGreen else colors.warningBannerText
    val bgColor = if (isVerified) {
        colors.verifiedGreen.copy(alpha = 0.14f)
    } else {
        colors.warningBannerBg
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = if (isVerified) VectogramIcons.Ok else VectogramIcons.Unlock,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = stringResource(
                if (isVerified) {
                    DesignR.string.security_verified_badge
                } else {
                    DesignR.string.security_unverified_badge
                },
            ),
            color = badgeColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun DeviceMetaRow(
    label: String,
    value: String,
    isMonospace: Boolean,
) {
    val colors = VectogramTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 13.sp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SecurityActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    isBusy: Boolean,
    onClick: () -> Unit,
) {
    val colors = VectogramTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isBusy, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )

        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.primaryAccent,
            )
        } else {
            Icon(
                imageVector = VectogramIcons.ChevronForward,
                contentDescription = null,
                tint = colors.textHint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
