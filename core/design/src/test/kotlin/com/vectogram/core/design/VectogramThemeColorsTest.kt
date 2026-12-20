package com.vectogram.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.vectogram.core.model.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class VectogramThemeColorsTest {

    private fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun allThemeModes_mapToMatchingPaletteAndDarkFlag() {
        val white = colorsForTheme(AppThemeMode.WHITE)
        val darkGray = colorsForTheme(AppThemeMode.DARK_GRAY)
        val pureBlack = colorsForTheme(AppThemeMode.PURE_BLACK)

        assertEquals(AppThemeMode.WHITE, white.themeMode)
        assertFalse(white.isDark)

        assertEquals(AppThemeMode.DARK_GRAY, darkGray.themeMode)
        assertTrue(darkGray.isDark)

        assertEquals(AppThemeMode.PURE_BLACK, pureBlack.themeMode)
        assertTrue(pureBlack.isDark)
    }

    @Test
    fun pureBlackTheme_usesTrueAmoledBlackBackgrounds() {
        val black = colorsForTheme(AppThemeMode.PURE_BLACK)
        assertEquals(Color(0xFF000000), black.windowBackground)
        assertEquals(Color(0xFF000000), black.surface)
        assertEquals(Color(0xFF000000), black.drawerBackground)
        assertEquals(Color(0xFF000000), black.chatBackground)
        assertNotEquals(black.chatBackground, black.incomingBubble)
        assertNotEquals(black.chatBackground, black.outgoingBubble)
    }

    @Test
    fun allThreeThemes_maintainHighTextReadabilityAndDistinctBubbles() {
        for (mode in AppThemeMode.entries) {
            val colors = colorsForTheme(mode)

            assertNotEquals(
                "$mode incoming and outgoing bubbles must differ",
                colors.incomingBubble,
                colors.outgoingBubble,
            )
            assertNotEquals(
                "$mode muted and active unread badges must differ",
                colors.unreadBadge,
                colors.unreadBadgeMuted,
            )

            assertTrue(
                "$mode textPrimary on windowBackground contrast too low",
                contrastRatio(colors.textPrimary, colors.windowBackground) >= 7.0f,
            )
            assertTrue(
                "$mode topBarContent on topBarBackground contrast too low",
                contrastRatio(colors.topBarContent, colors.topBarBackground) >= 7.0f,
            )
            assertTrue(
                "$mode incomingBubbleText on incomingBubble contrast too low",
                contrastRatio(colors.incomingBubbleText, colors.incomingBubble) >= 7.0f,
            )
            assertTrue(
                "$mode outgoingBubbleText on outgoingBubble contrast too low",
                contrastRatio(colors.outgoingBubbleText, colors.outgoingBubble) >= 7.0f,
            )
            assertTrue(
                "$mode drawerHeaderContent on drawerHeaderBackground contrast too low",
                contrastRatio(colors.drawerHeaderContent, colors.drawerHeaderBackground) >= 4.0f,
            )
            assertTrue(
                "$mode warningBannerText on warningBannerBg contrast too low",
                contrastRatio(colors.warningBannerText, colors.warningBannerBg) >= 4.5f,
            )
        }
    }

    @Test
    fun themePalettes_haveDistinctBackgroundLuminanceHierarchy() {
        val whiteLum = colorsForTheme(AppThemeMode.WHITE).windowBackground.luminance()
        val darkGrayLum = colorsForTheme(AppThemeMode.DARK_GRAY).windowBackground.luminance()
        val pureBlackLum = colorsForTheme(AppThemeMode.PURE_BLACK).windowBackground.luminance()

        assertTrue("White theme must be brighter than Dark Gray", whiteLum > darkGrayLum)
        assertTrue("Dark Gray theme must be brighter than Pure Black", darkGrayLum > pureBlackLum)
        assertEquals(0f, pureBlackLum, 0.0001f)
    }

    @Test
    fun bubbleGroupPosition_resolvesAllFourStatesAndTailFlags() {
        assertEquals(BubbleGroupPosition.SINGLE, resolveBubbleGroupPosition(sameAsPrevious = false, sameAsNext = false))
        assertEquals(BubbleGroupPosition.FIRST, resolveBubbleGroupPosition(sameAsPrevious = false, sameAsNext = true))
        assertEquals(BubbleGroupPosition.MIDDLE, resolveBubbleGroupPosition(sameAsPrevious = true, sameAsNext = true))
        assertEquals(BubbleGroupPosition.LAST, resolveBubbleGroupPosition(sameAsPrevious = true, sameAsNext = false))

        assertTrue(TelegramBubbleShape(isOutgoing = true, position = BubbleGroupPosition.SINGLE).hasTail)
        assertFalse(TelegramBubbleShape(isOutgoing = true, position = BubbleGroupPosition.FIRST).hasTail)
        assertFalse(TelegramBubbleShape(isOutgoing = true, position = BubbleGroupPosition.MIDDLE).hasTail)
        assertTrue(TelegramBubbleShape(isOutgoing = true, position = BubbleGroupPosition.LAST).hasTail)
    }
}
