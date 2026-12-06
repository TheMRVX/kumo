package com.v2ray.ang.ui.kumo

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.kumo.components.KumoToastDefaults
import com.v2ray.ang.ui.kumo.components.KumoToastItem
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.ToastType
import com.v2ray.ang.ui.kumo.components.enqueueToastWithSeverityEviction
import com.v2ray.ang.ui.kumo.components.resolveToastDurationMs
import com.v2ray.ang.ui.kumo.theme.localizeDigitsForLocale
import com.v2ray.ang.ui.main.ConnectReadiness
import com.v2ray.ang.ui.main.resolveConnectReadiness
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class KumoUxAuditTest {

    @AfterEach
    fun tearDown() {
        KumoToastManager.resetForTest()
    }

    private fun server(guid: String): ServersCache = ServersCache(
        guid = guid,
        profile = ProfileItem.create(EConfigType.VLESS).apply { remarks = guid },
        testDelayMillis = 0L
    )

    @Test
    fun severityAwareEviction_preservesErrorsAndEvictsLowestSeverityFirst() {
        val initial = listOf(
            KumoToastItem(id = 1L, message = "Critical error", type = ToastType.ERROR),
            KumoToastItem(id = 2L, message = "Routine info", type = ToastType.INFO),
            KumoToastItem(id = 3L, message = "Connected", type = ToastType.SUCCESS)
        )

        // Incoming WARNING should evict INFO (id=2), NOT ERROR (id=1)
        val warningResult = enqueueToastWithSeverityEviction(
            current = initial,
            incoming = KumoToastItem(id = 4L, message = "Warning", type = ToastType.WARNING)
        )
        assertTrue(warningResult.accepted)
        assertEquals(listOf(2L), warningResult.evictedIds)
        assertEquals(listOf(1L, 3L, 4L), warningResult.updatedToasts.map { it.id })

        // When all 3 visible toasts are ERRORs, incoming INFO is rejected instead of evicting an ERROR
        val allErrors = listOf(
            KumoToastItem(id = 10L, message = "Err 1", type = ToastType.ERROR),
            KumoToastItem(id = 11L, message = "Err 2", type = ToastType.ERROR),
            KumoToastItem(id = 12L, message = "Err 3", type = ToastType.ERROR)
        )
        val rejectedInfo = enqueueToastWithSeverityEviction(
            current = allErrors,
            incoming = KumoToastItem(id = 13L, message = "Routine", type = ToastType.INFO)
        )
        assertFalse(rejectedInfo.accepted)
        assertTrue(rejectedInfo.evictedIds.isEmpty())
        assertEquals(listOf(10L, 11L, 12L), rejectedInfo.updatedToasts.map { it.id })
    }

    @Test
    fun resolveToastDurationMs_respectsLongFlagAndErrorSeverity() {
        assertEquals(KumoToastDefaults.SHORT_DURATION_MS, resolveToastDurationMs(ToastType.INFO, long = false))
        assertEquals(KumoToastDefaults.LONG_DURATION_MS, resolveToastDurationMs(ToastType.INFO, long = true))
        assertEquals(KumoToastDefaults.LONG_DURATION_MS, resolveToastDurationMs(ToastType.ERROR, long = false))
        assertEquals(KumoToastDefaults.LONG_DURATION_MS, resolveToastDurationMs(ToastType.ERROR, long = true))
    }

    @Test
    fun toastManager_buffersColdStartToastsInForegroundAndSupportsPauseAndConcurrency() {
        // Backgrounded (no foreground activity, no host) -> returns false
        assertFalse(KumoToastManager.tryShow("Background message", ToastType.INFO))

        // Cold-start window: Activity entered foreground before KumoToastHost mounted -> queued!
        KumoToastManager.onForegroundActivityEntered()
        assertTrue(KumoToastManager.tryShow("Cold start message", ToastType.WARNING, long = true))
        val queued = KumoToastManager.toasts.value
        assertEquals(1, queued.size)
        assertEquals(KumoToastDefaults.LONG_DURATION_MS, queued.first().durationMs)

        // Pause / resume toggle works cleanly
        val id = queued.first().id
        KumoToastManager.togglePause(id)
        assertTrue(KumoToastManager.toasts.value.first { it.id == id }.isPaused)
        KumoToastManager.togglePause(id)
        assertFalse(KumoToastManager.toasts.value.first { it.id == id }.isPaused)

        // Manual dismiss marks invisible immediately
        KumoToastManager.dismiss(id)
        assertFalse(KumoToastManager.toasts.value.first { it.id == id }.isVisible)

        // Multi-threaded concurrent enqueue stress test maintains visible cap without races
        val pool = Executors.newFixedThreadPool(4)
        val latch = CountDownLatch(40)
        repeat(40) { idx ->
            pool.execute {
                try {
                    KumoToastManager.show("Msg $idx", if (idx % 5 == 0) ToastType.ERROR else ToastType.INFO)
                } finally {
                    latch.countDown()
                }
            }
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS))
        pool.shutdownNow()
        assertTrue(KumoToastManager.toasts.value.count { it.isVisible } <= KumoToastDefaults.MAX_VISIBLE_TOASTS)
    }

    @Test
    fun resolveConnectReadiness_preventsColdStartRaceAndSilentAutoSelection() {
        // Cold start before initial servers load -> LoadingServers (not false "No server selected")
        assertEquals(
            ConnectReadiness.LoadingServers,
            resolveConnectReadiness(
                isInitialServersLoaded = false,
                selectedGuid = null,
                servers = emptyList()
            )
        )

        // Loaded with no servers -> NoServersAvailable
        assertEquals(
            ConnectReadiness.NoServersAvailable,
            resolveConnectReadiness(
                isInitialServersLoaded = true,
                selectedGuid = null,
                servers = emptyList()
            )
        )

        // Loaded with servers but none selected -> RequiresExplicitSelection (no silent auto-select)
        assertEquals(
            ConnectReadiness.RequiresExplicitSelection,
            resolveConnectReadiness(
                isInitialServersLoaded = true,
                selectedGuid = null,
                servers = listOf(server("guid-1"), server("guid-2"))
            )
        )

        // Loaded with valid selected server -> Ready
        assertEquals(
            ConnectReadiness.Ready("guid-2"),
            resolveConnectReadiness(
                isInitialServersLoaded = true,
                selectedGuid = "guid-2",
                servers = listOf(server("guid-1"), server("guid-2"))
            )
        )
    }

    @Test
    fun classifyClipboardContent_distinguishesEmptyFromInvalidAndValidPayloads() {
        assertEquals(ClipboardImportResult.Empty, classifyClipboardContent(null))
        assertEquals(ClipboardImportResult.Empty, classifyClipboardContent("   \n\t "))

        assertEquals(ClipboardImportResult.InvalidContent, classifyClipboardContent("hello world"))
        assertEquals(ClipboardImportResult.InvalidContent, classifyClipboardContent("12345"))

        assertEquals(
            ClipboardImportResult.Valid("https://example.com/sub"),
            classifyClipboardContent("  https://example.com/sub  ")
        )
        assertEquals(
            ClipboardImportResult.Valid("vless://uuid@example.com:443#DE"),
            classifyClipboardContent("vless://uuid@example.com:443#DE")
        )
        assertEquals(
            ClipboardImportResult.Valid("{\"outbounds\":[]}"),
            classifyClipboardContent("{\"outbounds\":[]}")
        )
        assertEquals(
            ClipboardImportResult.Valid("dmxlc3M6Ly90ZXN0QGV4YW1wbGUuY29tOjQ0Mw=="),
            classifyClipboardContent("dmxlc3M6Ly90ZXN0QGV4YW1wbGUuY29tOjQ0Mw==")
        )
    }

    @Test
    fun localizeDigitsForLocale_convertsProgressCounterToPersianNumeralsInFaMode() {
        val fa = Locale.forLanguageTag("fa")
        val en = Locale.ENGLISH

        assertEquals("۰ / ۱۲", localizeDigitsForLocale("0 / 12", fa))
        assertEquals("۳ / ۱۲", localizeDigitsForLocale("3 / 12", fa))
        assertEquals("۱۲ / ۱۲", localizeDigitsForLocale("12 / 12", fa))
        assertEquals("3 / 12", localizeDigitsForLocale("3 / 12", en))
    }
}
