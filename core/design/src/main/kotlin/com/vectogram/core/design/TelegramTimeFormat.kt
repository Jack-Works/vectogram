package com.vectogram.core.design

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val BUBBLE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

/**
 * Formats a message bubble timestamp in Telegram's classic 24-hour `HH:mm` format (API 24+ via desugaring).
 */
fun formatBubbleTime(
    timestampMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    if (timestampMillis <= 0L) return ""
    val zoned = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
    return BUBBLE_TIME_FORMATTER.format(zoned)
}

/**
 * Formats a chat list row timestamp following Telegram Android 12.1.1 rules:
 * - Same day: `HH:mm`
 * - Past 1..6 days: short weekday (`Mon` / `周一`)
 * - Same calendar year: `MMM d` (or `M月d日` for CJK locales)
 * - Older / other year: `dd.MM.yy` (or `yyyy/MM/dd` for CJK locales)
 */
fun formatChatListTime(
    timestampMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    if (timestampMillis <= 0L) return ""
    val messageZoned = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
    val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)

    val messageDate = messageZoned.toLocalDate()
    val nowDate = nowZoned.toLocalDate()
    val daysAgo = ChronoUnit.DAYS.between(messageDate, nowDate)

    return when {
        daysAgo == 0L -> BUBBLE_TIME_FORMATTER.format(messageZoned)
        daysAgo in 1L..6L -> DateTimeFormatter.ofPattern("EEE", locale).format(messageZoned)
        messageDate.year == nowDate.year -> {
            val pattern = if (isCjkLocale(locale)) "M月d日" else "MMM d"
            DateTimeFormatter.ofPattern(pattern, locale).format(messageZoned)
        }
        else -> {
            val pattern = if (isCjkLocale(locale)) "yyyy/MM/dd" else "dd.MM.yy"
            DateTimeFormatter.ofPattern(pattern, locale).format(messageZoned)
        }
    }
}

/**
 * Formats a floating chat timeline date separator pill:
 * - Today / Yesterday (using optional localized labels or locale defaults)
 * - Same calendar year: `MMMM d` (or `M月d日` for Chinese locales)
 * - Different calendar year: `MMMM d, yyyy` (or `yyyy年M月d日` for Chinese locales)
 */
fun formatDateSeparator(
    timestampMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
    todayLabel: String? = null,
    yesterdayLabel: String? = null,
): String {
    if (timestampMillis <= 0L) return ""
    val messageDate = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
    val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val isChinese = locale.language.equals("zh", ignoreCase = true)

    return when (messageDate) {
        nowDate -> todayLabel ?: if (isChinese) "今天" else "Today"
        nowDate.minusDays(1) -> yesterdayLabel ?: if (isChinese) "昨天" else "Yesterday"
        else -> {
            val pattern = if (messageDate.year == nowDate.year) {
                if (isChinese) "M月d日" else "MMMM d"
            } else {
                if (isChinese) "yyyy年M月d日" else "MMMM d, yyyy"
            }
            DateTimeFormatter.ofPattern(pattern, locale).format(messageDate)
        }
    }
}

/**
 * Formats byte counts into human-readable file sizes (`B`, `KB`, `MB`, `GB`).
 */
fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024L
    val mb = kb * 1024L
    val gb = mb * 1024L
    return when {
        bytes < kb -> "$bytes B"
        bytes < mb -> String.format(Locale.US, "%.1f KB", bytes.toDouble() / kb)
        bytes < gb -> String.format(Locale.US, "%.1f MB", bytes.toDouble() / mb)
        else -> String.format(Locale.US, "%.2f GB", bytes.toDouble() / gb)
    }
}

/**
 * Formats a duration in milliseconds into Telegram's media duration display (`m:ss` or `h:mm:ss`).
 */
fun formatDuration(durationMillis: Long): String {
    val totalSeconds = (durationMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

private fun isCjkLocale(locale: Locale): Boolean {
    val lang = locale.language.lowercase(Locale.US)
    return lang == "zh" || lang == "ja" || lang == "ko"
}
