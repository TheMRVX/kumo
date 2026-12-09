package com.v2ray.ang.util

import com.v2ray.ang.dto.entities.SubscriptionItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SubscriptionUserinfoParserTest {

    @Test
    fun parse_standardHeader_extractsAllFourFields() {
        val header = "upload=1073741824; download=1610612736; total=53687091200; expire=1760000000"
        val parsed = SubscriptionUserinfoParser.parse(header)

        assertEquals(
            SubscriptionUserinfo(
                uploadBytes = 1_073_741_824L,
                downloadBytes = 1_610_612_736L,
                totalBytes = 53_687_091_200L,
                expireEpochSeconds = 1_760_000_000L
            ),
            parsed
        )
    }

    @Test
    fun parse_caseInsensitiveAndArbitraryOrderWithWhitespace() {
        val header = "  EXPIRE = 1800000000 ; Total=0; Download=2048; Upload=1024;  "
        val parsed = SubscriptionUserinfoParser.parse(header)

        assertEquals(
            SubscriptionUserinfo(
                uploadBytes = 1024L,
                downloadBytes = 2048L,
                totalBytes = 0L,
                expireEpochSeconds = 1_800_000_000L
            ),
            parsed
        )
    }

    @Test
    fun parse_handlesScientificNotationAndPartialFields() {
        val header = "download=2.5e9; total=5e10; unknown=999"
        val parsed = SubscriptionUserinfoParser.parse(header)

        assertEquals(
            SubscriptionUserinfo(
                uploadBytes = null,
                downloadBytes = 2_500_000_000L,
                totalBytes = 50_000_000_000L,
                expireEpochSeconds = null
            ),
            parsed
        )
    }

    @Test
    fun parse_rejectsNullBlankMalformedOrNegativeValues() {
        assertNull(SubscriptionUserinfoParser.parse(null))
        assertNull(SubscriptionUserinfoParser.parse("   "))
        assertNull(SubscriptionUserinfoParser.parse("foo=bar; baz=123"))
        assertNull(SubscriptionUserinfoParser.parse("upload=-50; total=abc; expire=-1"))
    }

    @Test
    fun legacySubscriptionItemJson_deserializesBackwardCompatiblyWithNullUsageFields() {
        // Preceding released SubscriptionItem JSON format without uploadBytes/downloadBytes/totalBytes/expireEpochSeconds
        val legacyJson = """
            {
              "remarks": "Main Plan",
              "url": "https://example.com/sub",
              "enabled": true,
              "addedTime": 1700000000000,
              "lastUpdated": 1700000100000,
              "autoUpdate": true
            }
        """.trimIndent()

        val decoded = requireNotNull(JsonUtil.fromJson(legacyJson, SubscriptionItem::class.java))
        assertNotNull(decoded)
        assertEquals("Main Plan", decoded.remarks)
        assertEquals("https://example.com/sub", decoded.url)
        assertNull(decoded.uploadBytes)
        assertNull(decoded.downloadBytes)
        assertNull(decoded.totalBytes)
        assertNull(decoded.expireEpochSeconds)
    }

    @Test
    fun subscriptionItem_roundTripsNewUsageAndExpiryFields() {
        val item = SubscriptionItem(
            remarks = "Pro",
            url = "https://example.com/pro",
            uploadBytes = 500_000_000L,
            downloadBytes = 2_000_000_000L,
            totalBytes = 53_687_091_200L,
            expireEpochSeconds = 1_790_000_000L
        )
        val encoded = JsonUtil.toJson(item)
        val decoded = requireNotNull(JsonUtil.fromJson(encoded, SubscriptionItem::class.java))

        assertEquals(500_000_000L, decoded.uploadBytes)
        assertEquals(2_000_000_000L, decoded.downloadBytes)
        assertEquals(53_687_091_200L, decoded.totalBytes)
        assertEquals(1_790_000_000L, decoded.expireEpochSeconds)
    }
}
