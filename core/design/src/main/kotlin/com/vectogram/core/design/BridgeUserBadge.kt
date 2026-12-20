package com.vectogram.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Global toggle indicating whether bridge suffixes (" (Telegram)", " (Discord)", " (Twitter)")
 * should be stripped from display names and rendered as circular platform badges.
 */
val LocalRenderBridgeUserSuffix = compositionLocalOf { true }

enum class BridgePlatform(val suffix: String) {
    TELEGRAM(" (Telegram)"),
    DISCORD(" (Discord)"),
    TWITTER(" (Twitter)"),
}

data class ParsedBridgeUserName(
    val displayName: String,
    val platform: BridgePlatform?,
)

/**
 * Pure Kotlin parser: if [enabled] is true and [rawName] ends with " (Telegram)", " (Discord)",
 * or " (Twitter)" (leaving a non-blank name), strips the suffix and returns the matched platform.
 */
fun parseBridgeUserName(
    rawName: String,
    enabled: Boolean = true,
): ParsedBridgeUserName {
    if (!enabled || rawName.isEmpty()) {
        return ParsedBridgeUserName(displayName = rawName, platform = null)
    }
    val trimmedEnd = rawName.trimEnd()
    for (platform in BridgePlatform.entries) {
        if (trimmedEnd.endsWith(platform.suffix)) {
            val stripped = trimmedEnd.removeSuffix(platform.suffix).trimEnd()
            if (stripped.isNotEmpty()) {
                return ParsedBridgeUserName(displayName = stripped, platform = platform)
            }
        }
    }
    return ParsedBridgeUserName(displayName = rawName, platform = null)
}

/**
 * Renders a crisp circular brand badge for Telegram, Discord, or Twitter using pure vector Canvas.
 */
@Composable
fun BridgePlatformBadge(
    platform: BridgePlatform,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = minOf(w, h) * 0.5f
        val center = Offset(w * 0.5f, h * 0.5f)

        when (platform) {
            BridgePlatform.TELEGRAM -> {
                drawCircle(color = Color(0xFF2AABEE), radius = r, center = center)
                // Paper plane silhouette
                val plane = Path().apply {
                    moveTo(w * 0.76f, h * 0.27f)
                    lineTo(w * 0.21f, h * 0.49f)
                    lineTo(w * 0.40f, h * 0.56f)
                    lineTo(w * 0.67f, h * 0.37f)
                    lineTo(w * 0.47f, h * 0.60f)
                    lineTo(w * 0.64f, h * 0.74f)
                    close()
                }
                drawPath(path = plane, color = Color.White)
                // Small lower fold wing
                val fold = Path().apply {
                    moveTo(w * 0.41f, h * 0.57f)
                    lineTo(w * 0.44f, h * 0.72f)
                    lineTo(w * 0.52f, h * 0.63f)
                    close()
                }
                drawPath(path = fold, color = Color(0xFFD6EEF9))
            }

            BridgePlatform.DISCORD -> {
                val bg = Color(0xFF5865F2)
                drawCircle(color = bg, radius = r, center = center)
                // Classic Discord Clyde gamepad silhouette
                val clyde = Path().apply {
                    moveTo(w * 0.33f, h * 0.31f)
                    quadraticTo(w * 0.41f, h * 0.28f, w * 0.45f, h * 0.32f)
                    lineTo(w * 0.55f, h * 0.32f)
                    quadraticTo(w * 0.59f, h * 0.28f, w * 0.67f, h * 0.31f)
                    quadraticTo(w * 0.78f, h * 0.44f, w * 0.79f, h * 0.64f)
                    quadraticTo(w * 0.72f, h * 0.71f, w * 0.63f, h * 0.72f)
                    lineTo(w * 0.58f, h * 0.65f)
                    quadraticTo(w * 0.50f, h * 0.67f, w * 0.42f, h * 0.65f)
                    lineTo(w * 0.37f, h * 0.72f)
                    quadraticTo(w * 0.28f, h * 0.71f, w * 0.21f, h * 0.64f)
                    quadraticTo(w * 0.22f, h * 0.44f, w * 0.33f, h * 0.31f)
                    close()
                }
                drawPath(path = clyde, color = Color.White)
                // Two eyes
                drawCircle(color = bg, radius = w * 0.068f, center = Offset(w * 0.405f, h * 0.515f))
                drawCircle(color = bg, radius = w * 0.068f, center = Offset(w * 0.595f, h * 0.515f))
            }

            BridgePlatform.TWITTER -> {
                drawCircle(color = Color(0xFF1DA1F2), radius = r, center = center)
                // Classic Twitter bird silhouette
                val bird = Path().apply {
                    moveTo(w * 0.79f, h * 0.35f)
                    quadraticTo(w * 0.74f, h * 0.37f, w * 0.71f, h * 0.37f)
                    quadraticTo(w * 0.74f, h * 0.34f, w * 0.76f, h * 0.30f)
                    quadraticTo(w * 0.71f, h * 0.33f, w * 0.66f, h * 0.34f)
                    quadraticTo(w * 0.61f, h * 0.28f, w * 0.53f, h * 0.31f)
                    quadraticTo(w * 0.47f, h * 0.34f, w * 0.49f, h * 0.43f)
                    quadraticTo(w * 0.36f, h * 0.42f, w * 0.27f, h * 0.32f)
                    quadraticTo(w * 0.23f, h * 0.39f, w * 0.30f, h * 0.46f)
                    quadraticTo(w * 0.26f, h * 0.46f, w * 0.24f, h * 0.45f)
                    quadraticTo(w * 0.24f, h * 0.52f, w * 0.32f, h * 0.55f)
                    quadraticTo(w * 0.29f, h * 0.56f, w * 0.27f, h * 0.56f)
                    quadraticTo(w * 0.29f, h * 0.62f, w * 0.37f, h * 0.63f)
                    quadraticTo(w * 0.31f, h * 0.68f, w * 0.22f, h * 0.68f)
                    quadraticTo(w * 0.31f, h * 0.74f, w * 0.44f, h * 0.73f)
                    quadraticTo(w * 0.66f, h * 0.72f, w * 0.73f, h * 0.46f)
                    quadraticTo(w * 0.73f, h * 0.44f, w * 0.73f, h * 0.42f)
                    quadraticTo(w * 0.77f, h * 0.39f, w * 0.79f, h * 0.35f)
                    close()
                }
                drawPath(path = bird, color = Color.White)
            }
        }
    }
}

/**
 * Displays a user or room name while honoring [LocalRenderBridgeUserSuffix].
 * When matched, removes the bridge suffix and shows the circular platform icon immediately to the right.
 */
@Composable
fun BridgeAwareUserNameText(
    rawName: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    badgeSize: Dp = 14.dp,
    badgeSpacing: Dp = 4.dp,
    enabled: Boolean = LocalRenderBridgeUserSuffix.current,
) {
    val parsed = parseBridgeUserName(rawName = rawName, enabled = enabled)
    if (parsed.platform == null) {
        Text(
            text = parsed.displayName,
            color = color,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier,
        )
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = parsed.displayName,
                color = color,
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = fontWeight,
                maxLines = maxLines,
                overflow = overflow,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(badgeSpacing))
            BridgePlatformBadge(
                platform = parsed.platform,
                size = badgeSize,
            )
        }
    }
}
