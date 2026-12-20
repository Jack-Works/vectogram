package com.vectogram.feature.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val BubbleTailWidth: Dp = 6.dp

/**
 * Telegram Android 12.1.1 classic message bubble shape with dynamic grouped corners
 * and a curved bottom tail on the final message of each sender group.
 */
class TelegramBubbleShape(
    private val isMine: Boolean,
    private val groupPosition: BubbleGroupPosition,
    private val hasTail: Boolean,
    private val outerCorner: Dp = 16.dp,
    private val groupedCorner: Dp = 5.dp,
    private val tailWidth: Dp = BubbleTailWidth,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val tailPx = with(density) { tailWidth.toPx() }
        val bigR = with(density) { outerCorner.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val smallR = with(density) { groupedCorner.toPx() }.coerceAtMost(bigR)

        val isTopGrouped = groupPosition == BubbleGroupPosition.MIDDLE || groupPosition == BubbleGroupPosition.LAST
        val isBottomGrouped = groupPosition == BubbleGroupPosition.FIRST || groupPosition == BubbleGroupPosition.MIDDLE

        val topLeftR = if (!isMine && isTopGrouped) smallR else bigR
        val topRightR = if (isMine && isTopGrouped) smallR else bigR
        val bottomLeftR = when {
            !isMine && hasTail -> 0f
            !isMine && isBottomGrouped -> smallR
            else -> bigR
        }
        val bottomRightR = when {
            isMine && hasTail -> 0f
            isMine && isBottomGrouped -> smallR
            else -> bigR
        }

        val left = if (!isMine) tailPx else 0f
        val right = if (isMine) (size.width - tailPx).coerceAtLeast(left + 1f) else size.width
        val top = 0f
        val bottom = size.height

        val path = Path().apply {
            // Start at top-left after corner arc
            moveTo(left + topLeftR, top)
            // Top edge
            lineTo(right - topRightR, top)
            if (topRightR > 0f) {
                arcTo(
                    rect = Rect(right - 2 * topRightR, top, right, top + 2 * topRightR),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false,
                )
            }

            // Right edge + optional outgoing tail
            if (isMine && hasTail) {
                val tailHeight = (tailPx * 2.1f).coerceAtMost((bottom - top) * 0.45f)
                lineTo(right, bottom - tailHeight)
                cubicTo(
                    right,
                    bottom - tailHeight * 0.35f,
                    right + tailPx * 0.45f,
                    bottom - tailPx * 0.15f,
                    right + tailPx,
                    bottom,
                )
                cubicTo(
                    right + tailPx * 0.25f,
                    bottom + tailPx * 0.04f,
                    right - tailPx * 0.55f,
                    bottom - tailPx * 0.05f,
                    (right - tailPx * 1.15f).coerceAtLeast(left + bottomLeftR),
                    bottom,
                )
            } else {
                lineTo(right, bottom - bottomRightR)
                if (bottomRightR > 0f) {
                    arcTo(
                        rect = Rect(right - 2 * bottomRightR, bottom - 2 * bottomRightR, right, bottom),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
            }

            // Bottom edge + optional incoming tail
            if (!isMine && hasTail) {
                val tailHeight = (tailPx * 2.1f).coerceAtMost((bottom - top) * 0.45f)
                lineTo((left + tailPx * 1.15f).coerceAtMost(right - bottomRightR), bottom)
                cubicTo(
                    left + tailPx * 0.55f,
                    bottom - tailPx * 0.05f,
                    left - tailPx * 0.25f,
                    bottom + tailPx * 0.04f,
                    left - tailPx,
                    bottom,
                )
                cubicTo(
                    left - tailPx * 0.45f,
                    bottom - tailPx * 0.15f,
                    left,
                    bottom - tailHeight * 0.35f,
                    left,
                    bottom - tailHeight,
                )
            } else {
                lineTo(left + bottomLeftR, bottom)
                if (bottomLeftR > 0f) {
                    arcTo(
                        rect = Rect(left, bottom - 2 * bottomLeftR, left + 2 * bottomLeftR, bottom),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
            }

            // Left edge back to top-left corner
            lineTo(left, top + topLeftR)
            if (topLeftR > 0f) {
                arcTo(
                    rect = Rect(left, top, left + 2 * topLeftR, top + 2 * topLeftR),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false,
                )
            }
            close()
        }

        return Outline.Generic(path)
    }
}

/**
 * Subtle Telegram-inspired geometric chat background doodle pattern.
 */
@Composable
fun TelegramChatWallpaper(
    backgroundColor: Color,
    patternTint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = backgroundColor)
        val cell = 64.dp.toPx()
        val stroke = Stroke(width = 1.2.dp.toPx())
        var y = cell * 0.4f
        var row = 0
        while (y < size.height + cell) {
            var x = if (row % 2 == 0) cell * 0.35f else cell * 0.85f
            var col = 0
            while (x < size.width + cell) {
                when ((row + col) % 3) {
                    0 -> drawCircle(
                        color = patternTint,
                        radius = 5.dp.toPx(),
                        center = Offset(x, y),
                        style = stroke,
                    )
                    1 -> {
                        val r = 4.dp.toPx()
                        drawLine(
                            color = patternTint,
                            start = Offset(x - r, y),
                            end = Offset(x + r, y),
                            strokeWidth = 1.1.dp.toPx(),
                        )
                        drawLine(
                            color = patternTint,
                            start = Offset(x, y - r),
                            end = Offset(x, y + r),
                            strokeWidth = 1.1.dp.toPx(),
                        )
                    }
                    else -> drawCircle(
                        color = patternTint.copy(alpha = patternTint.alpha * 0.7f),
                        radius = 2.dp.toPx(),
                        center = Offset(x, y),
                    )
                }
                x += cell
                col++
            }
            y += cell
            row++
        }
    }
}
