package com.vectogram.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.RadioButtonDefaults

/**
 * Classic Telegram Android 12.1.1 56dp top app bar with optional subtitle,
 * leading navigation area, trailing action slots, and a crisp bottom Miuix divider.
 */
@Composable
fun TelegramTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    showDivider: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.statusBars,
    backgroundColor: Color = VectogramTheme.colors.topBarBackground,
    contentColor: Color = VectogramTheme.colors.topBarContent,
    subtitleColor: Color = VectogramTheme.colors.topBarSubtitle,
) {
    val colors = VectogramTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(
                    start = if (navigationIcon != null) 4.dp else 16.dp,
                    end = 4.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    navigationIcon()
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (titleContent != null) {
                    titleContent()
                } else {
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = title,
                            color = contentColor,
                            fontSize = if (subtitle.isNullOrBlank()) 20.sp else 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = subtitleColor,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.divider,
            )
        }
    }
}

/**
 * Expandable inline search top bar styled after Telegram Android 12.1.1.
 */
@Composable
fun TelegramSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onClear: () -> Unit = { onQueryChange("") },
    onSearch: (() -> Unit)? = null,
    autoFocus: Boolean = true,
    showDivider: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    val colors = VectogramTheme.colors
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.topBarBackground)
            .windowInsetsPadding(windowInsets),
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
                    contentDescription = stringResource(R.string.common_back),
                    tint = colors.topBarContent,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.topBarContent,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    cursorBrush = SolidColor(colors.primaryAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSearch?.invoke() },
                    ),
                    decorationBox = { innerTextField ->
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = colors.textHint,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    },
                )
            }

            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = VectogramIcons.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = colors.topBarSubtitle,
                    )
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.divider,
            )
        }
    }
}

/**
 * Classic Telegram blue section header used in settings and grouped lists.
 */
@Composable
fun TelegramSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = VectogramTheme.colors.primaryAccent,
) {
    Text(
        text = title,
        color = color,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
    )
}

/**
 * Classic Telegram settings row with optional leading icon, subtitle, trailing slot,
 * and an indented Miuix [HorizontalDivider].
 */
@Composable
fun TelegramSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = VectogramTheme.colors.textSecondary,
    titleColor: Color = VectogramTheme.colors.textPrimary,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = VectogramTheme.colors
    val contentAlpha = if (enabled) 1f else 0.45f
    val dividerStartIndent: Dp = if (leadingIcon != null) 56.dp else 16.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(enabled = enabled, onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingIconTint.copy(alpha = contentAlpha),
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    color = titleColor.copy(alpha = contentAlpha),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = colors.textSecondary.copy(alpha = contentAlpha),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            }

            if (trailing != null) {
                Spacer(modifier = Modifier.width(12.dp))
                trailing()
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = dividerStartIndent),
                thickness = 0.5.dp,
                color = colors.divider,
            )
        }
    }
}

/**
 * Convenience settings row pairing [TelegramSettingRow] with a pruned Miuix [RadioButton].
 */
@Composable
fun TelegramRadioRow(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    showDivider: Boolean = true,
    enabled: Boolean = true,
) {
    val colors = VectogramTheme.colors
    TelegramSettingRow(
        title = title,
        subtitle = subtitle,
        leadingIcon = leadingIcon,
        showDivider = showDivider,
        enabled = enabled,
        onClick = onSelect,
        modifier = modifier,
        trailing = {
            RadioButton(
                selected = selected,
                onClick = onSelect,
                enabled = enabled,
                colors = RadioButtonDefaults.radioButtonColors(
                    selectedColor = colors.primaryAccent,
                    disabledSelectedColor = colors.primaryAccent.copy(alpha = 0.4f),
                ),
            )
        },
    )
}

/**
 * Convenience settings row pairing [TelegramSettingRow] with [VectogramSwitch].
 */
@Composable
fun TelegramSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    showDivider: Boolean = true,
    enabled: Boolean = true,
) {
    TelegramSettingRow(
        title = title,
        subtitle = subtitle,
        leadingIcon = leadingIcon,
        showDivider = showDivider,
        enabled = enabled,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier,
        trailing = {
            VectogramSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/**
 * Centered Telegram-style empty state placeholder with optional tinted icon circle and CTA button.
 */
@Composable
fun TelegramEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = VectogramTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(colors.primaryAccent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )

        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
        }

        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/**
 * Color style for [TelegramUnreadBadge]:
 * - [AUTO]: follows [VectogramColors.unreadBadge] (green in White theme, blue in Dark/Black themes).
 * - [GREEN]: explicit classic Telegram green capsule (`#4ECC5E`).
 * - [BLUE]: explicit Telegram accent blue capsule.
 * - [MUTED]: muted gray capsule (`VectogramColors.unreadBadgeMuted`).
 */
enum class UnreadBadgeStyle {
    AUTO,
    GREEN,
    BLUE,
    MUTED,
}

private val TelegramClassicGreenBadge = Color(0xFF4ECC5E)

/**
 * Telegram Android 12.1.1 capsule unread counter badge supporting green, blue, and muted gray variants.
 */
@Composable
fun TelegramUnreadBadge(
    count: Int,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    style: UnreadBadgeStyle = UnreadBadgeStyle.AUTO,
    maxDisplayCount: Int = 999,
) {
    if (count <= 0) return
    val colors = VectogramTheme.colors
    val badgeColor = when {
        muted || style == UnreadBadgeStyle.MUTED -> colors.unreadBadgeMuted
        style == UnreadBadgeStyle.GREEN -> TelegramClassicGreenBadge
        style == UnreadBadgeStyle.BLUE -> colors.primaryAccent
        else -> colors.unreadBadge
    }
    val label = if (count > maxDisplayCount) "$maxDisplayCount+" else count.toString()

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clip(CircleShape)
            .background(badgeColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.unreadBadgeText,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
