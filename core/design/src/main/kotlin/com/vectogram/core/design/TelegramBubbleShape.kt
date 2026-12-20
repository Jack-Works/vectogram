package com.vectogram.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Position of a message bubble inside a consecutive group sent by the same user.
 */
enum class BubbleGroupPosition {
    SINGLE,
    FIRST,
    MIDDLE,
    LAST,
}

/**
 * Resolves the [BubbleGroupPosition] for an item based on whether adjacent messages
 * belong to the same sender within the grouping window.
 */
fun resolveBubbleGroupPosition(
    sameAsPrevious: Boolean,
    sameAsNext: Boolean,
): BubbleGroupPosition = when {
    !sameAsPrevious && !sameAsNext -> BubbleGroupPosition.SINGLE
    !sameAsPrevious && sameAsNext -> BubbleGroupPosition.FIRST
    sameAsPrevious && sameAsNext -> BubbleGroupPosition.MIDDLE
    else -> BubbleGroupPosition.LAST
}

/**
 * Classic Telegram Android 12.1.1 message bubble shape with asymmetric grouped corners
 * and a smooth curved tail on [BubbleGroupPosition.SINGLE] and [BubbleGroupPosition.LAST].
 *
 * The sender-side edge reserves [tailWidth] inside the shape bounds so all bubbles in a group
 * align cleanly along the same vertical wall while the tail flares out smoothly without clipping.
 */
@Immutable
data class TelegramBubbleShape(
    val isOutgoing: Boolean,
    val position: BubbleGroupPosition = BubbleGroupPosition.SINGLE,
    val largeCorner: Dp = 18.dp,
    val smallCorner: Dp = 6.dp,
    val tailWidth: Dp = 7.dp,
    val tailHeight: Dp = 12.dp,
) : Shape {

    val hasTail: Boolean
        get() = position == BubbleGroupPosition.SINGLE || position == BubbleGroupPosition.LAST

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Generic(Path())
        }

        val tailOnRight = if (layoutDirection == LayoutDirection.Ltr) isOutgoing else !isOutgoing
        val w = size.width
        val h = size.height

        val rawTailW = with(density) { tailWidth.toPx() }
        val rawTailH = with(density) { tailHeight.toPx() }
        val rawLarge = with(density) { largeCorner.toPx() }
        val rawSmall = with(density) { smallCorner.toPx() }
        val tipRadius = with(density) { 1.25.dp.toPx() }

        // Keep tail width safe for very narrow bubbles.
        val effectiveTailW = rawTailW.coerceIn(0f, (w * 0.25f).coerceAtLeast(0f))
        val bodyLeft = if (tailOnRight) 0f else effectiveTailW
        val bodyRight = if (tailOnRight) w - effectiveTailW else w
        val bodyWidth = (bodyRight - bodyLeft).coerceAtLeast(0f)

        val maxRadius = minOf(bodyWidth / 2f, h / 2f).coerceAtLeast(0f)
        val largeR = rawLarge.coerceIn(0f, maxRadius)
        val smallR = rawSmall.coerceIn(0f, maxRadius)

        val topSenderR = when (position) {
            BubbleGroupPosition.SINGLE, BubbleGroupPosition.FIRST -> largeR
            BubbleGroupPosition.MIDDLE, BubbleGroupPosition.LAST -> smallR
        }
        val bottomSenderR = when (position) {
            BubbleGroupPosition.FIRST, BubbleGroupPosition.MIDDLE -> smallR
            BubbleGroupPosition.SINGLE, BubbleGroupPosition.LAST -> 0f
        }

        val topLeftR = if (tailOnRight) largeR else topSenderR
        val topRightR = if (tailOnRight) topSenderR else largeR
        val bottomLeftR = if (tailOnRight) largeR else bottomSenderR
        val bottomRightR = if (tailOnRight) bottomSenderR else largeR

        val path = Path().apply {
            if (!hasTail || effectiveTailW <= 0.5f) {
                buildRoundedBody(
                    left = bodyLeft,
                    top = 0f,
                    right = bodyRight,
                    bottom = h,
                    tl = topLeftR,
                    tr = topRightR,
                    br = bottomRightR,
                    bl = bottomLeftR,
                )
            } else if (tailOnRight) {
                val effectiveTailH = rawTailH.coerceIn(0f, (h - topRightR).coerceAtLeast(0f))
                val clampedTip = tipRadius.coerceIn(0f, minOf(effectiveTailW * 0.35f, effectiveTailH * 0.25f))

                // Start at top-left after top-left arc
                moveTo(bodyLeft + topLeftR, 0f)
                // Top edge
                lineTo(bodyRight - topRightR, 0f)
                // Top-right corner
                if (topRightR > 0f) {
                    arcTo(
                        rect = Rect(bodyRight - 2f * topRightR, 0f, bodyRight, 2f * topRightR),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                // Right vertical edge down to start of tail flare
                lineTo(bodyRight, h - effectiveTailH)
                // Smooth concave Telegram tail sweeping outward to bottom-right tip
                cubicTo(
                    x1 = bodyRight,
                    y1 = h - effectiveTailH * 0.44f,
                    x2 = bodyRight + effectiveTailW * 0.34f,
                    y2 = h - effectiveTailH * 0.10f,
                    x3 = w - clampedTip * 0.35f,
                    y3 = h - clampedTip * 0.85f,
                )
                // Soft rounded tip at bottom-right
                quadraticTo(
                    x1 = w,
                    y1 = h,
                    x2 = w - clampedTip * 1.4f,
                    y2 = h,
                )
                // Bottom edge straight back to bottom-left corner
                lineTo(bodyLeft + bottomLeftR, h)
                // Bottom-left corner
                if (bottomLeftR > 0f) {
                    arcTo(
                        rect = Rect(bodyLeft, h - 2f * bottomLeftR, bodyLeft + 2f * bottomLeftR, h),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                // Left edge
                lineTo(bodyLeft, topLeftR)
                // Top-left corner
                if (topLeftR > 0f) {
                    arcTo(
                        rect = Rect(bodyLeft, 0f, bodyLeft + 2f * topLeftR, 2f * topLeftR),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                close()
            } else {
                val effectiveTailH = rawTailH.coerceIn(0f, (h - topLeftR).coerceAtLeast(0f))
                val clampedTip = tipRadius.coerceIn(0f, minOf(effectiveTailW * 0.35f, effectiveTailH * 0.25f))

                // Start at top-left after top-left arc
                moveTo(bodyLeft + topLeftR, 0f)
                // Top edge
                lineTo(bodyRight - topRightR, 0f)
                // Top-right corner
                if (topRightR > 0f) {
                    arcTo(
                        rect = Rect(bodyRight - 2f * topRightR, 0f, bodyRight, 2f * topRightR),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                // Right edge
                lineTo(bodyRight, h - bottomRightR)
                // Bottom-right corner
                if (bottomRightR > 0f) {
                    arcTo(
                        rect = Rect(bodyRight - 2f * bottomRightR, h - 2f * bottomRightR, bodyRight, h),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                // Bottom edge straight to bottom-left tail tip
                lineTo(clampedTip * 1.4f, h)
                // Soft rounded tip at bottom-left
                quadraticTo(
                    x1 = 0f,
                    y1 = h,
                    x2 = clampedTip * 0.35f,
                    y2 = h - clampedTip * 0.85f,
                )
                // Smooth concave Telegram tail sweeping back into left vertical wall
                cubicTo(
                    x1 = bodyLeft - effectiveTailW * 0.34f,
                    y1 = h - effectiveTailH * 0.10f,
                    x2 = bodyLeft,
                    y2 = h - effectiveTailH * 0.44f,
                    x3 = bodyLeft,
                    y3 = h - effectiveTailH,
                )
                // Left edge up to top-left corner
                lineTo(bodyLeft, topLeftR)
                // Top-left corner
                if (topLeftR > 0f) {
                    arcTo(
                        rect = Rect(bodyLeft, 0f, bodyLeft + 2f * topLeftR, 2f * topLeftR),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                close()
            }
        }

        return Outline.Generic(path)
    }

    private fun Path.buildRoundedBody(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        tl: Float,
        tr: Float,
        br: Float,
        bl: Float,
    ) {
        moveTo(left + tl, top)
        lineTo(right - tr, top)
        if (tr > 0f) {
            arcTo(Rect(right - 2f * tr, top, right, top + 2f * tr), -90f, 90f, false)
        }
        lineTo(right, bottom - br)
        if (br > 0f) {
            arcTo(Rect(right - 2f * br, bottom - 2f * br, right, bottom), 0f, 90f, false)
        }
        lineTo(left + bl, bottom)
        if (bl > 0f) {
            arcTo(Rect(left, bottom - 2f * bl, left + 2f * bl, bottom), 90f, 90f, false)
        }
        lineTo(left, top + tl)
        if (tl > 0f) {
            arcTo(Rect(left, top, left + 2f * tl, top + 2f * tl), 180f, 90f, false)
        }
        close()
    }
}
