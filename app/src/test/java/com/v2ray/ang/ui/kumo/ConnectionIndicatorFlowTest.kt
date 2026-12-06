package com.v2ray.ang.ui.kumo

import com.v2ray.ang.R
import com.v2ray.ang.core.resolveServiceStartToastRes
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.ui.kumo.components.formatConnectionDuration
import com.v2ray.ang.ui.kumo.components.shouldShowConnectionTimer
import com.v2ray.ang.ui.main.ConnectionIndicatorState
import com.v2ray.ang.ui.main.ConnectionStatus
import com.v2ray.ang.ui.main.MainStatus
import com.v2ray.ang.ui.main.connectionDurationFlow
import com.v2ray.ang.ui.main.resolveConnectionIndicatorState
import com.v2ray.ang.ui.main.resolveDisplayedPingMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class ConnectionIndicatorFlowTest {

    @Test
    fun resolveDisplayedPingMillis_refreshesOnConnectAndPrioritizesLiveResult() {
        // Disconnected preserves stored server ping
        assertEquals(
            84L,
            resolveDisplayedPingMillis(
                isRunning = false,
                status = MainStatus.Disconnected,
                serverPingMillis = 84L
            )
        )

        // When connected and actively testing, clears stale ping so UI visibly refreshes
        assertNull(
            resolveDisplayedPingMillis(
                isRunning = true,
                status = MainStatus.Testing,
                serverPingMillis = 84L
            )
        )

        // When live connection test succeeds, returns fresh measured delay
        assertEquals(
            132L,
            resolveDisplayedPingMillis(
                isRunning = true,
                status = MainStatus.ConnectionTest(ConnectionTestResult(delayMillis = 132L)),
                serverPingMillis = 84L
            )
        )

        // When live connection test fails, surfaces timeout (-1L) instead of stale ping
        assertEquals(
            -1L,
            resolveDisplayedPingMillis(
                isRunning = true,
                status = MainStatus.ConnectionTest(ConnectionTestResult(delayMillis = -1L, errorMessage = "timeout")),
                serverPingMillis = 84L
            )
        )

        // Connected without active test result falls back to server ping
        assertEquals(
            96L,
            resolveDisplayedPingMillis(
                isRunning = true,
                status = MainStatus.Connected,
                serverPingMillis = 96L
            )
        )
    }

    @Test
    fun formatConnectionDuration_formatsZeroNegativeAndLargeDurationsWithAsciiDigits() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("fa-IR"))
            assertEquals("00:00:00", formatConnectionDuration(0L))
            assertEquals("00:00:00", formatConnectionDuration(-42L))
            assertEquals("00:00:09", formatConnectionDuration(9L))
            assertEquals("00:01:05", formatConnectionDuration(65L))
            assertEquals("01:02:03", formatConnectionDuration(3_723L))
            assertEquals("100:00:00", formatConnectionDuration(360_000L))
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun resolveConnectionIndicatorState_coversAllLifecycleAndTestingBranches() {
        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.DISCONNECTED,
                isTesting = false,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = false,
                isConnecting = false,
                isTesting = false,
                durationSeconds = 25L
            )
        )

        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTING,
                isTesting = false,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = false,
                isConnecting = true,
                isTesting = false,
                durationSeconds = 12L
            )
        )

        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTED,
                isTesting = false,
                durationSeconds = 95L
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = true,
                isTesting = false,
                durationSeconds = 95L
            )
        )

        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTED,
                isTesting = true,
                durationSeconds = 40L
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = false,
                isTesting = true,
                durationSeconds = 40L
            )
        )

        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTED,
                isTesting = false,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = false,
                isTesting = false,
                durationSeconds = -5L
            )
        )
    }

    @Test
    fun connectionDurationFlow_ticksWhileConnectedAndResetsOnDisconnect() {
        runBlocking {
            withTimeout(5_000L) {
                val fakeClockMs = AtomicLong(10_000L)
                val startedAt = MutableStateFlow<Long?>(null)
                val observed = MutableStateFlow(-1L)

                val collectorJob = launch {
                    connectionDurationFlow(
                        connectedSinceElapsedMs = startedAt,
                        clockMillis = fakeClockMs::get,
                        tickMillis = 15L
                    ).collect { seconds ->
                        observed.value = seconds
                    }
                }

                try {
                    // Initial disconnected state emits 0s
                    assertEquals(0L, observed.first { it == 0L })

                    // Connect at t = 10_000ms and advance clock by 4.6s
                    startedAt.value = 10_000L
                    fakeClockMs.set(14_600L)
                    assertEquals(4L, observed.first { it == 4L })

                    // Advance clock to 75s elapsed
                    fakeClockMs.set(85_000L)
                    assertEquals(75L, observed.first { it == 75L })

                    // Disconnect resets immediately to 0s
                    startedAt.value = null
                    assertEquals(0L, observed.first { it == 0L })

                    // Clock skew below startedAt clamps to 0s
                    fakeClockMs.set(5_000L)
                    startedAt.value = 10_000L
                    assertEquals(0L, observed.first { it == 0L })
                } finally {
                    collectorJob.cancel()
                }
            }
        }
    }

    @Test
    fun shouldShowConnectionTimer_hidesWhenInactiveAndRevealsWhenConnected() {
        assertFalse(shouldShowConnectionTimer(ConnectionStatus.DISCONNECTED))
        assertFalse(shouldShowConnectionTimer(ConnectionStatus.CONNECTING))
        assertTrue(shouldShowConnectionTimer(ConnectionStatus.CONNECTED))
    }

    @Test
    fun resolveServiceStartToastRes_suppressesDuplicateStartToastForInAppStarts() {
        // In-app start without proxy sharing emits no pre-start toast (avoids duplicate with StateStartSuccess)
        assertNull(
            resolveServiceStartToastRes(
                proxySharingEnabled = false,
                showStartToast = false
            )
        )
        // Headless toggle start without proxy sharing still shows starting toast
        assertEquals(
            R.string.toast_services_start,
            resolveServiceStartToastRes(
                proxySharingEnabled = false,
                showStartToast = true
            )
        )
        // Proxy sharing security warning always takes precedence
        assertEquals(
            R.string.toast_warning_pref_proxysharing_short,
            resolveServiceStartToastRes(
                proxySharingEnabled = true,
                showStartToast = false
            )
        )
        assertEquals(
            R.string.toast_warning_pref_proxysharing_short,
            resolveServiceStartToastRes(
                proxySharingEnabled = true,
                showStartToast = true
            )
        )
    }
}
