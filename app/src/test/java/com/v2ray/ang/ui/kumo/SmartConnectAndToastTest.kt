package com.v2ray.ang.ui.kumo

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.dispatchInAppToast
import com.v2ray.ang.ui.compose.ToastType
import com.v2ray.ang.ui.kumo.components.ToastType as KumoToastType
import com.v2ray.ang.ui.main.selectFastestTestedServer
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
    fun selectFastestTestedServer_returnsNullWhenAllServersUntestedOrFailed() {
        val untested = listOf(
            server("guid-1", 0L),
            server("guid-2", 0L),
            server("guid-3", -1L)
        )
        assertNull(selectFastestTestedServer(untested))
        assertNull(selectFastestTestedServer(emptyList()))
    }

    @Test
    fun selectFastestTestedServer_selectsLowestPositiveDelayByGuid() {
        val servers = listOf(
            server("guid-untested", 0L),
            server("guid-timeout", -1L),
            server("guid-slow", 240L),
            server("guid-fastest", 58L),
            server("guid-medium", 112L)
        )

        val best = selectFastestTestedServer(servers)
        assertEquals("guid-fastest", best?.guid)
        assertEquals(58L, best?.testDelayMillis)
    }

    @Test
    fun dispatchInAppToast_prioritizesKumoToastHostOverLegacySnackbar() {
        val kumoMessages = mutableListOf<Pair<String, KumoToastType>>()
        var snackbarCalled = false

        val handled = dispatchInAppToast(
            message = "Connected",
            type = ToastType.SUCCESS,
            tryKumoToast = { message, kumoType ->
                kumoMessages += message to kumoType
                true
            },
            tryAppSnackbar = { _, _, _ ->
                snackbarCalled = true
                true
            }
        )

        assertTrue(handled)
        assertFalse(snackbarCalled)
        assertEquals(listOf("Connected" to KumoToastType.SUCCESS), kumoMessages)
    }

    @Test
    fun dispatchInAppToast_mapsErrorAndInfoAndFallsBackWhenKumoHostInactive() {
        val snackbarCalls = mutableListOf<Pair<String, ToastType>>()

        val handledError = dispatchInAppToast(
            message = "Failed",
            type = ToastType.ERROR,
            tryKumoToast = { _, kumoType ->
                assertEquals(KumoToastType.ERROR, kumoType)
                false
            },
            tryAppSnackbar = { message, type, _ ->
                snackbarCalls += message.toString() to type
                true
            }
        )

        assertTrue(handledError)
        assertEquals(listOf("Failed" to ToastType.ERROR), snackbarCalls)

        val unhandled = dispatchInAppToast(
            message = "Info",
            type = ToastType.NORMAL,
            tryKumoToast = { _, kumoType ->
                assertEquals(KumoToastType.INFO, kumoType)
                false
            },
            tryAppSnackbar = { _, _, _ -> false }
        )
        assertFalse(unhandled)
    }
}
