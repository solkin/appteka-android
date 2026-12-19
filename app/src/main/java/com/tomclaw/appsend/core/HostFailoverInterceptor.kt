package com.tomclaw.appsend.core

import com.tomclaw.appsend.util.logDebug
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Routes store requests to [HostProvider.getActiveHost] and automatically
 * fails over to another known mirror when the active host fails at the network
 * layer (DNS/TLS reset/timeout — typical of GFW domain blocks).
 *
 * Non-store hosts (e.g. tomclaw.com, CDN hosts, third-party URLs) pass through
 * untouched. Concurrent failures coalesce onto a single /livez probe with a
 * short cooldown so an offline device does not hammer mirrors on every retry.
 */
class HostFailoverInterceptor(
    private val hostProvider: HostProvider,
    private val connectionPool: ConnectionPool,
    private val probeHost: (String) -> Boolean,
    private val nowMs: () -> Long = System::currentTimeMillis,
    private val probeCooldownMs: Long = DEFAULT_PROBE_COOLDOWN_MS,
) : Interceptor {

    constructor(
        hostProvider: HostProvider,
        connectionPool: ConnectionPool,
        proxyConfigProvider: ProxyConfigProvider,
    ) : this(
        hostProvider = hostProvider,
        connectionPool = connectionPool,
        probeHost = createLivezProber(proxyConfigProvider),
    )

    private val failoverLock = Any()

    @Volatile
    private var lastFailedProbeAt: Long = 0L

    @Volatile
    private var lastFailedCandidates: List<String> = emptyList()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (!hostProvider.isStoreHost(original.url.host)) {
            return chain.proceed(original)
        }

        val currentHost = hostProvider.getActiveHost()
        val rewritten = rewriteHost(original, currentHost)

        try {
            return chain.proceed(rewritten)
        } catch (ex: IOException) {
            val nextHost = tryFailover(failedHost = currentHost) ?: throw ex
            val body = original.body
            if (body != null && body.isOneShot()) {
                // Switch is already persisted for subsequent calls; do not
                // consume a one-shot stream twice.
                throw ex
            }
            return chain.proceed(rewriteHost(original, nextHost))
        }
    }

    private fun tryFailover(failedHost: String): String? {
        val candidates = hostProvider.getKnownHosts().filter { !it.equals(failedHost, ignoreCase = true) }
        if (candidates.isEmpty()) return null

        synchronized(failoverLock) {
            // Another concurrent request may already have switched away.
            val active = hostProvider.getActiveHost()
            if (!active.equals(failedHost, ignoreCase = true)) {
                return active
            }
            val now = nowMs()
            if (candidates == lastFailedCandidates && now - lastFailedProbeAt < probeCooldownMs) {
                return null
            }
            for (candidate in candidates) {
                logDebug("[HostFailover] Probing mirror $candidate after $failedHost failed")
                if (probeHost(candidate)) {
                    logDebug("[HostFailover] Switching active host: $failedHost -> $candidate")
                    hostProvider.setActiveHost(candidate)
                    connectionPool.evictAll()
                    lastFailedCandidates = emptyList()
                    return candidate
                }
            }
            lastFailedCandidates = candidates
            lastFailedProbeAt = nowMs()
            return null
        }
    }

    private fun rewriteHost(request: Request, host: String): Request {
        if (request.url.host.equals(host, ignoreCase = true)) {
            return request
        }
        val newUrl = request.url.newBuilder().host(host).build()
        return request.newBuilder().url(newUrl).build()
    }

    companion object {
        private const val DEFAULT_PROBE_COOLDOWN_MS = 30_000L
        private const val PROBE_TIMEOUT_SECONDS = 5L

        private fun createLivezProber(proxyConfigProvider: ProxyConfigProvider): (String) -> Boolean {
            val probeClient = OkHttpClient.Builder()
                .proxySelector(DynamicProxySelector(proxyConfigProvider))
                .connectTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .followRedirects(false)
                .build()
            return { host ->
                val req = Request.Builder()
                    .url("https://$host/livez")
                    .get()
                    .build()
                try {
                    probeClient.newCall(req).execute().use { resp -> resp.isSuccessful }
                } catch (_: Throwable) {
                    false
                }
            }
        }
    }

}
