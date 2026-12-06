package com.v2ray.ang.ui.kumo

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.dispatchInAppToast
import com.v2ray.ang.extension.normalizeToastMessage
import com.v2ray.ang.ui.compose.ToastType
import com.v2ray.ang.ui.kumo.components.ToastType as KumoToastType
import com.v2ray.ang.ui.main.selectFastestFromFreshResults
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SmartConnectAndToastTest {

    private fun server(guid: String, delayMillis: Long): ServersCache = ServersCache(
        guid = guid,
        profile = ProfileItem.create(EConfigType.VLESS).apply { remarks = guid },
        testDelayMillis = delayMillis
    )

    @Test
    fun selectFastestFromFreshResults_ignoresOutdatedCachedDelaysWhenNoFreshResultsExist() {
        val serversWithStaleCache = listOf(
            server("guid-stale-fast", 18L),
            server("guid-stale-medium", 95L)
        )
        assertNull(selectFastestFromFreshResults(serversWithStaleCache, emptyMap()))
        assertNull(
            selectFastestFromFreshResults(
                serversWithStaleCache,
                mapOf("guid-stale-fast" to -1L, "guid-stale-medium" to 0L)
            )
        )
    }

    @Test
    fun selectFastestFromFreshResults_selectsLowestFreshDelayOverFasterStaleCache() {
        val servers = listOf(
            server("guid-stale-fast", 15L),
            server("guid-fresh-slow", 240L),
            server("guid-fresh-fastest", 64L),
            server("guid-fresh-timeout", 22L)
        )
        val freshResults = mapOf(
            "guid-stale-fast" to -1L,
            "guid-fresh-slow" to 190L,
            "guid-fresh-fastest" to 64L,
            "guid-fresh-timeout" to -1L
        )

        val best = selectFastestFromFreshResults(servers, freshResults)
        assertEquals("guid-fresh-fastest", best?.guid)
    }

    @Test
    fun dispatchInAppToast_forwardsTypeAndLongFlagToUnifiedKumoToast() {
        val captured = mutableListOf<Triple<String, KumoToastType, Boolean>>()

        val handled = dispatchInAppToast(
            message = "Connected",
            type = ToastType.SUCCESS,
            long = true,
            tryKumoToast = { message, kumoType, long ->
                captured += Triple(message, kumoType, long)
                true
            }
        )

        assertTrue(handled)
        assertEquals(listOf(Triple("Connected", KumoToastType.SUCCESS, true)), captured)
    }

    @Test
    fun dispatchInAppToast_substitutesFallbackForEmptyErrorAndReturnsFalseWhenBackgrounded() {
        val captured = mutableListOf<Triple<String, KumoToastType, Boolean>>()

        val handledEmptyError = dispatchInAppToast(
            message = "   ",
            type = ToastType.ERROR,
            long = false,
            fallbackErrorMessage = "Operation failed",
            tryKumoToast = { message, kumoType, long ->
                captured += Triple(message, kumoType, long)
                true
            }
        )

        assertTrue(handledEmptyError)
        assertEquals(listOf(Triple("Operation failed", KumoToastType.ERROR, false)), captured)

        assertNull(normalizeToastMessage("  ", ToastType.INFO, "Operation failed"))
        assertEquals("Operation failed", normalizeToastMessage("", ToastType.ERROR, "Operation failed"))

        val backgrounded = dispatchInAppToast(
            message = "Info",
            type = ToastType.NORMAL,
            tryKumoToast = { _, _, _ -> false }
        )
        assertFalse(backgrounded)
    }

    @Test
    fun resolveLanguageSwitchLabelRes_displaysTargetLanguage() {
        assertEquals(
            com.v2ray.ang.R.string.kumo_lang_persian,
            resolveLanguageSwitchLabelRes(isPersian = false)
        )
        assertEquals(
            com.v2ray.ang.R.string.kumo_lang_english,
            resolveLanguageSwitchLabelRes(isPersian = true)
        )
    }
}
