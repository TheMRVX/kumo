package com.v2ray.ang.ui.kumo

import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.resolveServiceStartToastRes
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.enums.Language
import com.v2ray.ang.handler.computeInitialDelayMillis
import com.v2ray.ang.handler.resolveEffectiveAutoUpdateIntervalMinutes
import com.v2ray.ang.ui.kumo.components.PingSegmentContent
import com.v2ray.ang.ui.kumo.components.formatConnectionDuration
import com.v2ray.ang.ui.kumo.components.resolveCloudActionHintRes
import com.v2ray.ang.ui.kumo.components.resolveInitialOnboardingLanguageCode
import com.v2ray.ang.ui.kumo.components.resolveLanguageOnboardingContinueLabelRes
import com.v2ray.ang.ui.kumo.components.resolvePingSegmentContent
import com.v2ray.ang.ui.kumo.components.resolveTelemetryConnectionLabelRes
import com.v2ray.ang.ui.kumo.components.resolveTelemetrySecurityLabelRes
import com.v2ray.ang.ui.kumo.components.resolveTestConnectionButtonLabelRes
import com.v2ray.ang.ui.kumo.components.shouldShowConnectionTimer
import com.v2ray.ang.ui.kumo.sheets.ServerRowTrailingState
import com.v2ray.ang.ui.kumo.sheets.resolveActiveLanguageSubtitleRes
import com.v2ray.ang.ui.kumo.sheets.resolveServerRowTrailingState
import com.v2ray.ang.ui.kumo.sheets.shouldShowSubscriptionSaveButton
import com.v2ray.ang.ui.main.ConnectionIndicatorState
import com.v2ray.ang.ui.main.ConnectionStatus
import com.v2ray.ang.ui.main.MainStatus
import com.v2ray.ang.ui.main.connectionDurationFlow
import com.v2ray.ang.ui.main.isConnectionStatusUnreachable
import com.v2ray.ang.ui.main.resolveConnectionIndicatorState
import com.v2ray.ang.ui.main.resolveDisplayedPingMillis
import com.v2ray.ang.ui.main.shouldAutoRefreshSubscriptionsOnOpen
import com.v2ray.ang.ui.main.shouldShowFirstLaunchLanguagePicker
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
    fun resolveDisplayedPingMillis_hidesWhenDisconnectedAndPrioritizesLiveResultWhenConnected() {
        // Disconnected never surfaces a ping value in the Ping cell
        assertNull(
            resolveDisplayedPingMillis(
                isRunning = false,
                status = MainStatus.Disconnected,
                serverPingMillis = 84L
            )
        )
        assertNull(
            resolveDisplayedPingMillis(
                isRunning = false,
                status = MainStatus.ConnectionTest(ConnectionTestResult(delayMillis = 132L)),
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
        assertFalse(shouldShowConnectionTimer(ConnectionStatus.UNREACHABLE))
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

    @Test
    fun resolveConnectionIndicatorState_keepsConnectingDuringInitialVerificationAndConnectedOnManualRetest() {
        // Right after core starts while initial connect-time verification probe is running:
        // status stays CONNECTING and timer stays hidden (0L).
        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTING,
                isTesting = true,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = false,
                isTesting = true,
                durationSeconds = 2L,
                isVerifyingConnection = true
            )
        )

        // Manual re-test after already connected: stays CONNECTED with live duration ticking.
        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTED,
                isTesting = true,
                durationSeconds = 48L,
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = false,
                isTesting = true,
                durationSeconds = 48L,
                isVerifyingConnection = false
            )
        )

        // Bulk server test while disconnected: stays DISCONNECTED (never switches capsule to Testing).
        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.DISCONNECTED,
                isTesting = true,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = false,
                isConnecting = false,
                isTesting = true,
                durationSeconds = 0L,
                isVerifyingConnection = false
            )
        )
    }

    @Test
    fun resolvePingSegmentContent_hidesPingWhenDisconnectedAndRendersSpinnerWhileTesting() {
        // Single-server test (connect verification or manual ping): spinner only, no "Testing..." text
        assertEquals(
            PingSegmentContent.SpinnerOnly,
            resolvePingSegmentContent(isRunning = true, isTesting = true, testProgressText = null, pingMillis = 120L)
        )
        assertEquals(
            PingSegmentContent.SpinnerOnly,
            resolvePingSegmentContent(isRunning = false, isTesting = true, testProgressText = "   ", pingMillis = null)
        )

        // Bulk server scan: preserves localized progress counter even while disconnected
        assertEquals(
            PingSegmentContent.BulkProgress("۳ / ۱۲"),
            resolvePingSegmentContent(isRunning = false, isTesting = true, testProgressText = "۳ / ۱۲", pingMillis = null)
        )

        // Disconnected idle always shows placeholder (never stale ping or timeout)
        assertEquals(
            PingSegmentContent.Placeholder,
            resolvePingSegmentContent(isRunning = false, isTesting = false, testProgressText = null, pingMillis = 124L)
        )
        assertEquals(
            PingSegmentContent.Placeholder,
            resolvePingSegmentContent(isRunning = false, isTesting = false, testProgressText = null, pingMillis = -1L)
        )

        // Connected idle states: measured latency, timeout, placeholder
        assertEquals(
            PingSegmentContent.Latency(124L),
            resolvePingSegmentContent(isRunning = true, isTesting = false, testProgressText = null, pingMillis = 124L)
        )
        assertEquals(
            PingSegmentContent.Unavailable,
            resolvePingSegmentContent(isRunning = true, isTesting = false, testProgressText = null, pingMillis = -1L)
        )
        assertEquals(
            PingSegmentContent.Placeholder,
            resolvePingSegmentContent(isRunning = true, isTesting = false, testProgressText = null, pingMillis = 0L)
        )
        assertEquals(
            PingSegmentContent.Placeholder,
            resolvePingSegmentContent(isRunning = true, isTesting = false, testProgressText = null, pingMillis = null)
        )
    }

    @Test
    fun resolveTestConnectionButtonLabelRes_switchesToCancelTestWhileRunning() {
        assertEquals(R.string.kumo_test_connection, resolveTestConnectionButtonLabelRes(isTesting = false))
        assertEquals(R.string.kumo_cancel_test, resolveTestConnectionButtonLabelRes(isTesting = true))
    }

    @Test
    fun resolveServerRowTrailingState_showsSpinnerWhileTestingAndLatencyAfterward() {
        assertEquals(
            ServerRowTrailingState.TESTING,
            resolveServerRowTrailingState(isServerTesting = true, pingMillis = 0L)
        )
        // Active test spinner overrides previous cached latency until fresh result arrives
        assertEquals(
            ServerRowTrailingState.TESTING,
            resolveServerRowTrailingState(isServerTesting = true, pingMillis = 92L)
        )
        assertEquals(
            ServerRowTrailingState.LATENCY,
            resolveServerRowTrailingState(isServerTesting = false, pingMillis = 92L)
        )
        assertEquals(
            ServerRowTrailingState.LATENCY,
            resolveServerRowTrailingState(isServerTesting = false, pingMillis = -1L)
        )
        assertEquals(
            ServerRowTrailingState.NONE,
            resolveServerRowTrailingState(isServerTesting = false, pingMillis = 0L)
        )
    }

    @Test
    fun shouldAutoRefreshSubscriptionsOnOpen_enforcesActiveSubscriptionsSyncAndDebounce() {
        // First open with active subscriptions refreshes immediately
        assertTrue(
            shouldAutoRefreshSubscriptionsOnOpen(
                hasActiveSubscriptions = true,
                isSyncing = false,
                lastAttemptElapsedMs = null,
                nowElapsedMs = 1_000L
            )
        )
        // Rapid duplicate within debounce window is suppressed
        assertFalse(
            shouldAutoRefreshSubscriptionsOnOpen(
                hasActiveSubscriptions = true,
                isSyncing = false,
                lastAttemptElapsedMs = 10_000L,
                nowElapsedMs = 12_500L,
                minGapMs = 3_000L
            )
        )
        // Re-open after debounce window refreshes again
        assertTrue(
            shouldAutoRefreshSubscriptionsOnOpen(
                hasActiveSubscriptions = true,
                isSyncing = false,
                lastAttemptElapsedMs = 10_000L,
                nowElapsedMs = 13_000L,
                minGapMs = 3_000L
            )
        )
        // No subscriptions or already syncing does not trigger
        assertFalse(
            shouldAutoRefreshSubscriptionsOnOpen(
                hasActiveSubscriptions = false,
                isSyncing = false,
                lastAttemptElapsedMs = null,
                nowElapsedMs = 20_000L
            )
        )
        assertFalse(
            shouldAutoRefreshSubscriptionsOnOpen(
                hasActiveSubscriptions = true,
                isSyncing = true,
                lastAttemptElapsedMs = null,
                nowElapsedMs = 20_000L
            )
        )
    }

    @Test
    fun subscriptionAutoUpdateScheduling_defaultsToTwelveHoursAndComputesInitialDelay() {
        assertEquals(720L, AppConfig.SUBSCRIPTION_DEFAULT_INTERVAL_MINUTES)
        assertEquals(720L, resolveEffectiveAutoUpdateIntervalMinutes(configuredMinutes = 0L))
        assertEquals(720L, resolveEffectiveAutoUpdateIntervalMinutes(configuredMinutes = -5L))
        // Legacy 24-hour default migrates to 12 hours
        assertEquals(720L, resolveEffectiveAutoUpdateIntervalMinutes(configuredMinutes = 1440L))
        // Shorter custom interval is preserved down to WorkManager's 15-minute minimum
        assertEquals(180L, resolveEffectiveAutoUpdateIntervalMinutes(configuredMinutes = 180L))
        assertEquals(15L, resolveEffectiveAutoUpdateIntervalMinutes(configuredMinutes = 5L))

        val intervalMs = 720L * 60_000L
        val baseNow = 1_700_000_000_000L
        // Never updated + KEEP runs immediately
        assertEquals(
            0L,
            computeInitialDelayMillis(
                lastUpdatedMillis = 0L,
                intervalMinutes = 720L,
                nowMillis = baseNow,
                isReplacePolicy = false
            )
        )
        // Updated 2 hours ago -> 10 hours remaining
        assertEquals(
            intervalMs - 2L * 3_600_000L,
            computeInitialDelayMillis(
                lastUpdatedMillis = baseNow - 2L * 3_600_000L,
                intervalMinutes = 720L,
                nowMillis = baseNow,
                isReplacePolicy = true
            )
        )
        // Just updated -> full 12 hours remaining
        assertEquals(
            intervalMs,
            computeInitialDelayMillis(
                lastUpdatedMillis = baseNow,
                intervalMinutes = 720L,
                nowMillis = baseNow,
                isReplacePolicy = true
            )
        )
        // Overdue + REPLACE clamps to 5s safety floor
        assertEquals(
            5_000L,
            computeInitialDelayMillis(
                lastUpdatedMillis = baseNow - intervalMs - 60_000L,
                intervalMinutes = 720L,
                nowMillis = baseNow,
                isReplacePolicy = true
            )
        )
    }

    @Test
    fun resolveActiveLanguageSubtitleRes_reflectsActiveLocaleWithoutSystemDefault() {
        assertEquals(
            R.string.kumo_language_english_full,
            resolveActiveLanguageSubtitleRes(isPersian = false)
        )
        assertEquals(
            R.string.kumo_language_persian_full,
            resolveActiveLanguageSubtitleRes(isPersian = true)
        )
    }

    @Test
    fun firstLaunchLanguageOnboarding_showsOnlyOnFirstEntryAndMatchesSelectedLanguage() {
        // Fresh install (null, empty, or auto) shows onboarding
        assertTrue(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = false, savedLanguageCode = null))
        assertTrue(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = false, savedLanguageCode = ""))
        assertTrue(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = false, savedLanguageCode = Language.AUTO.code))

        // Completed onboarding or previously chosen explicit language does not show onboarding
        assertFalse(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = true, savedLanguageCode = null))
        assertFalse(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = true, savedLanguageCode = Language.AUTO.code))
        assertFalse(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = false, savedLanguageCode = Language.ENGLISH.code))
        assertFalse(shouldShowFirstLaunchLanguagePicker(onboardingCompleted = false, savedLanguageCode = Language.PERSIAN.code))

        // Initial selection matches device locale
        assertEquals(Language.ENGLISH.code, resolveInitialOnboardingLanguageCode(isDevicePersian = false))
        assertEquals(Language.PERSIAN.code, resolveInitialOnboardingLanguageCode(isDevicePersian = true))

        // Primary CTA label dynamically matches currently highlighted option
        assertEquals(
            R.string.kumo_lang_onboarding_continue_en,
            resolveLanguageOnboardingContinueLabelRes(Language.ENGLISH.code)
        )
        assertEquals(
            R.string.kumo_lang_onboarding_continue_fa,
            resolveLanguageOnboardingContinueLabelRes(Language.PERSIAN.code)
        )
    }

    @Test
    fun shouldShowSubscriptionSaveButton_onlyVisibleWhenInputIsNonBlank() {
        assertFalse(shouldShowSubscriptionSaveButton(""))
        assertFalse(shouldShowSubscriptionSaveButton("   \t\n "))
        assertTrue(shouldShowSubscriptionSaveButton("https://example.com/sub"))
    }

    @Test
    fun unreachableConnection_surfacesUnreachableStatusHidesTimerAndUpdatesTelemetryAndHint() {
        // Timeout test result marks connection unreachable; positive delay or other states do not
        assertTrue(
            isConnectionStatusUnreachable(
                MainStatus.ConnectionTest(ConnectionTestResult(delayMillis = -1L, errorMessage = "timeout"))
            )
        )
        assertFalse(
            isConnectionStatusUnreachable(
                MainStatus.ConnectionTest(ConnectionTestResult(delayMillis = 128L))
            )
        )
        assertFalse(isConnectionStatusUnreachable(MainStatus.Testing))
        assertFalse(isConnectionStatusUnreachable(MainStatus.Connected))
        assertFalse(isConnectionStatusUnreachable(MainStatus.Disconnected))

        // Running service with failed probe reports UNREACHABLE and resets duration to 0
        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.UNREACHABLE,
                isTesting = false,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = false,
                isTesting = false,
                durationSeconds = 19L,
                isVerifyingConnection = false,
                isConnectionUnreachable = true
            )
        )

        // While re-verifying from an unreachable state, status shows CONNECTING (never flashing CONNECTED)
        assertEquals(
            ConnectionIndicatorState(
                status = ConnectionStatus.CONNECTING,
                isTesting = true,
                durationSeconds = 0L
            ),
            resolveConnectionIndicatorState(
                isRunning = true,
                isConnecting = false,
                isTesting = true,
                durationSeconds = 0L,
                isVerifyingConnection = true,
                isConnectionUnreachable = true
            )
        )

        // Cloud action hint always shows "Tap to disconnect" while active, connecting, or unreachable
        assertEquals(R.string.kumo_tap_to_connect, resolveCloudActionHintRes(ConnectionStatus.DISCONNECTED))
        assertEquals(R.string.kumo_tap_to_disconnect, resolveCloudActionHintRes(ConnectionStatus.CONNECTING))
        assertEquals(R.string.kumo_tap_to_disconnect, resolveCloudActionHintRes(ConnectionStatus.CONNECTED))
        assertEquals(R.string.kumo_tap_to_disconnect, resolveCloudActionHintRes(ConnectionStatus.UNREACHABLE))

        // Telemetry CONNECTION and SECURITY cells never falsely report Active/Encrypted on timeout or while connecting
        assertEquals(R.string.kumo_status_active, resolveTelemetryConnectionLabelRes(ConnectionStatus.CONNECTED))
        assertEquals(R.string.kumo_connection_unreachable, resolveTelemetryConnectionLabelRes(ConnectionStatus.UNREACHABLE))
        assertEquals(R.string.kumo_status_standby, resolveTelemetryConnectionLabelRes(ConnectionStatus.CONNECTING))
        assertEquals(R.string.kumo_status_standby, resolveTelemetryConnectionLabelRes(ConnectionStatus.DISCONNECTED))

        assertEquals(R.string.kumo_status_encrypted, resolveTelemetrySecurityLabelRes(ConnectionStatus.CONNECTED))
        assertEquals(R.string.kumo_status_unprotected, resolveTelemetrySecurityLabelRes(ConnectionStatus.UNREACHABLE))
        assertEquals(R.string.kumo_status_unprotected, resolveTelemetrySecurityLabelRes(ConnectionStatus.CONNECTING))
        assertEquals(R.string.kumo_status_unprotected, resolveTelemetrySecurityLabelRes(ConnectionStatus.DISCONNECTED))
    }
}
