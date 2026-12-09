package com.v2ray.ang.ui.kumo.components

import com.v2ray.ang.ui.kumo.theme.localizeDigitsForLocale
import com.v2ray.ang.ui.main.ActiveSubscriptionUiModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private const val BYTES_PER_KB = 1024.0
private const val BYTES_PER_MB = 1024.0 * 1024.0
private const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0
private const val BYTES_PER_TB = 1024.0 * 1024.0 * 1024.0 * 1024.0
private const val SECONDS_PER_DAY = 86_400L

/** Minimal data-usage representation derived from `Subscription-Userinfo`. */
internal sealed interface ServiceUsageDisplay {
    /** Subscription does not expose traffic quota or usage headers. */
    data object Unavailable : ServiceUsageDisplay

    /** Plan has no traffic cap (`total == 0`). [formattedUsed] is present when usage bytes > 0. */
    data class Unlimited(val formattedUsed: String?) : ServiceUsageDisplay

    /** Plan omitted `total` but reported consumed traffic bytes. */
    data class UsedOnly(val formattedUsed: String) : ServiceUsageDisplay

    /** Capped plan (`total > 0`), e.g. `2.5/50 GB` with normalized [progress] in `0f..1f`. */
    data class Limited(
        val usedBytes: Long,
        val totalBytes: Long,
        val formattedRatio: String,
        val progress: Float
    ) : ServiceUsageDisplay
}

/** Minimal expiry representation derived from `Subscription-Userinfo` (`expire` epoch seconds). */
internal sealed interface ServiceExpiryDisplay {
    /** Subscription does not expose an expiry timestamp. */
    data object Unavailable : ServiceExpiryDisplay

    /** Plan has no expiry (`expire == 0`). */
    data object Unlimited : ServiceExpiryDisplay

    /** Plan expiry timestamp is at or before the current time. */
    data object Expired : ServiceExpiryDisplay

    /** Positive remaining full/partial days (rounded up so <24h still reads as 1 day). */
    data class RemainingDays(val days: Long) : ServiceExpiryDisplay
}

internal fun resolveServiceUsageDisplay(
    subscription: ActiveSubscriptionUiModel
): ServiceUsageDisplay = resolveServiceUsageDisplay(
    uploadBytes = subscription.uploadBytes,
    downloadBytes = subscription.downloadBytes,
    totalBytes = subscription.totalBytes
)

internal fun resolveServiceUsageDisplay(
    uploadBytes: Long?,
    downloadBytes: Long?,
    totalBytes: Long?
): ServiceUsageDisplay {
    val hasUsedBytes = uploadBytes != null || downloadBytes != null
    val usedBytes = ((uploadBytes ?: 0L).coerceAtLeast(0L) +
        (downloadBytes ?: 0L).coerceAtLeast(0L)).coerceAtLeast(0L)

    if (totalBytes == null) {
        return if (hasUsedBytes && usedBytes > 0L) {
            ServiceUsageDisplay.UsedOnly(formatSingleTrafficAmount(usedBytes))
        } else {
            ServiceUsageDisplay.Unavailable
        }
    }

    if (totalBytes <= 0L) {
        val usedFormatted = if (hasUsedBytes && usedBytes > 0L) {
            formatSingleTrafficAmount(usedBytes)
        } else {
            null
        }
        return ServiceUsageDisplay.Unlimited(formattedUsed = usedFormatted)
    }

    val (divisor, unit) = selectTrafficUnit(maxOf(usedBytes, totalBytes))
    val usedText = formatCompactTrafficNumber(usedBytes / divisor)
    val totalText = formatCompactTrafficNumber(totalBytes / divisor)
    val progress = (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)

    return ServiceUsageDisplay.Limited(
        usedBytes = usedBytes,
        totalBytes = totalBytes,
        formattedRatio = "$usedText/$totalText $unit",
        progress = progress
    )
}

internal fun resolveServiceExpiryDisplay(
    expireEpochSeconds: Long?,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
): ServiceExpiryDisplay {
    if (expireEpochSeconds == null) return ServiceExpiryDisplay.Unavailable
    if (expireEpochSeconds <= 0L) return ServiceExpiryDisplay.Unlimited
    if (expireEpochSeconds <= nowEpochSeconds) return ServiceExpiryDisplay.Expired

    val remainingSeconds = expireEpochSeconds - nowEpochSeconds
    val days = ((remainingSeconds + SECONDS_PER_DAY - 1L) / SECONDS_PER_DAY).coerceAtLeast(1L)
    return ServiceExpiryDisplay.RemainingDays(days)
}

/**
 * Wraps an LTR numeric metric (e.g. `2.5/50 GB`, `739.5 GB / ∞`, `42 ms`) in Unicode
 * Left-to-Right Isolate markers (`LRI`..`PDI`) so Persian/RTL layouts keep the numerator,
 * slash, denominator, and unit in natural order, while localizing digits consistently.
 */
internal fun formatLtrIsolatedMetric(metric: String, locale: Locale = Locale.ENGLISH): String {
    val localized = localizeDigitsForLocale(metric, locale)
    return "\u2066$localized\u2069"
}

/**
 * Wraps provider-supplied server or group names in Unicode First-Strong Isolate (`FSI`..`PDI`)
 * so mixed flag/emoji/pipe/Latin names (e.g. `🇵🇱 | Poland X | ✨`) keep their exact segment
 * order in Persian RTL layouts while pure Persian names still flow naturally RTL.
 */
internal fun formatBidiIsolatedName(name: String): String {
    if (name.isEmpty()) return name
    return "\u2068$name\u2069"
}

private fun formatSingleTrafficAmount(bytes: Long): String {
    val (divisor, unit) = selectTrafficUnit(bytes)
    return "${formatCompactTrafficNumber(bytes / divisor)} $unit"
}

private fun selectTrafficUnit(referenceBytes: Long): Pair<Double, String> = when {
    referenceBytes >= BYTES_PER_TB -> BYTES_PER_TB to "TB"
    referenceBytes >= BYTES_PER_GB -> BYTES_PER_GB to "GB"
    referenceBytes >= BYTES_PER_MB -> BYTES_PER_MB to "MB"
    else -> BYTES_PER_KB to "KB"
}

private fun formatCompactTrafficNumber(value: Double): String {
    if (value <= 0.0) return "0"
    val roundedTenth = (value * 10.0).roundToLong() / 10.0
    val nearestInt = roundedTenth.roundToLong()
    return if (roundedTenth >= 1000.0 || abs(roundedTenth - nearestInt.toDouble()) < 0.05) {
        nearestInt.toString()
    } else {
        String.format(Locale.US, "%.1f", roundedTenth)
    }
}
