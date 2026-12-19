package com.tomclaw.appsend.screen.installed

import com.tomclaw.appsend.util.NOT_INSTALLED
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.subjects.BehaviorSubject
import java.util.concurrent.TimeUnit

interface InstalledUpdatesProvider {

    fun getUpdatesCount(): Int

    fun observeUpdatesCount(): Observable<Int>

    fun setUpdates(
        updates: Map<String, Int>,
        showSystemApps: Boolean,
        markChecked: Boolean = true,
    )

    fun reconcile(
        installedVersionCode: (String) -> Int,
        skippedUpdates: Map<String, Int>,
        showSystemApps: Boolean,
    )

    fun isStale(showSystemApps: Boolean, ttlMs: Long = DEFAULT_UPDATES_TTL_MS): Boolean

}

class InstalledUpdatesProviderImpl(
    private val nowProvider: () -> Long = System::currentTimeMillis,
) : InstalledUpdatesProvider {

    private val lock = Any()
    private val countSubject = BehaviorSubject.createDefault(0)

    private var updates: Map<String, Int> = emptyMap()
    private var lastShowSystemApps: Boolean? = null
    private var lastCheckedAt: Long = 0L

    override fun getUpdatesCount(): Int = synchronized(lock) { updates.size }

    override fun observeUpdatesCount(): Observable<Int> = countSubject.distinctUntilChanged()

    override fun setUpdates(
        updates: Map<String, Int>,
        showSystemApps: Boolean,
        markChecked: Boolean,
    ) {
        val count: Int
        synchronized(lock) {
            this.updates = updates.toMap()
            lastShowSystemApps = showSystemApps
            if (markChecked) {
                lastCheckedAt = nowProvider()
            }
            count = this.updates.size
            countSubject.onNext(count)
        }
    }

    override fun reconcile(
        installedVersionCode: (String) -> Int,
        skippedUpdates: Map<String, Int>,
        showSystemApps: Boolean,
    ) {
        val snapshot: Map<String, Int>
        synchronized(lock) {
            if (lastCheckedAt == 0L || lastShowSystemApps != showSystemApps || updates.isEmpty()) {
                return
            }
            snapshot = updates
        }
        // Query PackageManager outside the lock so readers on the main thread never block.
        val remaining = snapshot.filter { (pkg, updateVerCode) ->
            val installed = installedVersionCode(pkg)
            installed != NOT_INSTALLED &&
                installed < updateVerCode &&
                !isUpdateSkipped(installed.toLong(), updateVerCode, skippedUpdates[pkg])
        }
        synchronized(lock) {
            // Only apply if no fresher full check replaced the snapshot while we were probing.
            if (updates === snapshot && remaining.size != snapshot.size) {
                updates = remaining
                countSubject.onNext(updates.size)
            }
        }
    }

    override fun isStale(showSystemApps: Boolean, ttlMs: Long): Boolean = synchronized(lock) {
        lastCheckedAt == 0L ||
            lastShowSystemApps != showSystemApps ||
            (nowProvider() - lastCheckedAt) >= ttlMs
    }

}

val DEFAULT_UPDATES_TTL_MS: Long = TimeUnit.MINUTES.toMillis(30)
