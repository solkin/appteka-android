package com.tomclaw.appsend.screen.installed

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.tomclaw.appsend.core.StoreApi
import com.tomclaw.appsend.dto.StoreResponse
import com.tomclaw.appsend.screen.installed.api.CheckUpdatesRequest
import com.tomclaw.appsend.screen.installed.api.CheckUpdatesResponse
import com.tomclaw.appsend.screen.installed.api.UpdateEntity
import com.tomclaw.appsend.util.NOT_INSTALLED
import com.tomclaw.appsend.util.PackageObserver
import com.tomclaw.appsend.util.SchedulersFactory
import io.reactivex.rxjava3.core.Scheduler
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.TestScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.lang.reflect.Proxy
import java.util.Locale

class InstalledUpdatesTest {

    private val io = TestScheduler()
    private val main = TestScheduler()
    private val schedulers = object : SchedulersFactory {
        override fun io(): Scheduler = io
        override fun mainThread(): Scheduler = main
    }

    @Test
    fun `isUpdateSkipped suppresses matching or older versions while installed is older`() {
        assertTrue(isUpdateSkipped(installedVerCode = 1, updateVerCode = 2, skippedVerCode = 2))
        assertTrue(isUpdateSkipped(installedVerCode = 1, updateVerCode = 2, skippedVerCode = 3))
        assertFalse(isUpdateSkipped(installedVerCode = 1, updateVerCode = 3, skippedVerCode = 2))
        assertFalse(isUpdateSkipped(installedVerCode = 2, updateVerCode = 2, skippedVerCode = 2))
        assertFalse(isUpdateSkipped(installedVerCode = 1, updateVerCode = 2, skippedVerCode = null))
    }

    @Test
    fun `isSkipStale clears when installed catches up or newer build arrives`() {
        assertFalse(isSkipStale(installedVerCode = 1, updateVerCode = 2, skippedVerCode = 2))
        assertTrue(isSkipStale(installedVerCode = 2, updateVerCode = 2, skippedVerCode = 2))
        assertTrue(isSkipStale(installedVerCode = 1, updateVerCode = 3, skippedVerCode = 2))
        assertFalse(isSkipStale(installedVerCode = 1, updateVerCode = null, skippedVerCode = 2))
        assertFalse(isSkipStale(installedVerCode = 1, updateVerCode = 2, skippedVerCode = null))
    }

    @Test
    fun `refreshIfNeeded fetches updates once within ttl, filters skipped and system apps, and reconciles locally`() {
        var now = 1_000L
        val ttl = 60_000L
        val provider = InstalledUpdatesProviderImpl(nowProvider = { now })
        val observed = mutableListOf<Int>()
        val disposable = provider.observeUpdatesCount().subscribe { observed += it }

        var showSystemApps = false
        val skipped = mutableMapOf("com.skipped" to 2)
        val installedVersions = mutableMapOf(
            "com.a" to 1,
            "com.b" to 1,
            "com.skipped" to 1,
            "com.sys" to 1,
        )
        val apiRequests = mutableListOf<Set<String>>()
        val api = object : StoreApi by unusedApi() {
            override fun checkUpdates(request: CheckUpdatesRequest): Single<StoreResponse<CheckUpdatesResponse>> {
                val requestedApps = JsonParser.parseString(Gson().toJson(request))
                    .asJsonObject.getAsJsonObject("apps").keySet()
                apiRequests += requestedApps
                val entries = requestedApps.map { pkg -> updateEntity(pkg, verCode = 2) }
                return Single.just(
                    StoreResponse(
                        status = 200,
                        result = CheckUpdatesResponse(entries = entries, otherEditions = emptyList()),
                        description = "",
                    )
                )
            }
        }
        val infoProvider = object : InstalledInfoProvider by unusedInfo() {
            override fun getInstalledApps(): List<InstalledAppEntity> = listOf(
                appEntity("com.a", installedVersions.getValue("com.a").toLong(), isUserApp = true),
                appEntity("com.b", installedVersions.getValue("com.b").toLong(), isUserApp = true),
                appEntity("com.skipped", installedVersions.getValue("com.skipped").toLong(), isUserApp = true),
                appEntity("com.sys", installedVersions.getValue("com.sys").toLong(), isUserApp = false),
            )
        }
        val prefs = object : InstalledPreferencesProvider by unusedPrefs() {
            override fun isShowSystemApps(): Boolean = showSystemApps
            override fun getSkippedUpdates(): Map<String, Int> = skipped.toMap()
        }
        val packageObserver = object : PackageObserver by unusedObserver() {
            override fun pickInstalledVersionCode(packageName: String): Int =
                installedVersions[packageName] ?: NOT_INSTALLED
        }

        val interactor = InstalledUpdatesInteractorImpl(
            api = api,
            locale = Locale.US,
            infoProvider = infoProvider,
            preferencesProvider = prefs,
            packageObserver = packageObserver,
            updatesProvider = provider,
            schedulers = schedulers,
            ttlMs = ttl,
        )

        // Initial check: com.a and com.b have updates; com.skipped is skipped; com.sys is excluded.
        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertComplete()
        assertEquals(1, apiRequests.size)
        assertEquals(setOf("com.a", "com.b", "com.skipped"), apiRequests.single())
        assertEquals(2, provider.getUpdatesCount())
        assertEquals(listOf(0, 2), observed)

        // App com.a was updated externally (e.g. from DetailsActivity) within TTL:
        // reconcile drops it without hitting the network.
        now += 10_000L
        installedVersions["com.a"] = 2
        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertComplete()
        assertEquals(1, apiRequests.size)
        assertEquals(1, provider.getUpdatesCount())
        assertEquals(listOf(0, 2, 1), observed)

        // App com.b was uninstalled within TTL: reconcile drops it to 0 without network.
        installedVersions.remove("com.b")
        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertComplete()
        assertEquals(1, apiRequests.size)
        assertEquals(0, provider.getUpdatesCount())
        assertEquals(listOf(0, 2, 1, 0), observed)

        // Toggling showSystemApps invalidates the cache immediately.
        showSystemApps = true
        installedVersions["com.b"] = 1
        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertComplete()
        assertEquals(2, apiRequests.size)
        assertTrue(apiRequests.last().contains("com.sys"))
        // com.b (v1 -> v2) and com.sys (v1 -> v2) count; com.a is already v2, com.skipped is skipped.
        assertEquals(2, provider.getUpdatesCount())

        // After TTL expires, check hits the network again.
        now += ttl
        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertComplete()
        assertEquals(3, apiRequests.size)

        disposable.dispose()
    }

    @Test
    fun `network failure leaves provider stale so the next resume retries`() {
        val provider = InstalledUpdatesProviderImpl(nowProvider = { 1_000L })
        var attempts = 0
        val api = object : StoreApi by unusedApi() {
            override fun checkUpdates(request: CheckUpdatesRequest): Single<StoreResponse<CheckUpdatesResponse>> {
                attempts++
                return if (attempts == 1) {
                    Single.error(IOException("offline"))
                } else {
                    Single.just(
                        StoreResponse(
                            status = 200,
                            result = CheckUpdatesResponse(
                                entries = listOf(updateEntity("com.a", verCode = 2)),
                                otherEditions = emptyList(),
                            ),
                            description = "",
                        )
                    )
                }
            }
        }
        val infoProvider = object : InstalledInfoProvider by unusedInfo() {
            override fun getInstalledApps(): List<InstalledAppEntity> =
                listOf(appEntity("com.a", verCode = 1, isUserApp = true))
        }
        val prefs = object : InstalledPreferencesProvider by unusedPrefs() {
            override fun isShowSystemApps(): Boolean = false
            override fun getSkippedUpdates(): Map<String, Int> = emptyMap()
        }
        val packageObserver = object : PackageObserver by unusedObserver() {
            override fun pickInstalledVersionCode(packageName: String): Int = 1
        }
        val interactor = InstalledUpdatesInteractorImpl(
            api = api,
            locale = Locale.US,
            infoProvider = infoProvider,
            preferencesProvider = prefs,
            packageObserver = packageObserver,
            updatesProvider = provider,
            schedulers = schedulers,
        )

        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertError(IOException::class.java)
        assertTrue(provider.isStale(showSystemApps = false))
        assertEquals(0, provider.getUpdatesCount())

        interactor.refreshIfNeeded().test().also { io.triggerActions() }.assertComplete()
        assertFalse(provider.isStale(showSystemApps = false))
        assertEquals(1, provider.getUpdatesCount())
    }

    private fun appEntity(packageName: String, verCode: Long, isUserApp: Boolean) = InstalledAppEntity(
        packageName = packageName,
        label = packageName,
        icon = null,
        verName = verCode.toString(),
        verCode = verCode,
        firstInstallTime = 0,
        lastUpdateTime = 0,
        size = 1,
        path = null,
        isUserApp = isUserApp,
        editionKey = null,
    )

    private fun updateEntity(packageName: String, verCode: Int) = UpdateEntity(
        appId = packageName,
        size = 1,
        time = 0,
        title = packageName,
        packageName = packageName,
        verName = verCode.toString(),
        verCode = verCode,
        downloads = 0,
        publishTime = null,
        userId = null,
        icon = null,
    )

}

private fun unusedApi(): StoreApi = unusedProxy()
private fun unusedInfo(): InstalledInfoProvider = unusedProxy()
private fun unusedPrefs(): InstalledPreferencesProvider = unusedProxy()
private fun unusedObserver(): PackageObserver = unusedProxy()

private inline fun <reified T : Any> unusedProxy(): T = requireNotNull(
    T::class.java.cast(
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Unexpected ${T::class.java.simpleName}.${method.name}")
        }
    )
)
