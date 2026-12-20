package com.vectogram.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.model.AppLanguage
import com.vectogram.core.model.AppThemeMode

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier,
    onLanguageSelected: ((AppLanguage) -> Unit)? = null,
) {
    val loginState by viewModel.loginState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    LoginScreenContent(
        state = loginState,
        themeMode = preferences.themeMode,
        language = preferences.language,
        presetServers = AuthViewModel.PRESET_HOMESERVERS,
        onCycleTheme = viewModel::cycleThemeMode,
        onSelectLanguage = { selected ->
            viewModel.setLanguage(selected)
            onLanguageSelected?.invoke(selected)
        },
        onSelectPresetServer = viewModel::selectPresetHomeserver,
        onHomeserverChanged = viewModel::onHomeserverChanged,
        onDiscoverHomeserver = { viewModel.discoverHomeserver() },
        onUsernameChanged = viewModel::onUsernameChanged,
        onPasswordChanged = viewModel::onPasswordChanged,
        onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
        onSubmitLogin = viewModel::loginWithPassword,
        modifier = modifier,
    )
}

@Composable
fun LoginScreenContent(
    state: LoginUiState,
    themeMode: AppThemeMode,
    language: AppLanguage,
    presetServers: List<String>,
    onCycleTheme: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectPresetServer: (String) -> Unit,
    onHomeserverChanged: (String) -> Unit,
    onDiscoverHomeserver: () -> Unit,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmitLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors
    val focusManager = LocalFocusManager.current
    var showLanguageMenu by remember { mutableStateOf(false) }

    val themeLabel = when (themeMode) {
        AppThemeMode.WHITE -> stringResource(DesignR.string.theme_white)
        AppThemeMode.DARK_GRAY -> stringResource(DesignR.string.theme_dark_gray)
        AppThemeMode.PURE_BLACK -> stringResource(DesignR.string.theme_pure_black)
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primaryAccent,
        unfocusedBorderColor = if (colors.themeMode == AppThemeMode.PURE_BLACK) {
            colors.textHint.copy(alpha = 0.45f)
        } else {
            colors.divider
        },
        focusedContainerColor = if (colors.themeMode == AppThemeMode.WHITE) {
            colors.surface
        } else {
            colors.surfaceElevated
        },
        unfocusedContainerColor = if (colors.themeMode == AppThemeMode.WHITE) {
            colors.surfaceElevated.copy(alpha = 0.55f)
        } else {
            colors.surfaceElevated
        },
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
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with quick Theme & Language switchers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceElevated,
                    border = if (colors.themeMode == AppThemeMode.PURE_BLACK) {
                        BorderStroke(1.dp, colors.divider)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onCycleTheme),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = VectogramIcons.Theme,
                            contentDescription = stringResource(DesignR.string.settings_theme),
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = themeLabel,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box {
                    IconButton(onClick = { showLanguageMenu = true }) {
                        Icon(
                            imageVector = VectogramIcons.Translate,
                            contentDescription = stringResource(DesignR.string.settings_language),
                            tint = colors.topBarContent,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false },
                        containerColor = colors.surfaceElevated,
                    ) {
                        LanguageMenuOption(
                            label = stringResource(DesignR.string.lang_system),
                            selected = language == AppLanguage.SYSTEM,
                            onClick = {
                                showLanguageMenu = false
                                onSelectLanguage(AppLanguage.SYSTEM)
                            },
                        )
                        LanguageMenuOption(
                            label = stringResource(DesignR.string.lang_zh_cn),
                            selected = language == AppLanguage.ZH_CN,
                            onClick = {
                                showLanguageMenu = false
                                onSelectLanguage(AppLanguage.ZH_CN)
                            },
                        )
                        LanguageMenuOption(
                            label = stringResource(DesignR.string.lang_zh_tw),
                            selected = language == AppLanguage.ZH_TW,
                            onClick = {
                                showLanguageMenu = false
                                onSelectLanguage(AppLanguage.ZH_TW)
                            },
                        )
                        LanguageMenuOption(
                            label = stringResource(DesignR.string.lang_en),
                            selected = language == AppLanguage.EN,
                            onClick = {
                                showLanguageMenu = false
                                onSelectLanguage(AppLanguage.EN)
                            },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Centered Telegram-blue circular hero icon
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF56B4F9),
                                    colors.primaryAccent,
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = TelegramPaperPlaneIcon,
                        contentDescription = stringResource(DesignR.string.app_name),
                        tint = Color.White,
                        modifier = Modifier
                            .size(44.dp)
                            .padding(end = 3.dp, top = 1.dp),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(DesignR.string.auth_welcome_title),
                    color = colors.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(DesignR.string.auth_welcome_subtitle),
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 340.dp),
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Popular homeserver preset chips
                Text(
                    text = stringResource(DesignR.string.auth_preset_servers),
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presetServers.forEach { server ->
                        val isSelected = state.homeserver.trim().equals(server, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) {
                                colors.primaryAccent.copy(alpha = 0.14f)
                            } else {
                                colors.surfaceElevated
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) colors.primaryAccent else colors.divider,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = !state.isLoggingIn) {
                                    onSelectPresetServer(server)
                                },
                        ) {
                            Text(
                                text = server,
                                color = if (isSelected) colors.primaryAccent else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Homeserver input + auto-discovery status
                OutlinedTextField(
                    value = state.homeserver,
                    onValueChange = onHomeserverChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.isLoggingIn,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(stringResource(DesignR.string.auth_homeserver_label)) },
                    placeholder = { Text(stringResource(DesignR.string.auth_homeserver_hint)) },
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            onDiscoverHomeserver()
                            focusManager.moveFocus(FocusDirection.Down)
                        },
                    ),
                    trailingIcon = {
                        when {
                            state.isDiscoveringHomeserver -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primaryAccent,
                                )
                            }

                            state.discoveredHomeserver != null -> {
                                IconButton(onClick = onDiscoverHomeserver) {
                                    Icon(
                                        imageVector = VectogramIcons.Ok,
                                        contentDescription = stringResource(
                                            DesignR.string.auth_server_verified,
                                            state.discoveredHomeserver,
                                        ),
                                        tint = colors.verifiedGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            else -> {
                                IconButton(
                                    onClick = onDiscoverHomeserver,
                                    enabled = state.homeserver.isNotBlank() && !state.isLoggingIn,
                                ) {
                                    Icon(
                                        imageVector = VectogramIcons.Refresh,
                                        contentDescription = stringResource(DesignR.string.auth_discovering_server),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    },
                )

                // Homeserver discovery feedback line
                AnimatedVisibility(
                    visible = state.isDiscoveringHomeserver ||
                        state.discoveredHomeserver != null ||
                        state.homeserverError != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when {
                            state.isDiscoveringHomeserver -> {
                                Text(
                                    text = stringResource(DesignR.string.auth_discovering_server),
                                    color = colors.primaryAccent,
                                    fontSize = 12.sp,
                                )
                            }

                            state.discoveredHomeserver != null -> {
                                Icon(
                                    imageVector = VectogramIcons.Check,
                                    contentDescription = null,
                                    tint = colors.verifiedGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(
                                        DesignR.string.auth_server_verified,
                                        state.discoveredHomeserver,
                                    ),
                                    color = colors.verifiedGreen,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            state.homeserverError != null -> {
                                Text(
                                    text = state.homeserverError,
                                    color = colors.danger,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Username or Matrix ID
                OutlinedTextField(
                    value = state.username,
                    onValueChange = onUsernameChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.isLoggingIn,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(stringResource(DesignR.string.auth_username_label)) },
                    placeholder = { Text(stringResource(DesignR.string.auth_username_hint)) },
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Password with visibility toggle
                OutlinedTextField(
                    value = state.password,
                    onValueChange = onPasswordChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !state.isLoggingIn,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(stringResource(DesignR.string.auth_password_label)) },
                    placeholder = { Text(stringResource(DesignR.string.auth_password_hint)) },
                    colors = textFieldColors,
                    visualTransformation = if (state.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            if (state.canSubmit) onSubmitLogin()
                        },
                    ),
                    trailingIcon = {
                        IconButton(onClick = onTogglePasswordVisibility) {
                            Icon(
                                imageVector = if (state.isPasswordVisible) EyeOffIcon else EyeOpenIcon,
                                contentDescription = stringResource(DesignR.string.auth_password_label),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    },
                )

                // Login error banner
                AnimatedVisibility(
                    visible = state.loginError != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val errorText = state.loginError.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.danger.copy(alpha = 0.11f))
                            .border(
                                width = 1.dp,
                                color = colors.danger.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            text = stringResource(DesignR.string.auth_login_failed, errorText),
                            color = colors.danger,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Sign In CTA button
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onSubmitLogin()
                    },
                    enabled = state.canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onAccent,
                        disabledContainerColor = colors.primaryAccent.copy(alpha = 0.42f),
                        disabledContentColor = colors.onAccent.copy(alpha = 0.78f),
                    ),
                ) {
                    if (state.isLoggingIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = colors.onAccent,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(DesignR.string.auth_signing_in),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Text(
                            text = stringResource(DesignR.string.auth_sign_in),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun LanguageMenuOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VectogramTheme.colors
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (selected) colors.primaryAccent else colors.textPrimary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = VectogramIcons.Check,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
        onClick = onClick,
    )
}

private val TelegramPaperPlaneIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TelegramPaperPlane",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(20.665f, 3.717f)
            lineTo(2.935f, 10.554f)
            curveTo(1.725f, 11.04f, 1.732f, 11.715f, 2.713f, 12.016f)
            lineTo(7.265f, 13.436f)
            lineTo(17.797f, 6.791f)
            curveTo(18.295f, 6.488f, 18.75f, 6.651f, 18.376f, 6.983f)
            lineTo(9.843f, 14.684f)
            horizontalLineTo(9.841f)
            lineTo(9.843f, 14.685f)
            lineTo(9.529f, 19.377f)
            curveTo(9.989f, 19.377f, 10.192f, 19.166f, 10.45f, 18.917f)
            lineTo(12.661f, 16.767f)
            lineTo(17.26f, 20.164f)
            curveTo(18.108f, 20.631f, 18.717f, 20.391f, 18.928f, 19.379f)
            lineTo(21.947f, 5.151f)
            curveTo(22.256f, 3.912f, 21.474f, 3.351f, 20.665f, 3.717f)
            close()
        }
    }.build()
}

private val EyeOpenIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EyeOpen",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(2.2f, 12f)
            curveTo(4.1f, 7.8f, 7.8f, 5.5f, 12f, 5.5f)
            curveTo(16.2f, 5.5f, 19.9f, 7.8f, 21.8f, 12f)
            curveTo(19.9f, 16.2f, 16.2f, 18.5f, 12f, 18.5f)
            curveTo(7.8f, 18.5f, 4.1f, 16.2f, 2.2f, 12f)
            close()
            moveTo(15f, 12f)
            curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
            curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
            curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
            curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
            close()
        }
    }.build()
}

private val EyeOffIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EyeOff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 3f)
            lineTo(21f, 21f)
            moveTo(10.6f, 10.6f)
            curveTo(10.2f, 11f, 10f, 11.5f, 10f, 12f)
            curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
            curveTo(12.5f, 14f, 13f, 13.8f, 13.4f, 13.4f)
            moveTo(6.7f, 6.7f)
            curveTo(4.7f, 8f, 3.2f, 9.8f, 2.2f, 12f)
            curveTo(4.1f, 16.2f, 7.8f, 18.5f, 12f, 18.5f)
            curveTo(13.9f, 18.5f, 15.6f, 18f, 17.2f, 17.2f)
            moveTo(9.9f, 5.8f)
            curveTo(10.6f, 5.6f, 11.3f, 5.5f, 12f, 5.5f)
            curveTo(16.2f, 5.5f, 19.9f, 7.8f, 21.8f, 12f)
            curveTo(21.1f, 13.5f, 20.1f, 14.9f, 18.9f, 16f)
        }
    }.build()
}
