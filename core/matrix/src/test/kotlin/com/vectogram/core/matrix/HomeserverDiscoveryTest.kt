package com.vectogram.core.matrix

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HomeserverDiscoveryTest {

    private lateinit var server: MockWebServer
    private lateinit var discovery: HomeserverDiscovery

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        discovery = HomeserverDiscovery(OkHttpClient())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun discover_resolvesDelegatedBaseUrlFromWellKnown() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"m.homeserver":{"base_url":"https://synapse.vectogram.chat/"}}"""),
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val result = discovery.discover(baseUrl)

        assertTrue(result.isSuccess)
        assertEquals("https://synapse.vectogram.chat", result.getOrThrow())

        val recorded = server.takeRequest()
        assertEquals("/.well-known/matrix/client", recorded.path)
    }

    @Test
    fun discover_fallsBackToCandidateWhenWellKnownReturns404() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))

        val baseUrl = server.url("/").toString().trimEnd('/')
        val result = discovery.discover(baseUrl)

        assertTrue(result.isSuccess)
        assertEquals(baseUrl, result.getOrThrow())
    }

    @Test
    fun discover_fallsBackToCandidateWhenWellKnownIsInvalidJson() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("not-json-at-all"),
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val result = discovery.discover(baseUrl)

        assertTrue(result.isSuccess)
        assertEquals(baseUrl, result.getOrThrow())
    }

    @Test
    fun parseCandidateBaseUrl_handlesMatrixUserIdAndBareDomains() {
        assertEquals(
            "https://matrix.org",
            HomeserverDiscovery.parseCandidateBaseUrl("@alice:matrix.org"),
        )
        assertEquals(
            "https://chat.example.com",
            HomeserverDiscovery.parseCandidateBaseUrl("chat.example.com/"),
        )
        assertEquals(
            "http://localhost:8008",
            HomeserverDiscovery.parseCandidateBaseUrl("http://localhost:8008/.well-known/matrix/client"),
        )
    }
}
