package com.focusguard

import com.focusguard.core.domain.model.BlockReason
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BlockedTextTest {
    @Test
    fun `the app's name is used when known`() {
        assertEquals(BlockedText("Instagram is blocked"), blockedText(BlockReason.ALWAYS_BLOCKED, "Instagram"))
        assertEquals(BlockedText("YouTube limit reached", "Resets at midnight"), blockedText(BlockReason.TIME_LIMIT_REACHED, "YouTube"))
    }

    @Test
    fun `an unknown app reads as this app`() {
        assertEquals("This app limit reached", blockedText(BlockReason.TIME_LIMIT_REACHED, null).headline)
        assertEquals(BlockedText("This app is blocked", "Outside allowed hours"), blockedText(BlockReason.OUTSIDE_ALLOWED_WINDOW, null))
    }

    @Test
    fun `feeds, websites and bedtime have fixed text`() {
        assertEquals(BlockedText("This feed is blocked"), blockedText(BlockReason.CONTENT_FILTER, "Instagram"))
        assertEquals(BlockedText("This website is blocked"), blockedText(BlockReason.WEBSITE_BLOCKED, null))
        assertEquals(BlockedText("Bedtime", "Blocked until bedtime ends"), blockedText(BlockReason.BEDTIME, "Instagram"))
        assertNull(blockedText(BlockReason.CONTENT_FILTER, null).body)
    }
}
