package com.vectogram.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextParserTest {

    @Test
    fun stripMatrixReplyFallback_removesSingleAndMultiLineHeader() {
        val single = "> <@alice:matrix.org> Hello there\n\nActual reply"
        assertEquals("Actual reply", stripMatrixReplyFallback(single))

        val multi = "> <@alice:matrix.org> Line 1\n> Line 2\n\nReply line 1\nReply line 2"
        assertEquals("Reply line 1\nReply line 2", stripMatrixReplyFallback(multi))

        val crlf = "> <@bob:example.com> Hi\r\n\r\nDone"
        assertEquals("Done", stripMatrixReplyFallback(crlf))

        val emote = "> * <@alice:matrix.org> waves\n\nHey!"
        assertEquals("Hey!", stripMatrixReplyFallback(emote))
    }

    @Test
    fun stripMatrixReplyFallback_preservesPlainTextAndNormalQuotes() {
        assertEquals("Hello world", stripMatrixReplyFallback("Hello world"))
        assertEquals("> Just a quote", stripMatrixReplyFallback("> Just a quote"))
        assertEquals(
            "> Markdown quote\n\nFollowing paragraph",
            stripMatrixReplyFallback("> Markdown quote\n\nFollowing paragraph"),
        )
    }

    @Test
    fun parseMatrixRichText_htmlInlineStylesAndNestedFormatting() {
        val html =
            "Hello <strong>bold</strong>, <em>italic</em>, <del>strike</del>, " +
                "<u>underline</u>, <b><i>both</i></b>, and <code>val x = 1</code>!"

        val blocks = parseMatrixRichText(plainBody = "fallback", formattedHtml = html)
        assertEquals(1, blocks.size)
        val spans = (blocks[0] as RichTextBlock.Paragraph).spans

        assertTrue(spans.any { it.text == "bold" && it.isBold && !it.isItalic })
        assertTrue(spans.any { it.text == "italic" && it.isItalic && !it.isBold })
        assertTrue(spans.any { it.text == "strike" && it.isStrikethrough })
        assertTrue(spans.any { it.text == "underline" && it.isUnderline })
        assertTrue(spans.any { it.text == "both" && it.isBold && it.isItalic })
        assertTrue(spans.any { it.text == "val x = 1" && it.isInlineCode })
    }

    @Test
    fun parseMatrixRichText_stripsMxReplyAndParsesQuoteAndCodeBlock() {
        val html = """
            <mx-reply><blockquote><a href="https://matrix.to/#/!room:matrix.org/$1">In reply to</a> <a href="https://matrix.to/#/@alice:matrix.org">@alice:matrix.org</a><br>Old message</blockquote></mx-reply>
            <blockquote>Quoted <b>thought</b></blockquote>
            <pre><code class="language-kotlin">fun main() {
    println(&quot;hi &amp; &lt;ok&gt;&quot;)
}</code></pre>
            <p>After code</p>
        """.trimIndent()

        val blocks = parseMatrixRichText(plainBody = "ignored", formattedHtml = html)
        assertEquals(3, blocks.size)

        val quote = blocks[0] as RichTextBlock.Quote
        assertEquals("Quoted ", quote.spans[0].text)
        assertEquals("thought", quote.spans[1].text)
        assertTrue(quote.spans[1].isBold)

        val code = blocks[1] as RichTextBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertEquals("fun main() {\n    println(\"hi & <ok>\")\n}", code.code)

        val trailing = blocks[2] as RichTextBlock.Paragraph
        assertEquals("After code", trailing.spans.joinToString("") { it.text })
    }

    @Test
    fun parseMatrixRichText_spoilersLinksAndMentionsInHtml() {
        val html =
            """Watch <span data-mx-spoiler="ending">Darth Vader is Luke's father</span> and ||pipe secret|| """ +
                """with <a href="https://matrix.to/#/@alice:matrix.org">Alice</a>, """ +
                """@bob:example.org and <a href="https://vectogram.app">Vectogram</a>."""

        val blocks = parseMatrixRichText(plainBody = "", formattedHtml = html)
        assertEquals(1, blocks.size)
        val spans = (blocks[0] as RichTextBlock.Paragraph).spans

        val htmlSpoiler = spans.firstOrNull { it.text == "Darth Vader is Luke's father" }
        assertNotNull(htmlSpoiler)
        assertTrue(htmlSpoiler!!.isSpoiler)
        assertEquals("ending", htmlSpoiler.spoilerReason)

        val pipeSpoiler = spans.firstOrNull { it.text == "pipe secret" }
        assertNotNull(pipeSpoiler)
        assertTrue(pipeSpoiler!!.isSpoiler)

        val matrixToMention = spans.firstOrNull { it.text == "Alice" }
        assertNotNull(matrixToMention)
        assertEquals("@alice:matrix.org", matrixToMention!!.mentionUserId)
        assertEquals("https://matrix.to/#/@alice:matrix.org", matrixToMention.linkUrl)

        val rawMention = spans.firstOrNull { it.text == "@bob:example.org" }
        assertNotNull(rawMention)
        assertEquals("@bob:example.org", rawMention!!.mentionUserId)

        val link = spans.firstOrNull { it.text == "Vectogram" }
        assertNotNull(link)
        assertEquals("https://vectogram.app", link!!.linkUrl)
    }

    @Test
    fun parseMatrixRichText_plainTextMarkdownFallback() {
        val plain = """
            > <@alice:matrix.org> Original message

            Hello **world**, check `code`, ||hidden||, https://example.org/docs. Ping @carol:matrix.org!

            > A real quote

            ```python
            print("hello")
            ```
        """.trimIndent()

        val blocks = parseMatrixRichText(plainBody = plain, formattedHtml = null)
        assertEquals(3, blocks.size)

        val para = blocks[0] as RichTextBlock.Paragraph
        assertTrue(para.spans.any { it.text == "world" && it.isBold })
        assertTrue(para.spans.any { it.text == "code" && it.isInlineCode })
        assertTrue(para.spans.any { it.text == "hidden" && it.isSpoiler })
        assertTrue(para.spans.any { it.text == "https://example.org/docs" && it.linkUrl == "https://example.org/docs" })
        assertTrue(para.spans.any { it.text == "@carol:matrix.org" && it.mentionUserId == "@carol:matrix.org" })

        val quote = blocks[1] as RichTextBlock.Quote
        assertEquals("A real quote", quote.spans.joinToString("") { it.text })

        val code = blocks[2] as RichTextBlock.CodeBlock
        assertEquals("python", code.language)
        assertEquals("""print("hello")""", code.code)
    }

    @Test
    fun markdownToMatrixHtml_returnsNullWhenUnformatted() {
        assertNull(markdownToMatrixHtml(""))
        assertNull(markdownToMatrixHtml("Just plain text without formatting."))
        assertNull(markdownToMatrixHtml("Math: 2 * 3 = 6 and 4 * 5 = 20"))
        assertNull(markdownToMatrixHtml("identifier_with_multiple_underscores"))
        assertNull(markdownToMatrixHtml("Visit https://matrix.org for info"))
    }

    @Test
    fun markdownToMatrixHtml_convertsAllCommonConstructsAndRoundTrips() {
        val md = """
            **Bold** *italic* _word_ ~~gone~~ ++under++ `inline <tag>` ||secret|| [Matrix](https://matrix.org)
            > Quoted *line*
            ```kt
            val ok = a < b && c > d
            ```
        """.trimIndent()

        val html = markdownToMatrixHtml(md)
        assertNotNull(html)
        assertTrue(html!!.contains("<strong>Bold</strong>"))
        assertTrue(html.contains("<em>italic</em>"))
        assertTrue(html.contains("<em>word</em>"))
        assertTrue(html.contains("<del>gone</del>"))
        assertTrue(html.contains("<u>under</u>"))
        assertTrue(html.contains("<code>inline &lt;tag&gt;</code>"))
        assertTrue(html.contains("<span data-mx-spoiler>secret</span>"))
        assertTrue(html.contains("""<a href="https://matrix.org">Matrix</a>"""))
        assertTrue(html.contains("<blockquote>Quoted <em>line</em></blockquote>"))
        assertTrue(html.contains("""<pre><code class="language-kt">val ok = a &lt; b &amp;&amp; c &gt; d</code></pre>"""))

        // Round-trip verification through parseMatrixRichText
        val blocks = parseMatrixRichText(plainBody = md, formattedHtml = html)
        assertEquals(3, blocks.size)
        val para = blocks[0] as RichTextBlock.Paragraph
        assertTrue(para.spans.any { it.text == "Bold" && it.isBold })
        assertTrue(para.spans.any { it.text == "inline <tag>" && it.isInlineCode })
        assertTrue(para.spans.any { it.text == "secret" && it.isSpoiler })
        assertTrue(para.spans.any { it.text == "Matrix" && it.linkUrl == "https://matrix.org" })

        val quote = blocks[1] as RichTextBlock.Quote
        assertTrue(quote.spans.any { it.text == "line" && it.isItalic })

        val code = blocks[2] as RichTextBlock.CodeBlock
        assertEquals("kt", code.language)
        assertEquals("val ok = a < b && c > d", code.code)
    }

    @Test
    fun markdownToMatrixHtml_rejectsUnsafeLinkScheme() {
        assertNull(markdownToMatrixHtml("[click](javascript:alert(1))"))
        val html = markdownToMatrixHtml("**bold** [click](javascript:alert(1))")
        assertNotNull(html)
        assertFalse(html!!.contains("<a href"))
    }
}
