package com.v2ray.ang.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CoreNativeManagerTest {

    @Test
    fun measureOutboundDelayWith_returnsDelayOnSuccess() {
        var logged = false

        val delay = CoreNativeManager.measureOutboundDelayWith(
            config = "{\"outbounds\": []}",
            testUrl = "https://www.gstatic.com/generate_204",
            profileGuid = "srv-123",
            measure = { _, _ -> 148L },
            onFailure = { _, _ -> logged = true }
        )

        assertEquals(148L, delay)
        assertFalse(logged)
    }

    @Test
    fun measureOutboundDelayWith_skipsBlankConfigOrTestUrl() {
        var invoked = false
        var logged = false

        assertEquals(
            -1L,
            CoreNativeManager.measureOutboundDelayWith(
                config = "   ",
                testUrl = "https://www.gstatic.com/generate_204",
                profileGuid = "srv-blank-config",
                measure = { _, _ ->
                    invoked = true
                    10L
                },
                onFailure = { _, _ -> logged = true }
            )
        )
        assertEquals(
            -1L,
            CoreNativeManager.measureOutboundDelayWith(
                config = "{\"outbounds\": []}",
                testUrl = "",
                profileGuid = "srv-blank-url",
                measure = { _, _ ->
                    invoked = true
                    10L
                },
                onFailure = { _, _ -> logged = true }
            )
        )
        assertFalse(invoked)
        assertFalse(logged)
    }

    @Test
    fun measureOutboundDelayWith_returnsNegativeOneAndLogsNonSecretGuidOnProbeFailure() {
        val probeException = IllegalStateException(
            "Get \"https://www.gstatic.com/generate_204\": io: read/write on closed pipe"
        )
        val secretConfig = "{\"outbounds\":[{\"settings\":{\"vnext\":[{\"users\":[{\"id\":\"secret-uuid\"}]}]}}]}"
        var capturedMessage: String? = null
        var capturedError: Exception? = null

        val delay = CoreNativeManager.measureOutboundDelayWith(
            config = secretConfig,
            testUrl = "https://www.gstatic.com/generate_204",
            profileGuid = "profile-guid-42",
            measure = { _, _ -> throw probeException },
            onFailure = { message, error ->
                capturedMessage = message
                capturedError = error
            }
        )

        assertEquals(-1L, delay)
        assertSame(probeException, capturedError)
        assertTrue(capturedMessage?.contains("measureOutboundDelay") == true)
        assertTrue(capturedMessage?.contains("profile-guid-42") == true)
        assertFalse(capturedMessage?.contains("secret-uuid") == true)
    }
}
