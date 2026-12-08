package com.v2ray.ang.core

import kotlinx.coroutines.CancellationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CoreServiceManagerDelayProbeTest {

    @Test
    fun measureDelayWithFallback_returnsPrimaryDelayWithoutCallingFallback() {
        val attemptedUrls = mutableListOf<String>()
        val failures = mutableListOf<String>()

        val outcome = measureDelayWithFallback(
            primaryUrl = "https://www.gstatic.com/generate_204",
            fallbackUrl = "https://www.google.com/generate_204",
            isCoreActive = { true },
            measure = { url ->
                attemptedUrls += url
                87L
            },
            onFailure = { attempt, _ -> failures += attempt }
        )

        assertEquals(DelayProbeOutcome(delayMillis = 87L, errorMessage = ""), outcome)
        assertEquals(listOf("https://www.gstatic.com/generate_204"), attemptedUrls)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun measureDelayWithFallback_fallsBackWhenPrimaryFailsAndCoreStaysActive() {
        val attemptedUrls = mutableListOf<String>()
        val failures = mutableListOf<String>()

        val outcome = measureDelayWithFallback(
            primaryUrl = "https://www.gstatic.com/generate_204",
            fallbackUrl = "https://www.google.com/generate_204",
            isCoreActive = { true },
            measure = { url ->
                attemptedUrls += url
                if (url.contains("gstatic")) {
                    throw IllegalStateException("Get \"https://www.gstatic.com/generate_204\": io: read/write on closed pipe")
                } else {
                    142L
                }
            },
            onFailure = { attempt, _ -> failures += attempt }
        )

        assertEquals(142L, outcome.delayMillis)
        assertEquals(
            listOf("https://www.gstatic.com/generate_204", "https://www.google.com/generate_204"),
            attemptedUrls
        )
        assertEquals(listOf("primary"), failures)
    }

    @Test
    fun measureDelayWithFallback_skipsFallbackWhenCoreStopsMidProbe() {
        var coreActive = true
        val attemptedUrls = mutableListOf<String>()
        val failures = mutableListOf<String>()

        val outcome = measureDelayWithFallback(
            primaryUrl = "https://www.gstatic.com/generate_204",
            fallbackUrl = "https://www.google.com/generate_204",
            isCoreActive = { coreActive },
            measure = { url ->
                attemptedUrls += url
                coreActive = false
                throw IllegalStateException("Get \"https://www.gstatic.com/generate_204\": io: read/write on closed pipe")
            },
            onFailure = { attempt, _ -> failures += attempt }
        )

        assertEquals(-1L, outcome.delayMillis)
        assertEquals(" io: read/write on closed pipe", outcome.errorMessage)
        assertEquals(listOf("https://www.gstatic.com/generate_204"), attemptedUrls)
        assertEquals(listOf("primary"), failures)
    }

    @Test
    fun measureDelayWithFallback_rethrowsCancellationException() {
        assertThrows(CancellationException::class.java) {
            measureDelayWithFallback(
                primaryUrl = "https://www.gstatic.com/generate_204",
                fallbackUrl = "https://www.google.com/generate_204",
                isCoreActive = { true },
                measure = { throw CancellationException("cancelled") },
                onFailure = { _, _ -> throw AssertionError("Cancellation must not be reported as failure") }
            )
        }
    }
}
