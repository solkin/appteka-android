package com.tomclaw.appsend.core

import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.BufferedSink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class HostFailoverInterceptorTest {

    private class FakeStorage : HostStorage {
        private var active: String? = null
        private var mirrors: List<String> = emptyList()
        override fun getActiveHost(): String? = active
        override fun setActiveHost(host: String) { active = host }
        override fun getMirrors(): List<String> = mirrors
        override fun setMirrors(mirrors: List<String>) { this.mirrors = mirrors }
    }

    private fun buildClient(
        provider: HostProvider,
        probeHost: (String) -> Boolean,
        nowMs: () -> Long = { 100_000L },
        networkHandler: (Request) -> Response,
    ): OkHttpClient {
        val pool = ConnectionPool()
        return OkHttpClient.Builder()
            .connectionPool(pool)
            .addInterceptor(HostFailoverInterceptor(provider, pool, probeHost, nowMs))
            .addInterceptor { chain -> networkHandler(chain.request()) }
            .build()
    }

    private fun okResponse(request: Request): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .body("ok".toResponseBody("text/plain".toMediaType()))
        .build()

    @Test
    fun `fails over to healthy mirror on network IOException and retries request`() {
        val provider = HostProviderImpl(FakeStorage(), listOf("appteka.store", "mirror.example"))
        val attemptedHosts = mutableListOf<String>()

        val client = buildClient(
            provider = provider,
            probeHost = { it == "mirror.example" },
            networkHandler = { req ->
                attemptedHosts += req.url.host
                if (req.url.host == "appteka.store") throw IOException("Connection reset by peer")
                okResponse(req)
            },
        )

        val resp = client.newCall(Request.Builder().url("https://appteka.store/api/1/app/list").build()).execute()
        assertEquals(200, resp.code)
        assertEquals(listOf("appteka.store", "mirror.example"), attemptedHosts)
        assertEquals("mirror.example", provider.getActiveHost())
    }

    @Test
    fun `leaves non-store hosts untouched even when active host is a mirror`() {
        val provider = HostProviderImpl(FakeStorage(), listOf("appteka.store", "mirror.example"))
        provider.setActiveHost("mirror.example")
        val seenHosts = mutableListOf<String>()

        val client = buildClient(
            provider = provider,
            probeHost = { false },
            networkHandler = { req ->
                seenHosts += req.url.host
                okResponse(req)
            },
        )

        val resp = client.newCall(Request.Builder().url("https://tomclaw.com/api/appteka/status.php").build()).execute()
        assertEquals(200, resp.code)
        assertEquals(listOf("tomclaw.com"), seenHosts)
    }

    @Test
    fun `applies probe cooldown when all mirrors are unreachable`() {
        val provider = HostProviderImpl(FakeStorage(), listOf("appteka.store", "mirror.example"))
        var now = 100_000L
        var probes = 0

        val client = buildClient(
            provider = provider,
            probeHost = {
                probes++
                false
            },
            nowMs = { now },
            networkHandler = { throw IOException("Offline") },
        )

        try {
            client.newCall(Request.Builder().url("https://appteka.store/api/1/app/list").build()).execute()
        } catch (_: IOException) {
        }
        assertEquals(1, probes)

        // Within 30s cooldown: no second probe.
        now += 5_000L
        try {
            client.newCall(Request.Builder().url("https://appteka.store/api/1/app/list").build()).execute()
        } catch (_: IOException) {
        }
        assertEquals(1, probes)

        // After cooldown: probes again.
        now += 35_000L
        try {
            client.newCall(Request.Builder().url("https://appteka.store/api/1/app/list").build()).execute()
        } catch (_: IOException) {
        }
        assertEquals(2, probes)

        // New mirror pushed dynamically via StandByApi bypasses cooldown immediately.
        now += 1_000L
        provider.updateMirrors(listOf("mirror.example", "mirror2.example"))
        try {
            client.newCall(Request.Builder().url("https://appteka.store/api/1/app/list").build()).execute()
        } catch (_: IOException) {
        }
        assertEquals(4, probes)
    }

    @Test
    fun `switches active host but does not replay one-shot request body`() {
        val provider = HostProviderImpl(FakeStorage(), listOf("appteka.store", "mirror.example"))
        val attemptedHosts = mutableListOf<String>()

        val client = buildClient(
            provider = provider,
            probeHost = { it == "mirror.example" },
            networkHandler = { req ->
                attemptedHosts += req.url.host
                if (req.url.host == "appteka.store") throw IOException("Reset")
                okResponse(req)
            },
        )

        val oneShotBody = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun isOneShot() = true
            override fun writeTo(sink: BufferedSink) {
                sink.writeUtf8("bytes")
            }
        }

        var threw = false
        try {
            client.newCall(
                Request.Builder().url("https://appteka.store/api/1/upload").post(oneShotBody).build()
            ).execute()
        } catch (_: IOException) {
            threw = true
        }
        assertTrue(threw)
        assertEquals(listOf("appteka.store"), attemptedHosts)
        assertEquals("mirror.example", provider.getActiveHost())
    }

}
