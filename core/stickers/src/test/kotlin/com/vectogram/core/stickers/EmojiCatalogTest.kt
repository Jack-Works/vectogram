package com.vectogram.core.stickers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {

    @Test
    fun `catalog contains all 8 categories and over 300 unique emojis`() {
        assertEquals(8, EmojiCatalog.categories.size)
        assertTrue(
            "Expected at least 300 emojis, found ${EmojiCatalog.all.size}",
            EmojiCatalog.all.size >= 300,
        )

        val uniqueCount = EmojiCatalog.all.map { it.emoji }.toSet().size
        assertEquals("Duplicate emojis detected in EmojiCatalog", EmojiCatalog.all.size, uniqueCount)

        for (category in EmojiCatalog.categories) {
            val entries = EmojiCatalog.byCategory(category)
            assertTrue("Category $category should not be empty", entries.isNotEmpty())
        }
    }

    @Test
    fun `search supports English keywords case-insensitively`() {
        val catResults = EmojiCatalog.search("cat")
        assertTrue(catResults.any { it.emoji == "🐱" })

        val rocketResults = EmojiCatalog.search("ROCKET")
        assertTrue(rocketResults.any { it.emoji == "🚀" })

        val coffeeResults = EmojiCatalog.search("coffee")
        assertTrue(coffeeResults.any { it.emoji == "☕" })

        val heartResults = EmojiCatalog.search("heart")
        assertTrue(heartResults.any { it.emoji == "❤️" })
    }

    @Test
    fun `search supports Chinese keywords`() {
        val smileResults = EmojiCatalog.search("笑")
        assertTrue(smileResults.any { it.emoji == "😀" || it.emoji == "😂" })

        val catResults = EmojiCatalog.search("猫")
        assertTrue(catResults.any { it.emoji == "🐱" })

        val coffeeResults = EmojiCatalog.search("咖啡")
        assertTrue(coffeeResults.any { it.emoji == "☕" })

        val chinaResults = EmojiCatalog.search("中国")
        assertTrue(chinaResults.any { it.emoji == "🇨🇳" })

        val thumbsUpResults = EmojiCatalog.search("点赞")
        assertTrue(thumbsUpResults.any { it.emoji == "👍" })
    }

    @Test
    fun `search supports direct emoji match and handles blank or unknown queries`() {
        val direct = EmojiCatalog.search("🔥")
        assertEquals("🔥", direct.firstOrNull()?.emoji)

        assertTrue(EmojiCatalog.search("").isEmpty())
        assertTrue(EmojiCatalog.search("   ").isEmpty())
        assertTrue(EmojiCatalog.search("nonexistent_xyz_keyword_999").isEmpty())
    }
}
