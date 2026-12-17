package com.example

import com.example.util.UrlShortener
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UrlShortenerTest {

    private val sampleUrl = "https://usuario.github.io/SuiteAtelier/?t=AbCdEfGhIjKlMnOpQrStUvWxYz12"

    @Test
    fun devuelveEnlaceCortoDesdeProveedorPrincipal() = runTest {
        val result = UrlShortener.acortarUrl(sampleUrl) { endpoint ->
            assertTrue(endpoint.startsWith("https://is.gd/create.php"))
            200 to "https://is.gd/abc123\n"
        }
        assertTrue(result.isSuccess)
        assertEquals("https://is.gd/abc123", result.getOrNull())
    }

    @Test
    fun usaProveedorRespaldoSiPrincipalFallaOEsInvalido() = runTest {
        var calls = 0
        val result = UrlShortener.acortarUrl(sampleUrl) { endpoint ->
            calls++
            when {
                endpoint.contains("is.gd") -> 503 to "<html>Service Unavailable</html>"
                endpoint.contains("v.gd") -> throw IOException("timeout")
                endpoint.contains("tinyurl.com") -> 200 to "http://tinyurl.com/suite123"
                else -> 500 to ""
            }
        }
        assertEquals(3, calls)
        assertTrue(result.isSuccess)
        assertEquals("https://tinyurl.com/suite123", result.getOrNull())
    }

    @Test
    fun rechazaRespuestasInvalidasYUrlsNoHttps() = runTest {
        val badScheme = UrlShortener.acortarUrl("http://example.com/?t=123") {
            200 to "https://is.gd/abc"
        }
        assertTrue(badScheme.isFailure)

        val invalidHost = UrlShortener.acortarUrl(sampleUrl) {
            200 to "https://evil.example.com/phish"
        }
        assertTrue(invalidHost.isFailure)

        val htmlError = UrlShortener.acortarUrl(sampleUrl) {
            200 to "Error: invalid url"
        }
        assertTrue(htmlError.isFailure)
    }
}
