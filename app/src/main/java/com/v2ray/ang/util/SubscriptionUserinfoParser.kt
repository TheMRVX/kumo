package com.v2ray.ang.util

import java.util.Locale

/**
 * Parsed fields from the standard `Subscription-Userinfo` HTTP response header,
 * e.g. `upload=1234; download=5678; total=53687091200; expire=1760000000`.
 */
data class SubscriptionUserinfo(
    val uploadBytes: Long? = null,
    val downloadBytes: Long? = null,
    val totalBytes: Long? = null,
    val expireEpochSeconds: Long? = null
)

/**
 * Parses a `Subscription-Userinfo` HTTP response header value.
 *
 * Tolerates case-insensitive keys, arbitrary pair order, extra whitespace, and non-negative
 * integer or numeric values. Returns `null` if the header is null, blank, or contains none
 * of the recognized fields (`upload`, `download`, `total`, `expire`).
 */
object SubscriptionUserinfoParser {

    fun parse(headerValue: String?): SubscriptionUserinfo? {
        val raw = headerValue?.trim().orEmpty()
        if (raw.isEmpty()) return null

        var upload: Long? = null
        var download: Long? = null
        var total: Long? = null
        var expire: Long? = null

        raw.split(';').forEach { segment ->
            val trimmed = segment.trim()
            if (trimmed.isEmpty()) return@forEach
            val eqIndex = trimmed.indexOf('=')
            if (eqIndex <= 0 || eqIndex >= trimmed.lastIndex) return@forEach

            val key = trimmed.substring(0, eqIndex).trim().lowercase(Locale.ROOT)
            val valueStr = trimmed.substring(eqIndex + 1).trim()
            val parsedValue = parseNonNegativeLong(valueStr) ?: return@forEach

            when (key) {
                "upload" -> upload = parsedValue
                "download" -> download = parsedValue
                "total" -> total = parsedValue
                "expire" -> expire = parsedValue
            }
        }

        if (upload == null && download == null && total == null && expire == null) {
            return null
        }

        return SubscriptionUserinfo(
            uploadBytes = upload,
            downloadBytes = download,
            totalBytes = total,
            expireEpochSeconds = expire
        )
    }

    private fun parseNonNegativeLong(raw: String): Long? {
        if (raw.isEmpty()) return null
        val asLong = raw.toLongOrNull()
        if (asLong != null) {
            return asLong.takeIf { it >= 0L }
        }
        val asDouble = raw.toDoubleOrNull() ?: return null
        if (!asDouble.isFinite() || asDouble < 0.0 || asDouble > Long.MAX_VALUE.toDouble()) {
            return null
        }
        return asDouble.toLong()
    }
}
