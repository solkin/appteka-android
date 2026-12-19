package com.tomclaw.appsend.screen.installed

import com.tomclaw.appsend.core.StoreApi
import com.tomclaw.appsend.screen.installed.api.CheckUpdatesRequest
import com.tomclaw.appsend.util.PackageObserver
import com.tomclaw.appsend.util.SchedulersFactory
import io.reactivex.rxjava3.core.Completable
import java.util.Locale

interface InstalledUpdatesInteractor {

    fun refreshIfNeeded(): Completable

}

class InstalledUpdatesInteractorImpl(
    private val api: StoreApi,
    private val locale: Locale,
    private val infoProvider: InstalledInfoProvider,
    private val preferencesProvider: InstalledPreferencesProvider,
    private val packageObserver: PackageObserver,
    private val updatesProvider: InstalledUpdatesProvider,
    private val schedulers: SchedulersFactory,
    private val ttlMs: Long = DEFAULT_UPDATES_TTL_MS,
) : InstalledUpdatesInteractor {

    override fun refreshIfNeeded(): Completable {
        return Completable.defer {
            val showSystemApps = preferencesProvider.isShowSystemApps()
            val skipped = preferencesProvider.getSkippedUpdates()
            updatesProvider.reconcile(
                installedVersionCode = packageObserver::pickInstalledVersionCode,
                skippedUpdates = skipped,
                showSystemApps = showSystemApps,
            )
            if (!updatesProvider.isStale(showSystemApps, ttlMs)) {
                return@defer Completable.complete()
            }
            val installed = infoProvider.getInstalledApps()
                .filter { app -> app.isUserApp || showSystemApps }
            if (installed.isEmpty()) {
                updatesProvider.setUpdates(emptyMap(), showSystemApps)
                return@defer Completable.complete()
            }
            val installedMap = installed.associate { it.packageName to it.verCode }
            val certsMap = installed
                .mapNotNull { app -> app.editionKey?.let { app.packageName to it } }
                .toMap()
            api.checkUpdates(
                CheckUpdatesRequest(
                    locale = locale.language,
                    apps = installedMap,
                    certs = certsMap,
                )
            ).doOnSuccess { response ->
                val currentSkipped = preferencesProvider.getSkippedUpdates()
                val activeUpdates = response.result.entries.orEmpty()
                    .mapNotNull { entry ->
                        val installedVer = installedMap[entry.packageName] ?: return@mapNotNull null
                        if (entry.verCode <= installedVer ||
                            isUpdateSkipped(installedVer, entry.verCode, currentSkipped[entry.packageName])
                        ) {
                            null
                        } else {
                            entry.packageName to entry.verCode
                        }
                    }
                    .toMap()
                updatesProvider.setUpdates(activeUpdates, showSystemApps)
            }.ignoreElement()
        }.subscribeOn(schedulers.io())
    }

}
