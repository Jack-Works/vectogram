package com.vectogram.feature.chat

import com.vectogram.core.model.MessageKind
import com.vectogram.core.model.TimelineMessage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

const val BUBBLE_GROUP_WINDOW_MS = 3 * 60 * 1000L

enum class BubbleGroupPosition {
    SINGLE,
    FIRST,
    MIDDLE,
    LAST,
}

sealed interface ChatListItem {
    val stableKey: String

    data class MessageItem(
        val message: TimelineMessage,
        val groupPosition: BubbleGroupPosition,
        val showSenderHeader: Boolean,
        val showAvatar: Boolean,
        val hasTail: Boolean,
    ) : ChatListItem {
        override val stableKey: String = "msg_${message.eventId}"
    }

    data class DateHeader(
        val dayKey: String,
        val timestamp: Long,
    ) : ChatListItem {
        override val stableKey: String = "date_$dayKey"
    }
}

/**
 * Builds chat list items ordered newest-first for [androidx.compose.foundation.lazy.LazyColumn]
 * with `reverseLayout = true`.
 *
 * Consecutive messages from the same sender within [BUBBLE_GROUP_WINDOW_MS] (3 minutes)
 * on the same calendar day are grouped together following Telegram Android 12.1.1 bubble rules.
 */
fun buildChatListItems(
    messages: List<TimelineMessage>,
    isDirectChat: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<ChatListItem> {
    if (messages.isEmpty()) return emptyList()

    val chronological = messages.sortedWith(
        compareBy<TimelineMessage> { it.timestamp }.thenBy { it.eventId },
    )
    val dayKeys = chronological.map { dayKeyForTimestamp(it.timestamp, zoneId) }

    val chronologicalItems = ArrayList<ChatListItem>(chronological.size + 8)
    for (index in chronological.indices) {
        val current = chronological[index]
        val currentDay = dayKeys[index]
        if (index == 0 || dayKeys[index - 1] != currentDay) {
            chronologicalItems += ChatListItem.DateHeader(
                dayKey = currentDay,
                timestamp = current.timestamp,
            )
        }

        val prev = chronological.getOrNull(index - 1)
        val next = chronological.getOrNull(index + 1)
        val groupedWithPrev = prev != null &&
            dayKeys[index - 1] == currentDay &&
            canGroupMessages(prev, current)
        val groupedWithNext = next != null &&
            dayKeys[index + 1] == currentDay &&
            canGroupMessages(current, next)

        val position = when {
            groupedWithPrev && groupedWithNext -> BubbleGroupPosition.MIDDLE
            groupedWithPrev -> BubbleGroupPosition.LAST
            groupedWithNext -> BubbleGroupPosition.FIRST
            else -> BubbleGroupPosition.SINGLE
        }

        val isBubble = current.kind.isStandardBubble()
        val isFirstInVisualGroup = position == BubbleGroupPosition.SINGLE || position == BubbleGroupPosition.FIRST
        val isLastInVisualGroup = position == BubbleGroupPosition.SINGLE || position == BubbleGroupPosition.LAST

        chronologicalItems += ChatListItem.MessageItem(
            message = current,
            groupPosition = position,
            showSenderHeader = !isDirectChat && !current.isMine && isBubble && isFirstInVisualGroup,
            showAvatar = !isDirectChat && !current.isMine && current.kind !is MessageKind.Notice && isLastInVisualGroup,
            hasTail = isBubble && isLastInVisualGroup,
        )
    }

    return chronologicalItems.asReversed()
}

private fun canGroupMessages(earlier: TimelineMessage, later: TimelineMessage): Boolean {
    if (!earlier.kind.isStandardBubble() || !later.kind.isStandardBubble()) return false
    if (earlier.senderId != later.senderId) return false
    if (earlier.isMine != later.isMine) return false
    val delta = abs(later.timestamp - earlier.timestamp)
    return delta <= BUBBLE_GROUP_WINDOW_MS
}

internal fun MessageKind.isStandardBubble(): Boolean = when (this) {
    is MessageKind.Notice,
    is MessageKind.Sticker,
    -> false
    else -> true
}

fun dayKeyForTimestamp(
    timestampMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val date = Instant.ofEpochMilli(timestampMs).atZone(zoneId).toLocalDate()
    return date.toString()
}

fun resolveDateLabel(
    timestampMs: Long,
    todayLabel: String,
    yesterdayLabel: String,
    zoneId: ZoneId = ZoneId.systemDefault(),
    nowDate: LocalDate = LocalDate.now(zoneId),
    locale: Locale = Locale.getDefault(),
): String {
    val date = Instant.ofEpochMilli(timestampMs).atZone(zoneId).toLocalDate()
    return when (date) {
        nowDate -> todayLabel
        nowDate.minusDays(1) -> yesterdayLabel
        else -> {
            val pattern = if (date.year == nowDate.year) "MMM d" else "MMM d, yyyy"
            date.format(DateTimeFormatter.ofPattern(pattern, locale))
        }
    }
}

fun formatMessageTime(
    timestampMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val time = Instant.ofEpochMilli(timestampMs).atZone(zoneId).toLocalTime()
    return String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
}

fun formatDuration(durationMs: Long?): String {
    if (durationMs == null || durationMs <= 0L) return "0:00"
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0L) return ""
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / kb)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / mb)
        else -> String.format(Locale.US, "%.2f GB", bytes / gb)
    }
}

private val MX_REPLY_REGEX = Regex(
    pattern = "<mx-reply>.*?</mx-reply>",
    options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
)

/**
 * Strips Matrix `<mx-reply>...</mx-reply>` fallback header from formatted HTML.
 */
fun stripMxReplyFallback(formattedHtml: String?): String? {
    if (formattedHtml.isNullOrBlank()) return formattedHtml
    val stripped = MX_REPLY_REGEX.replace(formattedHtml, "").trimStart('\n', '\r', ' ')
    return stripped
}

/**
 * Strips legacy Matrix plain-text reply fallback lines (`> ...`) when structured `replyTo` is present.
 */
fun stripPlainReplyFallback(body: String, hasReplyHeader: Boolean): String {
    if (!hasReplyHeader || !body.startsWith("> ")) return body
    val lines = body.lines()
    var idx = 0
    while (idx < lines.size && lines[idx].startsWith(">")) {
        idx++
    }
    if (idx < lines.size && lines[idx].isBlank()) {
        idx++
    }
    return if (idx in 1 until lines.size) {
        lines.subList(idx, lines.size).joinToString("\n")
    } else {
        body
    }
}

private val FENCED_CODE_BLOCK_REGEX = Regex(
    pattern = "```([a-zA-Z0-9_+-]*)\\r?\\n([\\s\\S]*?)```",
)

/**
 * Converts common Markdown (bold, italic, strikethrough, inline code, fenced code blocks,
 * blockquotes, and `||spoiler||`) into standard Matrix HTML (`org.matrix.custom.html`).
 *
 * Returns `null` when no Markdown formatting syntax is detected so plain text messages
 * do not emit redundant HTML.
 */
fun markdownToMatrixHtml(plainText: String): String? {
    if (plainText.isBlank()) return null

    var hasFormatting = false
    val output = StringBuilder()
    var cursor = 0

    for (match in FENCED_CODE_BLOCK_REGEX.findAll(plainText)) {
        val before = plainText.substring(cursor, match.range.first)
        if (before.isNotEmpty()) {
            val (converted, formatted) = convertBlockSegment(before)
            if (formatted) hasFormatting = true
            output.append(converted)
        }
        hasFormatting = true
        val lang = match.groupValues[1].trim()
        val codeContent = escapeHtml(match.groupValues[2].trimEnd('\n', '\r'))
        if (lang.isNotEmpty()) {
            output.append("<pre><code class=\"language-${escapeHtml(lang)}\">$codeContent</code></pre>")
        } else {
            output.append("<pre><code>$codeContent</code></pre>")
        }
        cursor = match.range.last + 1
    }

    if (cursor < plainText.length) {
        val tail = plainText.substring(cursor)
        val (converted, formatted) = convertBlockSegment(tail)
        if (formatted) hasFormatting = true
        output.append(converted)
    }

    return if (hasFormatting) output.toString() else null
}

private fun convertBlockSegment(segment: String): Pair<String, Boolean> {
    val lines = segment.split("\n")
    val out = StringBuilder()
    val quoteBuffer = mutableListOf<String>()
    var hasFormatting = false

    fun flushQuote() {
        if (quoteBuffer.isEmpty()) return
        hasFormatting = true
        val inner = quoteBuffer.joinToString("<br>") { line ->
            val (converted, _) = convertInlineMarkdown(line)
            converted
        }
        out.append("<blockquote>$inner</blockquote>")
        quoteBuffer.clear()
    }

    lines.forEachIndexed { idx, rawLine ->
        val line = rawLine.removeSuffix("\r")
        if (line.startsWith("> ")) {
            quoteBuffer += line.removePrefix("> ")
        } else if (line == ">") {
            quoteBuffer += ""
        } else {
            flushQuote()
            val (converted, formatted) = convertInlineMarkdown(line)
            if (formatted) hasFormatting = true
            out.append(converted)
            if (idx < lines.lastIndex) {
                val nextLine = lines[idx + 1].removeSuffix("\r")
                if (!nextLine.startsWith("> ") && nextLine != ">") {
                    out.append("<br>")
                }
            }
        }
    }
    flushQuote()
    return out.toString() to hasFormatting
}

private val INLINE_CODE_REGEX = Regex("`([^`\\n]+)`")
private val SPOILER_REGEX = Regex("\\|\\|(.+?)\\|\\|")
private val BOLD_ASTERISK_REGEX = Regex("\\*\\*(.+?)\\*\\*")
private val BOLD_UNDERSCORE_REGEX = Regex("__(.+?)__")
private val STRIKETHROUGH_REGEX = Regex("~~(.+?)~~")
private val ITALIC_ASTERISK_REGEX = Regex("(?<!\\*)\\*(?!\\*)([^*\\n]+?)(?<!\\*)\\*(?!\\*)")
private val ITALIC_UNDERSCORE_REGEX = Regex("(?<![\\w])_([^_\\n]+?)_(?![\\w])")

private fun convertInlineMarkdown(line: String): Pair<String, Boolean> {
    if (line.isEmpty()) return "" to false

    // Protect inline code spans from further formatting.
    val codePlaceholders = mutableListOf<String>()
    var hasFormatting = false
    val withPlaceholders = INLINE_CODE_REGEX.replace(line) { match ->
        hasFormatting = true
        val token = "\u0000CODE${codePlaceholders.size}\u0000"
        codePlaceholders += "<code>${escapeHtml(match.groupValues[1])}</code>"
        token
    }

    var escaped = escapeHtml(withPlaceholders)

    fun applyRule(regex: Regex, transform: (MatchResult) -> String) {
        escaped = regex.replace(escaped) { m ->
            hasFormatting = true
            transform(m)
        }
    }

    applyRule(SPOILER_REGEX) { "<span data-mx-spoiler>${it.groupValues[1]}</span>" }
    applyRule(BOLD_ASTERISK_REGEX) { "<strong>${it.groupValues[1]}</strong>" }
    applyRule(BOLD_UNDERSCORE_REGEX) { "<strong>${it.groupValues[1]}</strong>" }
    applyRule(STRIKETHROUGH_REGEX) { "<del>${it.groupValues[1]}</del>" }
    applyRule(ITALIC_ASTERISK_REGEX) { "<em>${it.groupValues[1]}</em>" }
    applyRule(ITALIC_UNDERSCORE_REGEX) { "<em>${it.groupValues[1]}</em>" }

    var restored = escaped
    codePlaceholders.forEachIndexed { index, html ->
        restored = restored.replace("\u0000CODE$index\u0000", html)
    }

    return restored to hasFormatting
}

internal fun escapeHtml(text: String): String = buildString(text.length) {
    for (ch in text) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(ch)
        }
    }
}

internal fun unescapeHtmlEntities(text: String): String = text
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&apos;", "'")
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
