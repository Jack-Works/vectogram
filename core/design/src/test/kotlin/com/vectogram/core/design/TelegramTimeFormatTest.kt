package com.vectogram.core.design

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class TelegramTimeFormatTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(utc).toInstant().toEpochMilli()

    @Test
    fun formatBubbleTime_formats24HourClock() {
        assertEquals("00:05", formatBubbleTime(epochMillis(2026, 6, 15, 0, 5), zoneId = utc))
        assertEquals("09:30", formatBubbleTime(epochMillis(2026, 6, 15, 9, 30), zoneId = utc))
        assertEquals("23:59", formatBubbleTime(epochMillis(2026, 6, 15, 23, 59), zoneId = utc))
        assertEquals("", formatBubbleTime(0L, zoneId = utc))
    }

    @Test
    fun formatChatListTime_formatsSameDayWeekdaySameYearAndOlderYear() {
        // Reference: Monday, 2026-06-15 18:00 UTC
        val now = epochMillis(2026, 6, 15, 18, 0)

        // Same day -> HH:mm
        val earlierToday = epochMillis(2026, 6, 15, 8, 45)
        assertEquals("08:45", formatChatListTime(earlierToday, nowMillis = now, zoneId = utc, locale = Locale.US))

        // 3 days ago (Friday 2026-06-12) -> short weekday
        val threeDaysAgo = epochMillis(2026, 6, 12, 14, 0)
        assertEquals("Fri", formatChatListTime(threeDaysAgo, nowMillis = now, zoneId = utc, locale = Locale.US))

        // Same year, > 6 days ago (2026-03-08) -> MMM d / M月d日
        val earlierYear = epochMillis(2026, 3, 8, 10, 0)
        assertEquals("Mar 8", formatChatListTime(earlierYear, nowMillis = now, zoneId = utc, locale = Locale.US))
        assertEquals("3月8日", formatChatListTime(earlierYear, nowMillis = now, zoneId = utc, locale = Locale.SIMPLIFIED_CHINESE))

        // Previous year (2025-11-09) -> dd.MM.yy / yyyy/MM/dd
        val lastYear = epochMillis(2025, 11, 9, 12, 0)
        assertEquals("09.11.25", formatChatListTime(lastYear, nowMillis = now, zoneId = utc, locale = Locale.US))
        assertEquals("2025/11/09", formatChatListTime(lastYear, nowMillis = now, zoneId = utc, locale = Locale.SIMPLIFIED_CHINESE))

        assertEquals("", formatChatListTime(-1L, nowMillis = now, zoneId = utc, locale = Locale.US))
    }

    @Test
    fun formatDateSeparator_formatsTodayYesterdaySameYearAndOtherYear() {
        val now = epochMillis(2026, 6, 15, 18, 0)

        // Today
        assertEquals("Today", formatDateSeparator(epochMillis(2026, 6, 15, 9, 0), nowMillis = now, zoneId = utc, locale = Locale.US))
        assertEquals("今天", formatDateSeparator(epochMillis(2026, 6, 15, 9, 0), nowMillis = now, zoneId = utc, locale = Locale.SIMPLIFIED_CHINESE))
        assertEquals(
            "Custom Today",
            formatDateSeparator(
                epochMillis(2026, 6, 15, 9, 0),
                nowMillis = now,
                zoneId = utc,
                locale = Locale.US,
                todayLabel = "Custom Today",
            ),
        )

        // Yesterday
        assertEquals("Yesterday", formatDateSeparator(epochMillis(2026, 6, 14, 22, 0), nowMillis = now, zoneId = utc, locale = Locale.US))
        assertEquals("昨天", formatDateSeparator(epochMillis(2026, 6, 14, 22, 0), nowMillis = now, zoneId = utc, locale = Locale.SIMPLIFIED_CHINESE))

        // Same year
        assertEquals("May 3", formatDateSeparator(epochMillis(2026, 5, 3, 12, 0), nowMillis = now, zoneId = utc, locale = Locale.US))
        assertEquals("5月3日", formatDateSeparator(epochMillis(2026, 5, 3, 12, 0), nowMillis = now, zoneId = utc, locale = Locale.SIMPLIFIED_CHINESE))

        // Different year
        assertEquals("December 25, 2024", formatDateSeparator(epochMillis(2024, 12, 25, 12, 0), nowMillis = now, zoneId = utc, locale = Locale.US))
        assertEquals("2024年12月25日", formatDateSeparator(epochMillis(2024, 12, 25, 12, 0), nowMillis = now, zoneId = utc, locale = Locale.SIMPLIFIED_CHINESE))

        assertEquals("", formatDateSeparator(0L, nowMillis = now, zoneId = utc, locale = Locale.US))
    }

    @Test
    fun formatFileSize_formatsBytesKbMbGb() {
        assertEquals("0 B", formatFileSize(-50L))
        assertEquals("0 B", formatFileSize(0L))
        assertEquals("512 B", formatFileSize(512L))
        assertEquals("1.0 KB", formatFileSize(1024L))
        assertEquals("1.5 KB", formatFileSize(1536L))
        assertEquals("2.5 MB", formatFileSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.25 GB", formatFileSize((1.25 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatDuration_formatsMinutesSecondsAndHours() {
        assertEquals("0:00", formatDuration(-1000L))
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:05", formatDuration(5_000L))
        assertEquals("1:09", formatDuration(69_500L))
        assertEquals("59:59", formatDuration(3_599_000L))
        assertEquals("1:00:00", formatDuration(3_600_000L))
        assertEquals("2:05:09", formatDuration((2 * 3600 + 5 * 60 + 9) * 1000L))
    }
}
