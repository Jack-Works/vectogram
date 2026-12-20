package com.vectogram.core.design

import java.net.URLDecoder

/**
 * Block-level AST nodes produced by [parseMatrixRichText].
 */
sealed interface RichTextBlock {
    data class Paragraph(val spans: List<RichTextSpan>) : RichTextBlock
    data class Quote(val spans: List<RichTextSpan>) : RichTextBlock
    data class CodeBlock(val code: String, val language: String? = null) : RichTextBlock
}

/**
 * Styled inline text segment inside a [RichTextBlock.Paragraph] or [RichTextBlock.Quote].
 */
data class RichTextSpan(
    val text: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isStrikethrough: Boolean = false,
    val isUnderline: Boolean = false,
    val isInlineCode: Boolean = false,
    val isSpoiler: Boolean = false,
    val spoilerReason: String? = null,
    val linkUrl: String? = null,
    val mentionUserId: String? = null,
)

private data class StyleState(
    val bold: Int = 0,
    val italic: Int = 0,
    val strikethrough: Int = 0,
    val underline: Int = 0,
    val inlineCode: Int = 0,
    val spoilerDepth: Int = 0,
    val spoilerReason: String? = null,
    val linkUrl: String? = null,
    val mentionUserId: String? = null,
) {
    fun toSpan(text: String): RichTextSpan = RichTextSpan(
        text = text,
        isBold = bold > 0,
        isItalic = italic > 0,
        isStrikethrough = strikethrough > 0,
        isUnderline = underline > 0,
        isInlineCode = inlineCode > 0,
        isSpoiler = spoilerDepth > 0,
        spoilerReason = if (spoilerDepth > 0) spoilerReason else null,
        linkUrl = linkUrl,
        mentionUserId = mentionUserId,
    )
}

private val MX_REPLY_REGEX = Regex(
    pattern = "<mx-reply\\b[^>]*>.*?</mx-reply>\\s*",
    options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
)

private val MATRIX_FALLBACK_HEADER_REGEX = Regex("^>\\s*(?:\\*\\s*)?<[^>\\s]+>.*")
private val MATRIX_MENTION_REGEX = Regex("(?<![A-Za-z0-9._%+-])@[A-Za-z0-9._=/-]+:[A-Za-z0-9.-]+(?::\\d+)?")
private val BARE_URL_REGEX = Regex("https?://[^\\s<>\"'\\u0000-\\u001F]+")
private val MATRIX_TO_USER_REGEX = Regex(
    "^https?://matrix\\.to/#/((?:@|%40)[^/?#]+)(?:[/?#].*)?$",
    RegexOption.IGNORE_CASE,
)
private val HTML_TAG_REGEX = Regex("<(/?)([a-zA-Z0-9-]+)([^>]*)>")
private val HTML_ATTR_REGEX = Regex(
    "([a-zA-Z0-9_-]+)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?",
)
private val HTML_ENTITY_REGEX = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);")
private val LANGUAGE_CLASS_REGEX = Regex("(?:^|\\s)language-([A-Za-z0-9_+#.-]+)")
private val FENCE_OPEN_REGEX = Regex("^```([A-Za-z0-9_+#.-]*)\\s*$")
private val FENCE_CLOSE_REGEX = Regex("^```\\s*$")
private val QUOTE_LINE_REGEX = Regex("^>\\s?(.*)$")

/**
 * Strips the standard Matrix plain-text reply fallback header (`> <@user:server> ...`)
 * along with its separating blank line, while leaving normal messages and regular
 * Markdown blockquotes intact.
 */
fun stripMatrixReplyFallback(plainBody: String): String {
    if (plainBody.isEmpty() || !plainBody.startsWith(">")) return plainBody
    val normalized = plainBody.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    if (lines.isEmpty() || !MATRIX_FALLBACK_HEADER_REGEX.matches(lines[0])) {
        return plainBody
    }

    var idx = 0
    while (idx < lines.size && lines[idx].startsWith(">")) {
        idx++
    }
    if (idx < lines.size && lines[idx].isEmpty()) {
        idx++
    }
    if (idx >= lines.size) {
        return plainBody
    }
    return lines.subList(idx, lines.size).joinToString("\n")
}

/**
 * Parses Matrix message content (preferring [formattedHtml] when provided, otherwise parsing
 * [plainBody] with Markdown/plain-text rules) into structured [RichTextBlock]s.
 *
 * Supports bold, italic, strikethrough, underline, inline code, fenced/HTML code blocks
 * (with language tags), blockquotes (automatically stripping `<mx-reply>`), spoilers
 * (`<span data-mx-spoiler>` and `||...||`), links, and `@user:server` mentions.
 */
fun parseMatrixRichText(
    plainBody: String,
    formattedHtml: String? = null,
): List<RichTextBlock> {
    if (!formattedHtml.isNullOrBlank()) {
        val strippedHtml = MX_REPLY_REGEX.replace(formattedHtml, "").trim()
        if (strippedHtml.isNotEmpty()) {
            val htmlBlocks = parseMatrixHtml(strippedHtml)
            if (htmlBlocks.isNotEmpty()) {
                return htmlBlocks
            }
        }
    }

    val cleanedPlain = stripMatrixReplyFallback(plainBody)
    if (cleanedPlain.isEmpty()) return emptyList()
    return parsePlainAndMarkdown(cleanedPlain)
}

/**
 * Converts common Markdown syntax to standard Matrix HTML (`org.matrix.custom.html`).
 * Returns `null` when [markdown] contains no Markdown formatting constructs.
 */
fun markdownToMatrixHtml(markdown: String): String? {
    if (markdown.isEmpty()) return null
    val normalized = markdown.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')

    var hasFormatting = false
    val renderedParts = mutableListOf<RenderedPart>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val fenceMatch = FENCE_OPEN_REGEX.matchEntire(line)
        if (fenceMatch != null) {
            var closeIdx = -1
            for (j in (i + 1) until lines.size) {
                if (FENCE_CLOSE_REGEX.matches(lines[j])) {
                    closeIdx = j
                    break
                }
            }
            if (closeIdx != -1) {
                hasFormatting = true
                val lang = fenceMatch.groupValues[1].trim()
                val codeContent = lines.subList(i + 1, closeIdx).joinToString("\n")
                val escapedCode = escapeHtml(codeContent)
                val html = if (lang.isNotEmpty()) {
                    """<pre><code class="language-${escapeHtmlAttr(lang)}">$escapedCode</code></pre>"""
                } else {
                    "<pre><code>$escapedCode</code></pre>"
                }
                renderedParts += RenderedPart(html = html, isBlock = true)
                i = closeIdx + 1
                continue
            }
        }

        if (QUOTE_LINE_REGEX.matches(line)) {
            hasFormatting = true
            val quoteLines = mutableListOf<String>()
            while (i < lines.size) {
                val qMatch = QUOTE_LINE_REGEX.matchEntire(lines[i]) ?: break
                val inlineResult = convertInlineMarkdownToHtml(qMatch.groupValues[1])
                quoteLines += inlineResult.html
                i++
            }
            renderedParts += RenderedPart(
                html = "<blockquote>${quoteLines.joinToString("<br>")}</blockquote>",
                isBlock = true,
            )
            continue
        }

        val inlineResult = convertInlineMarkdownToHtml(line)
        if (inlineResult.hasFormatting) {
            hasFormatting = true
        }
        renderedParts += RenderedPart(html = inlineResult.html, isBlock = false)
        i++
    }

    if (!hasFormatting) return null

    val sb = StringBuilder()
    for (idx in renderedParts.indices) {
        val part = renderedParts[idx]
        if (idx > 0) {
            val prev = renderedParts[idx - 1]
            if (!prev.isBlock && !part.isBlock) {
                sb.append("<br>")
            }
        }
        sb.append(part.html)
    }
    return sb.toString()
}

private data class RenderedPart(val html: String, val isBlock: Boolean)
private data class InlineConversionResult(val html: String, val hasFormatting: Boolean)

private fun convertInlineMarkdownToHtml(text: String): InlineConversionResult {
    if (text.isEmpty()) return InlineConversionResult("", false)
    val sb = StringBuilder(text.length + 16)
    var hasFormatting = false
    var i = 0
    val len = text.length

    while (i < len) {
        // Inline code: `code`
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                hasFormatting = true
                sb.append("<code>")
                sb.append(escapeHtml(text.substring(i + 1, end)))
                sb.append("</code>")
                i = end + 1
                continue
            }
        }

        // Spoiler: ||secret||
        if (i + 1 < len && text[i] == '|' && text[i + 1] == '|') {
            val end = text.indexOf("||", i + 2)
            if (end > i + 2) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 2, end))
                sb.append("<span data-mx-spoiler>")
                sb.append(inner.html)
                sb.append("</span>")
                i = end + 2
                continue
            }
        }

        // Bold + Italic: ***text***
        if (i + 2 < len && text[i] == '*' && text[i + 1] == '*' && text[i + 2] == '*') {
            val end = text.indexOf("***", i + 3)
            if (end > i + 3) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 3, end))
                sb.append("<strong><em>")
                sb.append(inner.html)
                sb.append("</em></strong>")
                i = end + 3
                continue
            }
        }

        // Bold: **text**
        if (i + 1 < len && text[i] == '*' && text[i + 1] == '*') {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2 && !text.substring(i + 2, end).isBlank()) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 2, end))
                sb.append("<strong>")
                sb.append(inner.html)
                sb.append("</strong>")
                i = end + 2
                continue
            }
        }

        // Strikethrough: ~~text~~
        if (i + 1 < len && text[i] == '~' && text[i + 1] == '~') {
            val end = text.indexOf("~~", i + 2)
            if (end > i + 2 && !text.substring(i + 2, end).isBlank()) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 2, end))
                sb.append("<del>")
                sb.append(inner.html)
                sb.append("</del>")
                i = end + 2
                continue
            }
        }

        // Underline: ++text++
        if (i + 1 < len && text[i] == '+' && text[i + 1] == '+') {
            val end = text.indexOf("++", i + 2)
            if (end > i + 2 && !text.substring(i + 2, end).isBlank()) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 2, end))
                sb.append("<u>")
                sb.append(inner.html)
                sb.append("</u>")
                i = end + 2
                continue
            }
        }

        // Italic: *text* (require non-whitespace adjacent to delimiters so "2 * 3 * 4" stays plain)
        if (text[i] == '*' && i + 1 < len && !text[i + 1].isWhitespace() && text[i + 1] != '*') {
            val end = findSingleDelimiterClose(text, i + 1, '*')
            if (end > i + 1) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 1, end))
                sb.append("<em>")
                sb.append(inner.html)
                sb.append("</em>")
                i = end + 1
                continue
            }
        }

        // Italic: _text_ (word-boundary aware so snake_case_identifier stays plain)
        if (text[i] == '_' &&
            (i == 0 || !text[i - 1].isLetterOrDigit()) &&
            i + 1 < len &&
            !text[i + 1].isWhitespace() &&
            text[i + 1] != '_'
        ) {
            val end = findWordBoundaryUnderscoreClose(text, i + 1)
            if (end > i + 1) {
                hasFormatting = true
                val inner = convertInlineMarkdownToHtml(text.substring(i + 1, end))
                sb.append("<em>")
                sb.append(inner.html)
                sb.append("</em>")
                i = end + 1
                continue
            }
        }

        // Markdown link: [label](url)
        if (text[i] == '[') {
            val closeBracket = text.indexOf(']', i + 1)
            if (closeBracket > i + 1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val label = text.substring(i + 1, closeBracket)
                    val url = text.substring(closeBracket + 2, closeParen).trim()
                    if (isSafeLinkUrl(url)) {
                        hasFormatting = true
                        val inner = convertInlineMarkdownToHtml(label)
                        sb.append("""<a href="${escapeHtmlAttr(url)}">""")
                        sb.append(inner.html)
                        sb.append("</a>")
                        i = closeParen + 1
                        continue
                    }
                }
            }
        }

        appendEscapedHtmlChar(sb, text[i])
        i++
    }

    return InlineConversionResult(sb.toString(), hasFormatting)
}

private fun findSingleDelimiterClose(text: String, start: Int, delimiter: Char): Int {
    var idx = start
    while (idx < text.length) {
        if (text[idx] == delimiter) {
            val prevIsWs = text[idx - 1].isWhitespace()
            val nextIsSame = idx + 1 < text.length && text[idx + 1] == delimiter
            if (!prevIsWs && !nextIsSame) {
                return idx
            }
        }
        idx++
    }
    return -1
}

private fun findWordBoundaryUnderscoreClose(text: String, start: Int): Int {
    var idx = start
    while (idx < text.length) {
        if (text[idx] == '_') {
            val prevIsWs = text[idx - 1].isWhitespace()
            val nextIsAlnum = idx + 1 < text.length && text[idx + 1].isLetterOrDigit()
            val nextIsSame = idx + 1 < text.length && text[idx + 1] == '_'
            if (!prevIsWs && !nextIsAlnum && !nextIsSame) {
                return idx
            }
        }
        idx++
    }
    return -1
}

private fun isSafeLinkUrl(url: String): Boolean {
    val lower = url.lowercase()
    return lower.startsWith("https://") ||
        lower.startsWith("http://") ||
        lower.startsWith("mailto:") ||
        lower.startsWith("matrix:")
}

private fun parseMatrixHtml(html: String): List<RichTextBlock> {
    val blocks = mutableListOf<RichTextBlock>()
    val currentSpans = mutableListOf<RichTextSpan>()
    var inQuote = false
    val quoteSpans = mutableListOf<RichTextSpan>()

    var inPre = false
    var preLanguage: String? = null
    val preBuffer = StringBuilder()

    var style = StyleState()
    val spoilerStack = ArrayDeque<String?>()
    val linkStack = ArrayDeque<Pair<String?, String?>>()

    fun activeSpanList(): MutableList<RichTextSpan> = if (inQuote) quoteSpans else currentSpans

    fun flushParagraph() {
        val merged = mergeSpans(currentSpans).trimEdgeNewlines()
        if (merged.isNotEmpty()) {
            blocks += RichTextBlock.Paragraph(merged)
        }
        currentSpans.clear()
    }

    fun flushQuote() {
        val merged = mergeSpans(quoteSpans).trimEdgeNewlines()
        if (merged.isNotEmpty()) {
            blocks += RichTextBlock.Quote(merged)
        }
        quoteSpans.clear()
    }

    fun appendTextNode(rawText: String) {
        if (rawText.isEmpty()) return
        val decoded = decodeHtmlEntities(rawText)
        if (inPre) {
            preBuffer.append(decoded)
            return
        }
        val normalized = decoded.replace("\r\n", "\n").replace('\r', '\n')
        // Ignore pure inter-block indentation whitespace when buffer is empty.
        if (normalized.isBlank() && activeSpanList().isEmpty()) {
            return
        }
        if (style.inlineCode > 0 || style.linkUrl != null) {
            activeSpanList().add(style.toSpan(normalized))
        } else {
            appendAutoDetectedSpans(normalized, style, activeSpanList())
        }
    }

    var cursor = 0
    for (match in HTML_TAG_REGEX.findAll(html)) {
        if (match.range.first > cursor) {
            appendTextNode(html.substring(cursor, match.range.first))
        }
        cursor = match.range.last + 1

        val isClosing = match.groupValues[1] == "/"
        val tagName = match.groupValues[2].lowercase()
        val rawAttrs = match.groupValues[3]
        val isSelfClosing = rawAttrs.trimEnd().endsWith("/")

        if (inPre) {
            when {
                isClosing && tagName == "pre" -> {
                    val cleanedCode = preBuffer.toString()
                        .replace("\r\n", "\n")
                        .replace('\r', '\n')
                        .removePrefix("\n")
                        .removeSuffix("\n")
                    blocks += RichTextBlock.CodeBlock(
                        code = cleanedCode,
                        language = preLanguage,
                    )
                    preBuffer.clear()
                    preLanguage = null
                    inPre = false
                }
                !isClosing && tagName == "code" -> {
                    val attrs = parseHtmlAttributes(rawAttrs)
                    val classAttr = attrs["class"]
                    if (classAttr != null) {
                        val langMatch = LANGUAGE_CLASS_REGEX.find(classAttr)
                        if (langMatch != null) {
                            preLanguage = langMatch.groupValues[1]
                        }
                    }
                }
                !isClosing && tagName == "br" -> preBuffer.append('\n')
            }
            continue
        }

        when (tagName) {
            "pre" -> {
                if (!isClosing) {
                    if (inQuote) {
                        flushQuote()
                        inQuote = false
                    } else {
                        flushParagraph()
                    }
                    inPre = true
                    preLanguage = null
                    preBuffer.clear()
                }
            }
            "blockquote" -> {
                if (!isClosing) {
                    flushParagraph()
                    inQuote = true
                    quoteSpans.clear()
                } else {
                    flushQuote()
                    inQuote = false
                }
            }
            "p", "div" -> {
                if (inQuote) {
                    if (isClosing && quoteSpans.isNotEmpty()) {
                        quoteSpans += style.toSpan("\n")
                    }
                } else {
                    flushParagraph()
                }
            }
            "h1", "h2", "h3", "h4", "h5", "h6" -> {
                if (!isClosing) {
                    if (!inQuote) flushParagraph()
                    style = style.copy(bold = style.bold + 1)
                } else {
                    style = style.copy(bold = (style.bold - 1).coerceAtLeast(0))
                    if (!inQuote) flushParagraph() else if (quoteSpans.isNotEmpty()) {
                        quoteSpans += style.toSpan("\n")
                    }
                }
            }
            "li" -> {
                if (!isClosing) {
                    if (!inQuote) flushParagraph()
                    else if (quoteSpans.isNotEmpty()) quoteSpans += style.toSpan("\n")
                    activeSpanList() += style.toSpan("• ")
                } else {
                    if (!inQuote) flushParagraph()
                }
            }
            "br" -> {
                if (!isClosing) {
                    activeSpanList() += style.toSpan("\n")
                }
            }
            "b", "strong" -> {
                style = if (!isClosing) {
                    style.copy(bold = style.bold + 1)
                } else {
                    style.copy(bold = (style.bold - 1).coerceAtLeast(0))
                }
            }
            "i", "em" -> {
                style = if (!isClosing) {
                    style.copy(italic = style.italic + 1)
                } else {
                    style.copy(italic = (style.italic - 1).coerceAtLeast(0))
                }
            }
            "s", "del", "strike" -> {
                style = if (!isClosing) {
                    style.copy(strikethrough = style.strikethrough + 1)
                } else {
                    style.copy(strikethrough = (style.strikethrough - 1).coerceAtLeast(0))
                }
            }
            "u", "ins" -> {
                style = if (!isClosing) {
                    style.copy(underline = style.underline + 1)
                } else {
                    style.copy(underline = (style.underline - 1).coerceAtLeast(0))
                }
            }
            "code" -> {
                style = if (!isClosing) {
                    style.copy(inlineCode = style.inlineCode + 1)
                } else {
                    style.copy(inlineCode = (style.inlineCode - 1).coerceAtLeast(0))
                }
            }
            "span" -> {
                if (!isClosing && !isSelfClosing) {
                    val attrs = parseHtmlAttributes(rawAttrs)
                    if (attrs.containsKey("data-mx-spoiler")) {
                        val reason = attrs["data-mx-spoiler"]?.takeIf { it.isNotBlank() }
                        spoilerStack.addLast(reason)
                        style = style.copy(
                            spoilerDepth = style.spoilerDepth + 1,
                            spoilerReason = reason ?: style.spoilerReason,
                        )
                    } else {
                        spoilerStack.addLast(NON_SPOILER_SENTINEL)
                    }
                } else if (isClosing && spoilerStack.isNotEmpty()) {
                    val popped = spoilerStack.removeLast()
                    if (popped != NON_SPOILER_SENTINEL) {
                        val nextDepth = (style.spoilerDepth - 1).coerceAtLeast(0)
                        val activeReason = spoilerStack.lastOrNull { it != NON_SPOILER_SENTINEL }
                        style = style.copy(
                            spoilerDepth = nextDepth,
                            spoilerReason = if (nextDepth > 0) activeReason else null,
                        )
                    }
                }
            }
            "a" -> {
                if (!isClosing && !isSelfClosing) {
                    val attrs = parseHtmlAttributes(rawAttrs)
                    val href = attrs["href"]?.let(::decodeHtmlEntities)?.trim()?.takeIf { it.isNotEmpty() }
                    val mention = href?.let(::extractMatrixToMention)
                    linkStack.addLast(style.linkUrl to style.mentionUserId)
                    style = style.copy(
                        linkUrl = href,
                        mentionUserId = mention ?: style.mentionUserId,
                    )
                } else if (isClosing && linkStack.isNotEmpty()) {
                    val (prevLink, prevMention) = linkStack.removeLast()
                    style = style.copy(
                        linkUrl = prevLink,
                        mentionUserId = prevMention,
                    )
                }
            }
        }
    }

    if (cursor < html.length) {
        appendTextNode(html.substring(cursor))
    }

    if (inPre && preBuffer.isNotEmpty()) {
        blocks += RichTextBlock.CodeBlock(
            code = preBuffer.toString().removePrefix("\n").removeSuffix("\n"),
            language = preLanguage,
        )
    }
    if (inQuote) {
        flushQuote()
    } else {
        flushParagraph()
    }

    return blocks
}

private const val NON_SPOILER_SENTINEL = "\u0000__NOT_A_SPOILER__"

private fun parseHtmlAttributes(rawAttrs: String): Map<String, String> {
    val result = LinkedHashMap<String, String>()
    val cleaned = rawAttrs.trim().removeSuffix("/").trim()
    if (cleaned.isEmpty()) return result
    for (m in HTML_ATTR_REGEX.findAll(cleaned)) {
        val name = m.groupValues[1].lowercase()
        val value = m.groupValues[2].ifEmpty {
            m.groupValues[3].ifEmpty { m.groupValues[4] }
        }
        result[name] = value
    }
    return result
}

private fun extractMatrixToMention(href: String): String? {
    val match = MATRIX_TO_USER_REGEX.matchEntire(href) ?: return null
    val rawUser = match.groupValues[1]
    val decoded = runCatching { URLDecoder.decode(rawUser, "UTF-8") }.getOrDefault(rawUser)
    return if (decoded.startsWith("@") && decoded.contains(':')) decoded else null
}

private fun parsePlainAndMarkdown(text: String): List<RichTextBlock> {
    val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    val blocks = mutableListOf<RichTextBlock>()
    val paragraphLines = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphLines.isEmpty()) return
        val combined = paragraphLines.joinToString("\n")
        paragraphLines.clear()
        val spans = mergeSpans(parseInlineMarkdown(combined, StyleState())).trimEdgeNewlines()
        if (spans.isNotEmpty()) {
            blocks += RichTextBlock.Paragraph(spans)
        }
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]

        // Fenced code block
        val fenceMatch = FENCE_OPEN_REGEX.matchEntire(line)
        if (fenceMatch != null) {
            var closeIdx = -1
            for (j in (i + 1) until lines.size) {
                if (FENCE_CLOSE_REGEX.matches(lines[j])) {
                    closeIdx = j
                    break
                }
            }
            if (closeIdx != -1) {
                flushParagraph()
                val lang = fenceMatch.groupValues[1].trim().ifEmpty { null }
                val code = lines.subList(i + 1, closeIdx).joinToString("\n")
                blocks += RichTextBlock.CodeBlock(code = code, language = lang)
                i = closeIdx + 1
                continue
            }
        }

        // Blockquote lines
        if (QUOTE_LINE_REGEX.matches(line)) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (i < lines.size) {
                val qMatch = QUOTE_LINE_REGEX.matchEntire(lines[i]) ?: break
                quoteLines += qMatch.groupValues[1]
                i++
            }
            val quoteText = quoteLines.joinToString("\n")
            val spans = mergeSpans(parseInlineMarkdown(quoteText, StyleState())).trimEdgeNewlines()
            if (spans.isNotEmpty()) {
                blocks += RichTextBlock.Quote(spans)
            }
            continue
        }

        // Blank line splits paragraphs
        if (line.isBlank()) {
            flushParagraph()
            i++
            continue
        }

        paragraphLines += line
        i++
    }

    flushParagraph()
    return blocks
}

private fun parseInlineMarkdown(
    text: String,
    baseStyle: StyleState,
): List<RichTextSpan> {
    if (text.isEmpty()) return emptyList()
    val spans = mutableListOf<RichTextSpan>()
    val plainBuffer = StringBuilder()

    fun flushPlain() {
        if (plainBuffer.isEmpty()) return
        val chunk = plainBuffer.toString()
        plainBuffer.clear()
        appendAutoDetectedSpans(chunk, baseStyle, spans)
    }

    var i = 0
    val len = text.length
    while (i < len) {
        // Inline code: `code`
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                flushPlain()
                spans += baseStyle.copy(inlineCode = baseStyle.inlineCode + 1)
                    .toSpan(text.substring(i + 1, end))
                i = end + 1
                continue
            }
        }

        // Spoiler: ||secret||
        if (i + 1 < len && text[i] == '|' && text[i + 1] == '|') {
            val end = text.indexOf("||", i + 2)
            if (end > i + 2) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 2, end),
                    baseStyle.copy(spoilerDepth = baseStyle.spoilerDepth + 1),
                )
                i = end + 2
                continue
            }
        }

        // Bold + Italic: ***text***
        if (i + 2 < len && text[i] == '*' && text[i + 1] == '*' && text[i + 2] == '*') {
            val end = text.indexOf("***", i + 3)
            if (end > i + 3) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 3, end),
                    baseStyle.copy(bold = baseStyle.bold + 1, italic = baseStyle.italic + 1),
                )
                i = end + 3
                continue
            }
        }

        // Bold: **text**
        if (i + 1 < len && text[i] == '*' && text[i + 1] == '*') {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2 && !text.substring(i + 2, end).isBlank()) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 2, end),
                    baseStyle.copy(bold = baseStyle.bold + 1),
                )
                i = end + 2
                continue
            }
        }

        // Strikethrough: ~~text~~
        if (i + 1 < len && text[i] == '~' && text[i + 1] == '~') {
            val end = text.indexOf("~~", i + 2)
            if (end > i + 2 && !text.substring(i + 2, end).isBlank()) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 2, end),
                    baseStyle.copy(strikethrough = baseStyle.strikethrough + 1),
                )
                i = end + 2
                continue
            }
        }

        // Underline: ++text++
        if (i + 1 < len && text[i] == '+' && text[i + 1] == '+') {
            val end = text.indexOf("++", i + 2)
            if (end > i + 2 && !text.substring(i + 2, end).isBlank()) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 2, end),
                    baseStyle.copy(underline = baseStyle.underline + 1),
                )
                i = end + 2
                continue
            }
        }

        // Italic: *text*
        if (text[i] == '*' && i + 1 < len && !text[i + 1].isWhitespace() && text[i + 1] != '*') {
            val end = findSingleDelimiterClose(text, i + 1, '*')
            if (end > i + 1) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 1, end),
                    baseStyle.copy(italic = baseStyle.italic + 1),
                )
                i = end + 1
                continue
            }
        }

        // Italic: _text_
        if (text[i] == '_' &&
            (i == 0 || !text[i - 1].isLetterOrDigit()) &&
            i + 1 < len &&
            !text[i + 1].isWhitespace() &&
            text[i + 1] != '_'
        ) {
            val end = findWordBoundaryUnderscoreClose(text, i + 1)
            if (end > i + 1) {
                flushPlain()
                spans += parseInlineMarkdown(
                    text.substring(i + 1, end),
                    baseStyle.copy(italic = baseStyle.italic + 1),
                )
                i = end + 1
                continue
            }
        }

        // Markdown link: [label](url)
        if (text[i] == '[') {
            val closeBracket = text.indexOf(']', i + 1)
            if (closeBracket > i + 1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val label = text.substring(i + 1, closeBracket)
                    val url = text.substring(closeBracket + 2, closeParen).trim()
                    if (isSafeLinkUrl(url)) {
                        flushPlain()
                        val mention = extractMatrixToMention(url)
                        spans += baseStyle.copy(
                            linkUrl = url,
                            mentionUserId = mention ?: baseStyle.mentionUserId,
                        ).toSpan(label)
                        i = closeParen + 1
                        continue
                    }
                }
            }
        }

        plainBuffer.append(text[i])
        i++
    }

    flushPlain()
    return spans
}

/**
 * Splits plain text into spans recognizing inline `||spoiler||`, bare URLs, and `@user:server` mentions.
 */
private fun appendAutoDetectedSpans(
    text: String,
    style: StyleState,
    out: MutableList<RichTextSpan>,
) {
    if (text.isEmpty()) return

    // First split inline `||spoiler||` if not already inside a spoiler
    if (style.spoilerDepth == 0 && text.contains("||")) {
        var idx = 0
        while (idx < text.length) {
            val start = text.indexOf("||", idx)
            if (start == -1) {
                appendLinksAndMentions(text.substring(idx), style, out)
                return
            }
            val end = text.indexOf("||", start + 2)
            if (end == -1 || end == start + 2) {
                appendLinksAndMentions(text.substring(idx), style, out)
                return
            }
            if (start > idx) {
                appendLinksAndMentions(text.substring(idx, start), style, out)
            }
            appendLinksAndMentions(
                text.substring(start + 2, end),
                style.copy(spoilerDepth = style.spoilerDepth + 1),
                out,
            )
            idx = end + 2
        }
        return
    }

    appendLinksAndMentions(text, style, out)
}

private data class DetectedToken(
    val start: Int,
    val endExclusive: Int,
    val url: String? = null,
    val mention: String? = null,
)

private fun appendLinksAndMentions(
    text: String,
    style: StyleState,
    out: MutableList<RichTextSpan>,
) {
    if (text.isEmpty()) return
    val tokens = mutableListOf<DetectedToken>()

    for (m in BARE_URL_REGEX.findAll(text)) {
        val raw = m.value
        val trimmed = trimTrailingUrlPunctuation(raw)
        if (trimmed.isNotEmpty()) {
            tokens += DetectedToken(
                start = m.range.first,
                endExclusive = m.range.first + trimmed.length,
                url = trimmed,
                mention = extractMatrixToMention(trimmed),
            )
        }
    }

    for (m in MATRIX_MENTION_REGEX.findAll(text)) {
        val start = m.range.first
        val end = m.range.last + 1
        // Skip mentions that overlap an already matched URL.
        val overlapsUrl = tokens.any { start < it.endExclusive && end > it.start }
        if (!overlapsUrl) {
            tokens += DetectedToken(
                start = start,
                endExclusive = end,
                mention = m.value,
            )
        }
    }

    if (tokens.isEmpty()) {
        out += style.toSpan(text)
        return
    }

    tokens.sortBy { it.start }
    var cursor = 0
    for (token in tokens) {
        if (token.start < cursor) continue
        if (token.start > cursor) {
            out += style.toSpan(text.substring(cursor, token.start))
        }
        val tokenText = text.substring(token.start, token.endExclusive)
        out += style.copy(
            linkUrl = token.url ?: style.linkUrl,
            mentionUserId = token.mention ?: style.mentionUserId,
        ).toSpan(tokenText)
        cursor = token.endExclusive
    }
    if (cursor < text.length) {
        out += style.toSpan(text.substring(cursor))
    }
}

private fun trimTrailingUrlPunctuation(url: String): String {
    var end = url.length
    while (end > 0) {
        val ch = url[end - 1]
        val shouldTrim = when (ch) {
            '.', ',', ';', ':', '!', '?' -> true
            ')' -> url.substring(0, end).count { it == '(' } < url.substring(0, end).count { it == ')' }
            ']' -> url.substring(0, end).count { it == '[' } < url.substring(0, end).count { it == ']' }
            else -> false
        }
        if (shouldTrim) end-- else break
    }
    return url.substring(0, end)
}

private fun mergeSpans(spans: List<RichTextSpan>): List<RichTextSpan> {
    if (spans.isEmpty()) return emptyList()
    val merged = mutableListOf<RichTextSpan>()
    for (span in spans) {
        if (span.text.isEmpty()) continue
        val prev = merged.lastOrNull()
        if (prev != null && prev.hasSameStyleAs(span)) {
            merged[merged.lastIndex] = prev.copy(text = prev.text + span.text)
        } else {
            merged += span
        }
    }
    return merged
}

private fun RichTextSpan.hasSameStyleAs(other: RichTextSpan): Boolean =
    isBold == other.isBold &&
        isItalic == other.isItalic &&
        isStrikethrough == other.isStrikethrough &&
        isUnderline == other.isUnderline &&
        isInlineCode == other.isInlineCode &&
        isSpoiler == other.isSpoiler &&
        spoilerReason == other.spoilerReason &&
        linkUrl == other.linkUrl &&
        mentionUserId == other.mentionUserId

private fun List<RichTextSpan>.trimEdgeNewlines(): List<RichTextSpan> {
    if (isEmpty()) return emptyList()
    val list = toMutableList()
    while (list.isNotEmpty()) {
        val first = list.first()
        val trimmed = first.text.trimStart('\n')
        if (trimmed.isEmpty()) {
            list.removeAt(0)
        } else {
            list[0] = first.copy(text = trimmed)
            break
        }
    }
    while (list.isNotEmpty()) {
        val last = list.last()
        val trimmed = last.text.trimEnd('\n')
        if (trimmed.isEmpty()) {
            list.removeAt(list.lastIndex)
        } else {
            list[list.lastIndex] = last.copy(text = trimmed)
            break
        }
    }
    return list
}

private fun decodeHtmlEntities(input: String): String {
    if (!input.contains('&')) return input
    return HTML_ENTITY_REGEX.replace(input) { match ->
        val token = match.groupValues[1]
        when {
            token.startsWith("#x", ignoreCase = true) -> {
                val cp = token.substring(2).toIntOrNull(16)
                if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else match.value
            }
            token.startsWith("#") -> {
                val cp = token.substring(1).toIntOrNull(10)
                if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else match.value
            }
            else -> when (token) {
                "lt" -> "<"
                "gt" -> ">"
                "amp" -> "&"
                "quot" -> "\""
                "apos" -> "'"
                "nbsp" -> "\u00A0"
                else -> match.value
            }
        }
    }
}

private fun escapeHtml(text: String): String {
    val sb = StringBuilder(text.length + 8)
    for (ch in text) {
        appendEscapedHtmlChar(sb, ch)
    }
    return sb.toString()
}

private fun escapeHtmlAttr(text: String): String =
    escapeHtml(text).replace("'", "&#39;")

private fun appendEscapedHtmlChar(sb: StringBuilder, ch: Char) {
    when (ch) {
        '&' -> sb.append("&amp;")
        '<' -> sb.append("&lt;")
        '>' -> sb.append("&gt;")
        '"' -> sb.append("&quot;")
        else -> sb.append(ch)
    }
}
