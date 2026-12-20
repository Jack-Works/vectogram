package com.vectogram.feature.auth

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.model.AppThemeMode
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.RecoveryState
import kotlinx.coroutines.delay

@Composable
fun KeyRecoveryScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val securityState by viewModel.securityState.collectAsStateWithLifecycle()
    val recoveryState = (authState as? AuthSessionState.Ready)?.session?.recoveryState
        ?: RecoveryState.UNKNOWN

    KeyRecoveryContent(
        securityState = securityState,
        recoveryState = recoveryState,
        onNavigateBack = onNavigateBack,
        onRecoveryKeyChanged = viewModel::onRecoveryKeyInputChanged,
        onSubmitRecovery = { viewModel.recoverKeys() },
        onCreateRecoveryKey = viewModel::createRecoveryKey,
        onResetRecoveryKey = viewModel::resetRecoveryKey,
        onDismissGeneratedKey = viewModel::dismissGeneratedRecoveryKey,
        modifier = modifier,
    )
}

@Composable
fun KeyRecoveryContent(
    securityState: SecurityUiState,
    recoveryState: RecoveryState,
    onNavigateBack: () -> Unit,
    onRecoveryKeyChanged: (String) -> Unit,
    onSubmitRecovery: () -> Unit,
    onCreateRecoveryKey: () -> Unit,
    onResetRecoveryKey: () -> Unit,
    onDismissGeneratedKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primaryAccent,
        unfocusedBorderColor = if (colors.themeMode == AppThemeMode.PURE_BLACK) {
            colors.textHint.copy(alpha = 0.45f)
        } else {
            colors.divider
        },
        focusedContainerColor = colors.surfaceElevated,
        unfocusedContainerColor = colors.surfaceElevated,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.primaryAccent,
        unfocusedLabelColor = colors.textSecondary,
        focusedPlaceholderColor = colors.textHint,
        unfocusedPlaceholderColor = colors.textHint,
        cursorColor = colors.primaryAccent,
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.windowBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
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
                        text = stringResource(DesignR.string.recovery_title),
                        color = colors.topBarContent,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )
                }
            }

            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header icon + description
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(colors.primaryAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Lock,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Text(
                        text = stringResource(DesignR.string.recovery_subtitle),
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Recovery key input field
                OutlinedTextField(
                    value = securityState.recoveryKeyInput,
                    onValueChange = onRecoveryKeyChanged,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !securityState.isRecovering,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(stringResource(DesignR.string.recovery_key_label)) },
                    placeholder = { Text(stringResource(DesignR.string.recovery_key_hint)) },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                    ),
                    colors = textFieldColors,
                    trailingIcon = if (securityState.recoveryKeyInput.isNotEmpty() && !securityState.isRecovering) {
                        {
                            IconButton(onClick = { onRecoveryKeyChanged("") }) {
                                Icon(
                                    imageVector = VectogramIcons.Close,
                                    contentDescription = stringResource(DesignR.string.common_close),
                                    tint = colors.textHint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )

                // Submit button
                Button(
                    onClick = onSubmitRecovery,
                    enabled = securityState.recoveryKeyInput.isNotBlank() && !securityState.isRecovering,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onAccent,
                        disabledContainerColor = colors.primaryAccent.copy(alpha = 0.42f),
                        disabledContentColor = colors.onAccent.copy(alpha = 0.78f),
                    ),
                ) {
                    if (securityState.isRecovering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.onAccent,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = stringResource(DesignR.string.recovery_submit),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Success banner
                AnimatedVisibility(
                    visible = securityState.recoverySuccess,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.verifiedGreen.copy(alpha = 0.14f))
                            .border(
                                width = 1.dp,
                                color = colors.verifiedGreen.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Ok,
                            contentDescription = null,
                            tint = colors.verifiedGreen,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(DesignR.string.recovery_success),
                            color = colors.verifiedGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                // Error banner
                AnimatedVisibility(
                    visible = securityState.errorMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Info,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = securityState.errorMessage.orEmpty(),
                            color = colors.danger,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                HorizontalDivider(color = colors.divider, thickness = 0.8.dp)

                // Generated recovery key highlight card
                val generatedKey = securityState.generatedRecoveryKey
                if (generatedKey != null) {
                    GeneratedRecoveryKeyCard(
                        recoveryKey = generatedKey,
                        onDismiss = onDismissGeneratedKey,
                    )
                }

                // Create / Reset recovery key controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (recoveryState != RecoveryState.ENABLED) {
                        OutlinedButton(
                            onClick = onCreateRecoveryKey,
                            enabled = !securityState.isGeneratingRecoveryKey,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.primaryAccent),
                        ) {
                            if (securityState.isGeneratingRecoveryKey) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primaryAccent,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(DesignR.string.security_create_recovery),
                                color = colors.primaryAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onResetRecoveryKey,
                        enabled = !securityState.isGeneratingRecoveryKey,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.65f)),
                    ) {
                        if (securityState.isGeneratingRecoveryKey && recoveryState == RecoveryState.ENABLED) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.danger,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(DesignR.string.security_reset_recovery),
                            color = colors.danger,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GeneratedRecoveryKeyCard(
    recoveryKey: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors
    val context = LocalContext.current
    var copied by remember(recoveryKey) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2400L)
            copied = false
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.primaryAccent.copy(alpha = if (colors.isDark) 0.14f else 0.07f),
        border = BorderStroke(1.4.dp, colors.primaryAccent.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = VectogramIcons.Lock,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(DesignR.string.recovery_generated_title),
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = VectogramIcons.Close,
                        contentDescription = stringResource(DesignR.string.common_close),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = stringResource(DesignR.string.recovery_generated_desc),
                color = colors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.codeBlockBackground)
                    .border(
                        width = 0.8.dp,
                        color = colors.divider,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = recoveryKey,
                        color = colors.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Button(
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Vectogram Recovery Key", recoveryKey))
                    copied = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (copied) colors.verifiedGreen else colors.primaryAccent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Icon(
                    imageVector = if (copied) VectogramIcons.Ok else VectogramIcons.Copy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (copied) DesignR.string.recovery_copied else DesignR.string.recovery_copy,
                    ),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
