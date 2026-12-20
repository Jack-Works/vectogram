package com.vectogram.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BridgeUserBadgeTest {

    @Test
    fun `strips telegram discord and twitter suffixes when enabled`() {
        val tg = parseBridgeUserName("Alice (Telegram)", enabled = true)
        assertEquals("Alice", tg.displayName)
        assertEquals(BridgePlatform.TELEGRAM, tg.platform)

        val dc = parseBridgeUserName("Bob #1234 (Discord)", enabled = true)
        assertEquals("Bob #1234", dc.displayName)
        assertEquals(BridgePlatform.DISCORD, dc.platform)

        val tw = parseBridgeUserName("Charlie (Twitter)", enabled = true)
        assertEquals("Charlie", tw.displayName)
        assertEquals(BridgePlatform.TWITTER, tw.platform)
    }

    @Test
    fun `keeps raw name when disabled or unmatched or suffix-only`() {
        val disabled = parseBridgeUserName("Alice (Telegram)", enabled = false)
        assertEquals("Alice (Telegram)", disabled.displayName)
        assertNull(disabled.platform)

        val other = parseBridgeUserName("Alice (Signal)", enabled = true)
        assertEquals("Alice (Signal)", other.displayName)
        assertNull(other.platform)

        val midText = parseBridgeUserName("Alice (Telegram) Bot", enabled = true)
        assertEquals("Alice (Telegram) Bot", midText.displayName)
        assertNull(midText.platform)

        val suffixOnly = parseBridgeUserName(" (Telegram)", enabled = true)
        assertEquals(" (Telegram)", suffixOnly.displayName)
        assertNull(suffixOnly.platform)
    }
}
