package com.vectogram.feature.chat

import com.vectogram.core.model.MessageKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlaybackTest {

    @Test
    fun `computeStickerFixedMaxSideSize fixes width for landscape videos`() {
        val (w, h) = computeStickerFixedMaxSideSize(width = 1920, height = 1080, fixedMaxSideDp = 176f)
        assertEquals(176f, w, 0.01f)
        assertEquals(99f, h, 0.5f)
    }

    @Test
    fun `computeStickerFixedMaxSideSize fixes height for portrait videos`() {
        val (w, h) = computeStickerFixedMaxSideSize(width = 720, height = 1280, fixedMaxSideDp = 176f)
        assertEquals(99f, w, 0.5f)
        assertEquals(176f, h, 0.01f)
    }

    @Test
    fun `computeStickerFixedMaxSideSize fixes both sides for square or unknown dimensions`() {
        val (sqW, sqH) = computeStickerFixedMaxSideSize(width = 512, height = 512, fixedMaxSideDp = 176f)
        assertEquals(176f, sqW, 0.01f)
        assertEquals(176f, sqH, 0.01f)

        val (defW, defH) = computeStickerFixedMaxSideSize(width = null, height = null, fixedMaxSideDp = 176f)
        assertEquals(176f, defW, 0.01f)
        assertEquals(176f, defH, 0.01f)
    }

    @Test
    fun `isShortVideoCandidate filters large or long videos while allowing webm stickers`() {
        val shortMp4 = MessageKind.Video(
            body = "clip.mp4",
            mxcUrl = "mxc://matrix.org/1",
            durationMs = 8_000L,
            mimeType = "video/mp4",
            sizeBytes = 2_000_000L,
        )
        assertTrue(shortMp4.isShortVideoCandidate())

        val largeMovie = MessageKind.Video(
            body = "movie.mp4",
            mxcUrl = "mxc://matrix.org/2",
            durationMs = 600_000L,
            mimeType = "video/mp4",
            sizeBytes = 50_000_000L,
        )
        assertFalse(largeMovie.isShortVideoCandidate())
    }
}
