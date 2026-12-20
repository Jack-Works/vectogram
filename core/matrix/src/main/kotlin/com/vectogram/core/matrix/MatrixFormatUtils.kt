package com.vectogram.core.matrix

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class ParsedMxcUri(
    val serverName: String,
    val mediaId: String,
)

object MatrixFormatUtils {

    private val FENCED_CODE_REGEX = Regex("```([a-zA-Z0-9_+-]*)\\r?\\n([\\s\\S]*?)```")
    private val INLINE_CODE_REGEX = Regex("`([^`\\r\\n]+)`")
    private val LINK_REGEX = Regex("\\[([^\\]]+)]\\((https?://[^)\\s]+)\\)")
    private val BOLD_DOUBLE_ASTERISK_REGEX = Regex("\\*\\*(.+?)\\*\\*")
    private val BOLD_DOUBLE_UNDERSCORE_REGEX = Regex("__(.+?)__")
    private val STRIKE_REGEX = Regex("~~(.+?)~~")
    private val ITALIC_ASTERISK_REGEX = Regex("(?<!\\*)\\*([^*\\r\\n]+)\\*(?!\\*)")
    private val ITALIC_UNDERSCORE_REGEX = Regex("(?<![\\w_])_([^_\\r\\n]+)_(?![\\w_])")

    fun parseMxcUri(mxcUrl: String?): ParsedMxcUri? {
        if (mxcUrl.isNullOrBlank()) return null
        val trimmed = mxcUrl.trim()
        if (!trimmed.startsWith("mxc://", ignoreCase = true)) return null
        val remainder = trimmed.substring(6)
        val slashIndex = remainder.indexOf('/')
        if (slashIndex <= 0 || slashIndex >= remainder.lastIndex) return null
        val serverName = remainder.substring(0, slashIndex).trim()
        val mediaId = remainder.substring(slashIndex + 1).trim()
        if (serverName.isEmpty() || mediaId.isEmpty()) return null
        return ParsedMxcUri(serverName = serverName, mediaId = mediaId)
    }

    fun resolveMxcUrl(
        homeserverUrl: String?,
        mxcUrl: String?,
        width: Int? = null,
        height: Int? = null,
        useAuthenticatedEndpoint: Boolean = true,
    ): String? {
        if (mxcUrl.isNullOrBlank()) return null
        val trimmed = mxcUrl.trim()
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        val parsed = parseMxcUri(trimmed) ?: return null
        val base = normalizeHomeserverBaseUrl(homeserverUrl) ?: return null
        val encodedServer = encodePathSegment(parsed.serverName)
        val encodedMediaId = encodePathSegment(parsed.mediaId)
        val prefix = if (useAuthenticatedEndpoint) {
            "/_matrix/client/v1/media"
        } else {
            "/_matrix/media/v3"
        }
        return if (width != null && height != null && width > 0 && height > 0) {
            "$base$prefix/thumbnail/$encodedServer/$encodedMediaId?width=$width&height=$height&method=scale"
        } else {
            "$base$prefix/download/$encodedServer/$encodedMediaId"
        }
    }

    fun normalizeHomeserverBaseUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
        return withScheme.trimEnd('/')
    }

    fun hasMarkdownFormatting(text: String): Boolean {
        if (text.isBlank()) return false
        if (FENCED_CODE_REGEX.containsMatchIn(text)) return true
        if (INLINE_CODE_REGEX.containsMatchIn(text)) return true
        if (LINK_REGEX.containsMatchIn(text)) return true
        if (BOLD_DOUBLE_ASTERISK_REGEX.containsMatchIn(text)) return true
        if (BOLD_DOUBLE_UNDERSCORE_REGEX.containsMatchIn(text)) return true
        if (STRIKE_REGEX.containsMatchIn(text)) return true
        if (ITALIC_ASTERISK_REGEX.containsMatchIn(text)) return true
        if (ITALIC_UNDERSCORE_REGEX.containsMatchIn(text)) return true
        if (text.lines().any { it.trimStart().startsWith("> ") }) return true
        return false
    }

    /**
     * Converts Markdown to Matrix-compatible HTML, or returns null when no Markdown syntax is present.
     */
    fun markdownToMatrixHtmlIfFormatted(markdown: String): String? {
        if (!hasMarkdownFormatting(markdown)) return null
        return markdownToMatrixHtml(markdown)
    }

    /**
     * Converts Markdown text into safe Matrix HTML (`org.matrix.custom.html`).
     */
    fun markdownToMatrixHtml(markdown: String): String {
        val placeholders = mutableListOf<String>()
        fun stash(html: String): String {
            val token = "\u0000ARKTOKEN${placeholders.size}\u0000"
            placeholders.add(html)
            return token
        }

        // 1. Extract fenced code blocks first so their contents are never formatted.
        var working = FENCED_CODE_REGEX.replace(markdown) { match ->
            val lang = escapeHtml(match.groupValues[1].trim())
            val code = escapeHtml(match.groupValues[2].trimEnd('\n', '\r'))
            val html = if (lang.isNotEmpty()) {
                "<pre><code class=\"language-$lang\">$code</code></pre>"
            } else {
                "<pre><code>$code</code></pre>"
            }
            stash(html)
        }

        // 2. Extract inline code spans.
        working = INLINE_CODE_REGEX.replace(working) { match ->
            val code = escapeHtml(match.groupValues[1])
            stash("<code>$code</code>")
        }

        // 3. Extract Markdown links before escaping HTML so URLs stay intact.
        working = LINK_REGEX.replace(working) { match ->
            val label = escapeHtml(match.groupValues[1])
            val url = escapeHtmlAttribute(match.groupValues[2])
            stash("<a href=\"$url\">$label</a>")
        }

        // 4. Process line-by-line for blockquotes & HTML-escape regular text.
        val lines = working.replace("\r\n", "\n").split('\n')
        val outLines = mutableListOf<String>()
        val quoteBuffer = mutableListOf<String>()

        fun flushQuotes() {
            if (quoteBuffer.isNotEmpty()) {
                val joined = quoteBuffer.joinToString("<br/>") { formatInlineMarkdown(escapeHtml(it)) }
                outLines.add("<blockquote>$joined</blockquote>")
                quoteBuffer.clear()
            }
        }

        for (line in lines) {
            val trimmedStart = line.trimStart()
            if (trimmedStart.startsWith("> ")) {
                quoteBuffer.add(trimmedStart.removePrefix("> "))
            } else if (trimmedStart == ">") {
                quoteBuffer.add("")
            } else {
                flushQuotes()
                outLines.add(formatInlineMarkdown(escapeHtml(line)))
            }
        }
        flushQuotes()

        // Join lines with <br/> except immediately around block elements.
        val sb = StringBuilder()
        for (i in outLines.indices) {
            val current = outLines[i]
            if (i > 0) {
                val prev = outLines[i - 1]
                val prevIsBlock = prev.endsWith("</blockquote>") || isBlockPlaceholder(prev, placeholders)
                val currIsBlock = current.startsWith("<blockquote>") || isBlockPlaceholder(current, placeholders)
                if (!prevIsBlock && !currIsBlock) {
                    sb.append("<br/>")
                }
            }
            sb.append(current)
        }

        var result = sb.toString()
        placeholders.forEachIndexed { index, html ->
            result = result.replace("\u0000ARKTOKEN$index\u0000", html)
        }
        return result
    }

    private fun isBlockPlaceholder(line: String, placeholders: List<String>): Boolean {
        val trimmed = line.trim()
        if (!trimmed.startsWith("\u0000ARKTOKEN") || !trimmed.endsWith("\u0000")) return false
        val idx = trimmed.removePrefix("\u0000ARKTOKEN").removeSuffix("\u0000").toIntOrNull() ?: return false
        val html = placeholders.getOrNull(idx) ?: return false
        return html.startsWith("<pre>")
    }

    private fun formatInlineMarkdown(escapedText: String): String {
        var text = escapedText
        text = BOLD_DOUBLE_ASTERISK_REGEX.replace(text) { "<strong>${it.groupValues[1]}</strong>" }
        text = BOLD_DOUBLE_UNDERSCORE_REGEX.replace(text) { "<strong>${it.groupValues[1]}</strong>" }
        text = STRIKE_REGEX.replace(text) { "<del>${it.groupValues[1]}</del>" }
        text = ITALIC_ASTERISK_REGEX.replace(text) { "<em>${it.groupValues[1]}</em>" }
        text = ITALIC_UNDERSCORE_REGEX.replace(text) { "<em>${it.groupValues[1]}</em>" }
        return text
    }

    private fun escapeHtml(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    else -> append(ch)
                }
            }
        }
    }

    private fun escapeHtmlAttribute(input: String): String {
        return escapeHtml(input).replace("'", "&#39;")
    }

    private fun encodePathSegment(segment: String): String {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("%3A", ":")
    }
}

class HomeserverDiscovery(
    private val okHttpClient: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    /**
     * Resolves a Matrix homeserver base URL from user input (domain, URL, or `@user:server`),
     * querying `<base>/.well-known/matrix/client` per Matrix Client-Server spec.
     */
    suspend fun discover(input: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val candidateBase = parseCandidateBaseUrl(input)
                ?: throw IllegalArgumentException("Invalid homeserver address")

            val wellKnownUrl = "$candidateBase/.well-known/matrix/client"
            val request = Request.Builder()
                .url(wellKnownUrl)
                .header("Accept", "application/json")
                .get()
                .build()

            val discovered = runCatching {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@use null
                    val root = json.parseToJsonElement(body).jsonObject
                    val hsObj = root["m.homeserver"]?.jsonObject ?: return@use null
                    val baseUrl = hsObj["base_url"]?.jsonPrimitive?.content ?: return@use null
                    MatrixFormatUtils.normalizeHomeserverBaseUrl(baseUrl)
                }
            }.getOrNull()

            discovered ?: candidateBase
        }
    }

    companion object {
        fun parseCandidateBaseUrl(rawInput: String): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return null

            // Handle full Matrix user ID like @alice:matrix.org
            val serverPart = if (trimmed.startsWith("@") && trimmed.contains(':')) {
                trimmed.substringAfter(':')
            } else {
                trimmed
            }.trim()

            if (serverPart.isEmpty()) return null

            val normalized = MatrixFormatUtils.normalizeHomeserverBaseUrl(serverPart) ?: return null
            // Strip any accidental /.well-known/matrix/client suffix if user pasted it directly
            return normalized
                .removeSuffix("/.well-known/matrix/client")
                .trimEnd('/')
        }
    }
}
