package com.v2ray.ang.ui.kumo

import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.ui.kumo.components.ServiceExpiryDisplay
import com.v2ray.ang.ui.kumo.components.ServiceUsageDisplay
import com.v2ray.ang.ui.kumo.components.formatBidiIsolatedName
import com.v2ray.ang.ui.kumo.components.formatLtrIsolatedMetric
import com.v2ray.ang.ui.kumo.components.resolveFirstRunActiveStep
import com.v2ray.ang.ui.kumo.components.resolveServiceExpiryDisplay
import com.v2ray.ang.ui.kumo.components.resolveServiceUsageDisplay
import com.v2ray.ang.ui.kumo.components.shouldShowAddSubscriptionHoverHint
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.main.findSupersededSubscriptionIds
import com.v2ray.ang.ui.main.shouldShowFirstRunGuide
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

class ServiceUsageAndGuideTest {

    private val gib = 1024L * 1024L * 1024L
    private val mib = 1024L * 1024L

    @Test
    fun resolveServiceUsageDisplay_formatsLimitedQuotaCompactly() {
        val display = resolveServiceUsageDisplay(
            uploadBytes = 1L * gib,
            downloadBytes = (1.5 * gib).toLong(),
            totalBytes = 50L * gib
        )
        assertTrue(display is ServiceUsageDisplay.Limited)
        val limited = display as ServiceUsageDisplay.Limited
        assertEquals("2.5/50 GB", limited.formattedRatio)
        assertEquals(0.05f, limited.progress, 0.001f)
    }

    @Test
    fun resolveServiceUsageDisplay_handlesZeroUsedMegabytesAndClampsOverQuota() {
        val zeroUsed = resolveServiceUsageDisplay(
            uploadBytes = 0L,
            downloadBytes = 0L,
            totalBytes = 50L * gib
        ) as ServiceUsageDisplay.Limited
        assertEquals("0/50 GB", zeroUsed.formattedRatio)
        assertEquals(0f, zeroUsed.progress, 0.0001f)

        val megabytes = resolveServiceUsageDisplay(
            uploadBytes = 100L * mib,
            downloadBytes = 150L * mib,
            totalBytes = 500L * mib
        ) as ServiceUsageDisplay.Limited
        assertEquals("250/500 MB", megabytes.formattedRatio)
        assertEquals(0.5f, megabytes.progress, 0.001f)

        val overQuota = resolveServiceUsageDisplay(
            uploadBytes = 30L * gib,
            downloadBytes = 30L * gib,
            totalBytes = 50L * gib
        ) as ServiceUsageDisplay.Limited
        assertEquals("60/50 GB", overQuota.formattedRatio)
        assertEquals(1f, overQuota.progress, 0.0001f)
    }

    @Test
    fun resolveServiceUsageDisplay_handlesUnlimitedUsedOnlyAndMissingHeadersWithoutFakeZeros() {
        val unlimitedWithUsage = resolveServiceUsageDisplay(
            uploadBytes = 512L * mib,
            downloadBytes = 2L * gib,
            totalBytes = 0L
        )
        assertEquals(ServiceUsageDisplay.Unlimited(formattedUsed = "2.5 GB"), unlimitedWithUsage)

        val unlimitedNoUsage = resolveServiceUsageDisplay(
            uploadBytes = null,
            downloadBytes = null,
            totalBytes = 0L
        )
        assertEquals(ServiceUsageDisplay.Unlimited(formattedUsed = null), unlimitedNoUsage)

        val usedOnlyNoTotal = resolveServiceUsageDisplay(
            uploadBytes = 0L,
            downloadBytes = (739.5 * gib).toLong(),
            totalBytes = null
        )
        assertEquals(ServiceUsageDisplay.UsedOnly(formattedUsed = "739.5 GB"), usedOnlyNoTotal)

        val missingHeader = resolveServiceUsageDisplay(
            uploadBytes = null,
            downloadBytes = null,
            totalBytes = null
        )
        assertEquals(ServiceUsageDisplay.Unavailable, missingHeader)
    }

    @Test
    fun resolveServiceExpiryDisplay_returnsRemainingDaysExpiredUnlimitedOrUnavailable() {
        val now = 1_750_000_000L
        val day = 86_400L

        assertEquals(
            ServiceExpiryDisplay.RemainingDays(18L),
            resolveServiceExpiryDisplay(expireEpochSeconds = now + 18L * day, nowEpochSeconds = now)
        )
        // Partial day (< 24h) rounds up to 1 day instead of showing 0 days
        assertEquals(
            ServiceExpiryDisplay.RemainingDays(1L),
            resolveServiceExpiryDisplay(expireEpochSeconds = now + 3_600L, nowEpochSeconds = now)
        )
        assertEquals(
            ServiceExpiryDisplay.Expired,
            resolveServiceExpiryDisplay(expireEpochSeconds = now, nowEpochSeconds = now)
        )
        assertEquals(
            ServiceExpiryDisplay.Expired,
            resolveServiceExpiryDisplay(expireEpochSeconds = now - 60L, nowEpochSeconds = now)
        )
        assertEquals(
            ServiceExpiryDisplay.Unlimited,
            resolveServiceExpiryDisplay(expireEpochSeconds = 0L, nowEpochSeconds = now)
        )
        assertEquals(
            ServiceExpiryDisplay.Unavailable,
            resolveServiceExpiryDisplay(expireEpochSeconds = null, nowEpochSeconds = now)
        )
    }

    @Test
    fun formatLtrIsolatedMetric_localizesDigitsConsistentlyAndWrapsWithLtrIsolates() {
        val fa = Locale.forLanguageTag("fa")
        assertEquals("\u20662.5/50 GB\u2069", formatLtrIsolatedMetric("2.5/50 GB", Locale.ENGLISH))
        assertEquals("\u2066۲.۵/۵۰ GB\u2069", formatLtrIsolatedMetric("2.5/50 GB", fa))
        assertEquals("\u2066۷۳۹.۵ GB / ∞\u2069", formatLtrIsolatedMetric("739.5 GB / ∞", fa))
    }

    @Test
    fun formatBidiIsolatedName_wrapsProviderNamesInFirstStrongIsolates() {
        assertEquals(
            "\u2068🇵🇱 | Poland X | ✨\u2069",
            formatBidiIsolatedName("🇵🇱 | Poland X | ✨")
        )
        assertEquals("", formatBidiIsolatedName(""))
    }

    @Test
    fun firstRunGuide_visibilityAndStepProgression() {
        assertTrue(shouldShowFirstRunGuide(guideDismissed = false))
        assertFalse(shouldShowFirstRunGuide(guideDismissed = true))

        assertEquals(0, resolveFirstRunActiveStep(hasServiceOrServers = false, hasSelectedServer = false))
        assertEquals(1, resolveFirstRunActiveStep(hasServiceOrServers = true, hasSelectedServer = false))
        assertEquals(2, resolveFirstRunActiveStep(hasServiceOrServers = true, hasSelectedServer = true))
    }

    @Test
    fun findSupersededSubscriptionIds_replacesOldSubscriptionsAndPreservesOnlyKeptOne() {
        val defaultGroup = SubscriptionCache(
            guid = "",
            subscription = SubscriptionItem(remarks = "Default", url = "")
        )
        val localEmptyUrl = SubscriptionCache(
            guid = "local-group",
            subscription = SubscriptionItem(remarks = "Local", url = "   ")
        )
        val subA = SubscriptionCache(
            guid = "sub-a",
            subscription = SubscriptionItem(remarks = "Alpha", url = "https://alpha.example/sub")
        )
        val subB = SubscriptionCache(
            guid = "sub-b",
            subscription = SubscriptionItem(remarks = "Beta", url = "https://beta.example/sub")
        )
        val subC = SubscriptionCache(
            guid = "sub-c",
            subscription = SubscriptionItem(remarks = "Gamma", url = "https://gamma.example/sub")
        )

        // Importing a brand-new subscription replaces all previous URL-backed subscriptions
        assertEquals(
            listOf("sub-a", "sub-b"),
            findSupersededSubscriptionIds(
                subscriptions = listOf(defaultGroup, localEmptyUrl, subA, subB, subC),
                keepSubscriptionId = "sub-c"
            )
        )

        // Refreshing the sole active subscription supersedes nothing
        assertEquals(
            emptyList<String>(),
            findSupersededSubscriptionIds(
                subscriptions = listOf(defaultGroup, subA),
                keepSubscriptionId = "sub-a"
            )
        )

        // Removing with keepSubscriptionId = null returns every URL-backed subscription
        assertEquals(
            listOf("sub-a", "sub-b"),
            findSupersededSubscriptionIds(
                subscriptions = listOf(defaultGroup, localEmptyUrl, subA, subB),
                keepSubscriptionId = null
            )
        )
    }

    @Test
    fun resolvePingColor_appliesUpdatedLatencyThresholds() {
        assertEquals(KumoColor.PingBad, KumoColor.resolvePingColor(-1L))
        assertEquals(KumoColor.PingGood, KumoColor.resolvePingColor(120L))
        assertEquals(KumoColor.PingGood, KumoColor.resolvePingColor(350L))
        assertEquals(KumoColor.PingMedium, KumoColor.resolvePingColor(351L))
        assertEquals(KumoColor.PingMedium, KumoColor.resolvePingColor(650L))
        assertEquals(KumoColor.PingBad, KumoColor.resolvePingColor(651L))
    }

    @Test
    fun shouldShowAddSubscriptionHoverHint_onlyWhenNoSubscriptionAndDrawerCollapsed() {
        assertTrue(shouldShowAddSubscriptionHoverHint(hasActiveSubscription = false, isDrawerExpanded = false))
        assertFalse(shouldShowAddSubscriptionHoverHint(hasActiveSubscription = true, isDrawerExpanded = false))
        assertFalse(shouldShowAddSubscriptionHoverHint(hasActiveSubscription = false, isDrawerExpanded = true))
        assertFalse(shouldShowAddSubscriptionHoverHint(hasActiveSubscription = true, isDrawerExpanded = true))
    }
}
