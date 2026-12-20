package com.vectogram.core.matrix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatrixFormatUtilsTest {

    @Test
    fun parseMxcUri_extractsServerAndMediaId() {
        val parsed = MatrixFormatUtils.parseMxcUri("mxc://matrix.org/AbCdEf12345")
        assertEquals(ParsedMxcUri("matrix.org", "AbCdEf12345"), parsed)

        val withPort = MatrixFormatUtils.parseMxcUri("mxc://chat.local:8448/media_99")
        assertEquals(ParsedMxcUri("chat.local:8448", "media_99"), withPort)

        assertNull(MatrixFormatUtils.parseMxcUri("mxc://matrix.org/"))
        assertNull(MatrixFormatUtils.parseMxcUri("mxc:///media"))
        assertNull(MatrixFormatUtils.parseMxcUri("https://example.com/a.png"))
        assertNull(MatrixFormatUtils.parseMxcUri(null))
    }

    @Test
    fun resolveMxcUrl_generatesAuthenticatedDownloadAndThumbnailUrls() {
        val download = MatrixFormatUtils.resolveMxcUrl(
            homeserverUrl = "https://matrix.org/",
            mxcUrl = "mxc://example.org/img001",
            useAuthenticatedEndpoint = true,
        )
        assertEquals(
            "https://matrix.org/_matrix/client/v1/media/download/example.org/img001",
            download,
        )

        val thumb = MatrixFormatUtils.resolveMxcUrl(
            homeserverUrl = "https://matrix.org",
            mxcUrl = "mxc://example.org/img001",
            width = 256,
            height = 256,
            useAuthenticatedEndpoint = true,
        )
        assertEquals(
            "https://matrix.org/_matrix/client/v1/media/thumbnail/example.org/img001?width=256&height=256&method=scale",
            thumb,
        )

        val legacy = MatrixFormatUtils.resolveMxcUrl(
            homeserverUrl = "https://matrix.org",
            mxcUrl = "mxc://example.org/img001",
            useAuthenticatedEndpoint = false,
        )
        assertEquals(
            "https://matrix.org/_matrix/media/v3/download/example.org/img001",
            legacy,
        )

        // Direct HTTP(S) URLs pass through unchanged
        assertEquals(
            "https://cdn.example.com/pic.webp",
            MatrixFormatUtils.resolveMxcUrl("https://matrix.org", "https://cdn.example.com/pic.webp"),
        )
    }

    @Test
    fun markdownToMatrixHtml_convertsInlineAndBlockSyntaxSafely() {
        assertNull(MatrixFormatUtils.markdownToMatrixHtmlIfFormatted("Hello plain world"))

        val inline = MatrixFormatUtils.markdownToMatrixHtml(
            "Hello **bold**, *italic*, ~~gone~~, `x < y` and [Ark](https://vectogram.chat)",
        )
        assertEquals(
            "Hello <strong>bold</strong>, <em>italic</em>, <del>gone</del>, <code>x &lt; y</code> and <a href=\"https://vectogram.chat\">Ark</a>",
            inline,
        )

        val escaped = MatrixFormatUtils.markdownToMatrixHtml("<script>alert(1)</script> & **ok**")
        assertEquals("&lt;script&gt;alert(1)&lt;/script&gt; &amp; <strong>ok</strong>", escaped)

        val fenced = MatrixFormatUtils.markdownToMatrixHtml("```kotlin\nval a = 1 < 2\n```")
        assertEquals("<pre><code class=\"language-kotlin\">val a = 1 &lt; 2</code></pre>", fenced)

        val quote = MatrixFormatUtils.markdownToMatrixHtml("> quoted **line**\nnormal line")
        assertEquals("<blockquote>quoted <strong>line</strong></blockquote>normal line", quote)
    }
}
