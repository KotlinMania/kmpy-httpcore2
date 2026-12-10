package io.github.kotlinmania.httpcore2

import io.github.kotlinmania.httpcore2.kmasync.AsyncConnectionPool
import io.github.kotlinmania.httpcore2.kmbackends.AsyncMockBackend
import io.github.kotlinmania.httpcore2.kmbackends.MockBackend
import io.github.kotlinmania.httpcore2.kmsync.ConnectionPool
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class Httpcore2Test {
    @Test
    fun urlParsingAndOrigin() {
        val url = URL("https://example.com/v1/messages?limit=10")
        assertContentEquals("https".encodeToByteArray(), url.scheme)
        assertContentEquals("example.com".encodeToByteArray(), url.host)
        assertEquals(null, url.port)
        assertContentEquals("/v1/messages?limit=10".encodeToByteArray(), url.target)
        assertEquals(Origin("https".encodeToByteArray(), "example.com".encodeToByteArray(), 443), url.origin)
        assertEquals("https://example.com:443", url.origin.toString())
        assertContentEquals("https://example.com/v1/messages?limit=10".encodeToByteArray(), url.bytes())
    }

    @Test
    fun syncConnectionPoolHttp11RoundTrip() {
        val rawResponse =
            listOf(
                "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: 13\r\n\r\n".encodeToByteArray(),
                "Hello, world!".encodeToByteArray(),
            )
        val pool = ConnectionPool(networkBackend = MockBackend(rawResponse))
        val response = pool.request("GET", "http://example.com/hello")
        assertEquals(200, response.status)
        assertEquals("Hello, world!", response.content.decodeToString())
        pool.close()
    }

    @Test
    fun asyncConnectionPoolHttp11RoundTrip() =
        runTest {
            val rawResponse =
                listOf(
                    "HTTP/1.1 201 Created\r\nContent-Type: text/plain\r\nContent-Length: 11\r\n\r\n".encodeToByteArray(),
                    "async-teams".encodeToByteArray(),
                )
            val pool = AsyncConnectionPool(networkBackend = AsyncMockBackend(rawResponse))
            val response = pool.request("POST", "https://example.com/api", content = "payload".encodeToByteArray())
            assertEquals(201, response.status)
            assertEquals("async-teams", response.content.decodeToString())
            pool.aclose()
        }

    @Test
    fun unsupportedProtocolThrows() {
        val pool = ConnectionPool(networkBackend = MockBackend(emptyList()))
        assertFailsWith<UnsupportedProtocol> {
            pool.request("GET", "ftp://example.com/")
        }
        pool.close()
    }

    @Test
    fun defaultSslContextConstructs() {
        val ctx = defaultSslContext(kmTrustEnv = false)
        assertNotNull(ctx)
    }
}
