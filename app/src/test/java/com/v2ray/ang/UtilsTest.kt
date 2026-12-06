package com.v2ray.ang

import android.util.Base64
import android.util.Log
import com.v2ray.ang.util.Utils
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.mockStatic
import java.util.Base64 as JavaBase64

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class UtilsTest {

    @Test
    fun test_parseInt() {
        assertEquals(Utils.parseInt("1234"), 1234)
    }

    @Test
    fun test_isIpAddress() {
        assertFalse(Utils.isIpAddress("114.113.112.266"))
        assertFalse(Utils.isIpAddress("666.666.666.666"))
        assertFalse(Utils.isIpAddress("256.0.0.0"))
        assertFalse(Utils.isIpAddress("::ffff:127.0.0.0.1"))
        assertFalse(Utils.isIpAddress("baidu.com"))
        assertFalse(Utils.isIpAddress(""))

        assertTrue(Utils.isIpAddress("127.0.0.1"))
        assertTrue(Utils.isIpAddress("127.0.0.1:80"))
        assertTrue(Utils.isIpAddress("0.0.0.0/0"))
        assertTrue(Utils.isIpAddress("::1"))
        assertTrue(Utils.isIpAddress("[::1]:80"))
        assertTrue(Utils.isIpAddress("2605:2700:0:3::4713:93e3"))
        assertTrue(Utils.isIpAddress("[2605:2700:0:3::4713:93e3]:80"))
        assertTrue(Utils.isIpAddress("::ffff:192.168.173.22"))
        assertTrue(Utils.isIpAddress("[::ffff:192.168.173.22]:80"))
        assertTrue(Utils.isIpAddress("1::"))
        assertTrue(Utils.isIpAddress("::"))
        assertTrue(Utils.isIpAddress("::/0"))
        assertTrue(Utils.isIpAddress("10.24.56.0/24"))
        assertTrue(Utils.isIpAddress("2001:4321::1"))
        assertTrue(Utils.isIpAddress("240e:1234:abcd:12::6666"))
        assertTrue(Utils.isIpAddress("240e:1234:abcd:12::/64"))
    }

    @Test
    fun test_IsIpInCidr() {
        assertTrue(Utils.isIpInCidr("192.168.1.1", "192.168.1.0/24"))
        assertTrue(Utils.isIpInCidr("192.168.1.254", "192.168.1.0/24"))
        assertFalse(Utils.isIpInCidr("192.168.2.1", "192.168.1.0/24"))

        assertTrue(Utils.isIpInCidr("10.0.0.0", "10.0.0.0/8"))
        assertTrue(Utils.isIpInCidr("10.255.255.255", "10.0.0.0/8"))
        assertFalse(Utils.isIpInCidr("11.0.0.0", "10.0.0.0/8"))

        assertFalse(Utils.isIpInCidr("invalid-ip", "192.168.1.0/24"))
        assertFalse(Utils.isIpInCidr("192.168.1.1", "invalid-cidr"))
    }

    @Test
    fun test_decode_skipsNonBase64InputsWithoutCallingBase64OrLoggingError() {
        mockStatic(Log::class.java, Mockito.RETURNS_DEFAULTS).use { mockLog ->
            mockStatic(Base64::class.java).use { mockBase64 ->
                val nonBase64Inputs = listOf(
                    null,
                    "",
                    "   ",
                    "a",
                    "====",
                    "A==",
                    "hello", // length % 4 == 1
                    "https://noah.mrvx.ir:2095/v1/yhn",
                    "vless://11111111-2222-3333-4444-555555555555@edge1.example.ir:443#KUMO",
                    "{\"outbounds\": []}",
                    "<!DOCTYPE html><html><body>KUMO</body></html>",
                    "ab+c_d==", // mixed standard and URL-safe alphabet
                    "YW=Jj" // padding in the middle
                )

                for (input in nonBase64Inputs) {
                    assertEquals("", Utils.decode(input), "Expected empty decode for: $input")
                }

                mockBase64.verifyNoInteractions()
                mockLog.verifyNoInteractions()
            }
        }
    }

    @Test
    fun test_decode_decodesStandardUrlSafeMultilineBomAndOverPaddedBase64() {
        mockStatic(Log::class.java, Mockito.RETURNS_DEFAULTS).use { mockLog ->
            mockStatic(Base64::class.java).use { mockBase64 ->
                mockBase64.`when`<ByteArray> {
                    Base64.decode(Mockito.anyString(), Mockito.anyInt())
                }.thenAnswer { invocation ->
                    val input = invocation.arguments[0] as String
                    val flags = invocation.arguments[1] as Int
                    val decoder = if ((flags and Base64.URL_SAFE) != 0) {
                        JavaBase64.getUrlDecoder()
                    } else {
                        JavaBase64.getDecoder()
                    }
                    decoder.decode(input)
                }

                val payload = "vless://user@example.com:443?type=tcp#KUMO?>>"
                val stdEncoded = JavaBase64.getEncoder().encodeToString(payload.toByteArray(Charsets.UTF_8))
                val urlSafeEncoded = JavaBase64.getUrlEncoder().withoutPadding()
                    .encodeToString(payload.toByteArray(Charsets.UTF_8))
                val multilineWithBom = "\uFEFF" + stdEncoded.chunked(12).joinToString("\r\n") + "\n"
                val overPadded = "YWJj=="
                val paddedWithNewline = "YWI=\n"

                assertEquals(payload, Utils.decode(stdEncoded))
                assertEquals(payload, Utils.decode(urlSafeEncoded))
                assertEquals(payload, Utils.decode(multilineWithBom))
                assertEquals("abc", Utils.decode(overPadded))
                assertEquals("ab", Utils.decode(paddedWithNewline))

                mockLog.verifyNoInteractions()
            }
        }
    }

}