package com.tomclaw.appsend.core

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

interface HostProvider {

    fun getActiveHost(): String

    fun getBaseUrl(): String = "https://${getActiveHost()}"

    fun getKnownHosts(): List<String>

    fun isStoreHost(host: String?): Boolean

    fun setActiveHost(host: String)

    fun updateMirrors(mirrors: List<String>)

    fun rewriteUrl(url: String): String

}

interface HostStorage {

    fun getActiveHost(): String?

    fun setActiveHost(host: String)

    fun getMirrors(): List<String>

    fun setMirrors(mirrors: List<String>)

}

class SharedPreferencesHostStorage(context: Context) : HostStorage {

    private val preferences: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context)

    override fun getActiveHost(): String? = preferences.getString(PREF_ACTIVE_HOST, null)

    override fun setActiveHost(host: String) {
        preferences.edit().putString(PREF_ACTIVE_HOST, host).apply()
    }

    override fun getMirrors(): List<String> {
        val raw = preferences.getString(PREF_MIRROR_HOSTS, null) ?: return emptyList()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    }

    override fun setMirrors(mirrors: List<String>) {
        preferences.edit().putString(PREF_MIRROR_HOSTS, mirrors.joinToString(",")).apply()
    }

    companion object {
        private const val PREF_ACTIVE_HOST = "pref_active_store_host"
        private const val PREF_MIRROR_HOSTS = "pref_mirror_store_hosts"
    }

}

class HostProviderImpl(
    private val storage: HostStorage,
    private val builtinHosts: List<String> = BUILTIN_MIRRORS,
) : HostProvider {

    constructor(context: Context) : this(SharedPreferencesHostStorage(context))

    @Volatile
    private var knownHosts: List<String>

    @Volatile
    private var activeHost: String

    init {
        knownHosts = buildKnownHosts(storage.getMirrors())
        val saved = normalizeHost(storage.getActiveHost())
        activeHost = if (saved != null && saved in knownHosts) saved else PRIMARY_HOST
    }

    override fun getActiveHost(): String = activeHost

    override fun getKnownHosts(): List<String> = knownHosts

    override fun isStoreHost(host: String?): Boolean {
        val normalized = normalizeHost(host) ?: return false
        return normalized in knownHosts
    }

    @Synchronized
    override fun setActiveHost(host: String) {
        val normalized = normalizeHost(host) ?: return
        if (normalized !in knownHosts || normalized == activeHost) return
        activeHost = normalized
        storage.setActiveHost(normalized)
    }

    @Synchronized
    override fun updateMirrors(mirrors: List<String>) {
        val sanitized = mirrors.mapNotNull(::normalizeHost).distinct()
        val updated = buildKnownHosts(sanitized)
        if (updated == knownHosts) return
        knownHosts = updated
        storage.setMirrors(sanitized)
        if (activeHost !in knownHosts) {
            activeHost = PRIMARY_HOST
            storage.setActiveHost(activeHost)
        }
    }

    override fun rewriteUrl(url: String): String {
        val parsed = url.toHttpUrlOrNull() ?: return url
        val target = activeHost
        if (parsed.host.equals(target, ignoreCase = true)) return url
        if (!isStoreHost(parsed.host)) return url
        return parsed.newBuilder().host(target).build().toString()
    }

    private fun buildKnownHosts(dynamicMirrors: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        normalizeHost(PRIMARY_HOST)?.let(out::add)
        builtinHosts.mapNotNull(::normalizeHost).forEach(out::add)
        dynamicMirrors.mapNotNull(::normalizeHost).forEach(out::add)
        return out.toList()
    }

    companion object {
        private val HOST_PATTERN = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$")

        fun normalizeHost(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .substringBefore(':')
                .trimEnd('.')
                .lowercase()
            return if (HOST_PATTERN.matches(trimmed)) trimmed else null
        }
    }

}
