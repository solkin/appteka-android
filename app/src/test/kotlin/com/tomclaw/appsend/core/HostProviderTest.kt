package com.tomclaw.appsend.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostProviderTest {

    private class InMemoryHostStorage(
        private var active: String? = null,
        private var mirrors: List<String> = emptyList(),
    ) : HostStorage {
        override fun getActiveHost(): String? = active
        override fun setActiveHost(host: String) {
            active = host
        }

        override fun getMirrors(): List<String> = mirrors
        override fun setMirrors(mirrors: List<String>) {
            this.mirrors = mirrors
        }
    }

    @Test
    fun `defaults to primary host and loads persisted mirror`() {
        val storage = InMemoryHostStorage(
            active = "mirror.example",
            mirrors = listOf("mirror.example"),
        )
        val provider = HostProviderImpl(storage)

        assertEquals("mirror.example", provider.getActiveHost())
        assertEquals("https://mirror.example", provider.getBaseUrl())
        assertTrue(provider.isStoreHost("appteka.store"))
        assertTrue(provider.isStoreHost("appteka.org"))
        assertTrue(provider.isStoreHost("MIRROR.EXAMPLE"))
        assertFalse(provider.isStoreHost("cdn.mirror.example"))
        assertFalse(provider.isStoreHost("tomclaw.com"))
    }

    @Test
    fun `updateMirrors sanitizes input and drops active host if removed`() {
        val storage = InMemoryHostStorage()
        val provider = HostProviderImpl(storage, builtinHosts = listOf("appteka.store"))

        provider.updateMirrors(listOf("https://Mirror1.Example:443/path", "not a host", "mirror2.example"))
        assertEquals(listOf("appteka.store", "mirror1.example", "mirror2.example"), provider.getKnownHosts())

        provider.setActiveHost("mirror1.example")
        assertEquals("mirror1.example", provider.getActiveHost())

        // Removing mirror1 resets active host to primary.
        provider.updateMirrors(listOf("mirror2.example"))
        assertEquals("appteka.store", provider.getActiveHost())
        assertFalse(provider.isStoreHost("mirror1.example"))
    }

    @Test
    fun `rewriteUrl rewrites store hosts and leaves CDN and third-party untouched`() {
        val provider = HostProviderImpl(
            storage = InMemoryHostStorage(),
            builtinHosts = listOf("appteka.store", "mirror.example"),
        )
        provider.setActiveHost("mirror.example")

        assertEquals(
            "https://mirror.example/download/42/app.apk?e=1&s=abc",
            provider.rewriteUrl("https://appteka.store/download/42/app.apk?e=1&s=abc"),
        )
        assertEquals(
            "https://cdn.mirror.example/sha1/app.apk?e=1&s=abc",
            provider.rewriteUrl("https://cdn.mirror.example/sha1/app.apk?e=1&s=abc"),
        )
        assertEquals(
            "https://tomclaw.com/api/appteka/status.php",
            provider.rewriteUrl("https://tomclaw.com/api/appteka/status.php"),
        )
    }

}
