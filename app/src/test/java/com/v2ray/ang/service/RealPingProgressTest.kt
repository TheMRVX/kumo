package com.v2ray.ang.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RealPingProgressTest {

    @Test
    fun formatRealPingProgress_keepsTotalConstantAcrossTestLifecycle() {
        val total = 12
        assertEquals("0 / 12", formatRealPingProgress(completed = 0, total = total))
        assertEquals("1 / 12", formatRealPingProgress(completed = 1, total = total))
        assertEquals("7 / 12", formatRealPingProgress(completed = 7, total = total))
        assertEquals("12 / 12", formatRealPingProgress(completed = 12, total = total))
    }

    @Test
    fun formatRealPingProgress_clampsOutOfRangeValuesSafely() {
        assertEquals("0 / 0", formatRealPingProgress(completed = 0, total = 0))
        assertEquals("0 / 0", formatRealPingProgress(completed = 3, total = -5))
        assertEquals("0 / 5", formatRealPingProgress(completed = -2, total = 5))
        assertEquals("5 / 5", formatRealPingProgress(completed = 9, total = 5))
    }
}
