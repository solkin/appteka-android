package com.tomclaw.appsend.screen.uploads

import com.tomclaw.appsend.categories.CategoryConverter
import com.tomclaw.appsend.core.Origin
import com.tomclaw.appsend.dto.AppEntity
import com.tomclaw.appsend.screen.details.adapter.abi.AbiResourceProvider
import com.tomclaw.appsend.screen.uploads.AppsResourceProvider
import com.tomclaw.appsend.screen.uploads.adapter.app.AppItem
import com.tomclaw.appsend.util.NOT_INSTALLED
import com.tomclaw.appsend.util.PackageObserver
import com.tomclaw.appsend.util.isRecent
import java.util.concurrent.TimeUnit

interface AppConverter {

    fun convert(appEntity: AppEntity): AppItem

}

class AppConverterImpl(
    private val resourceProvider: AppsResourceProvider,
    private val categoryConverter: CategoryConverter,
    private val packageObserver: PackageObserver,
    private val abiResourceProvider: AbiResourceProvider
) : AppConverter {

    private var id: Long = 1

    override fun convert(appEntity: AppEntity): AppItem {
        val installedVersionCode = packageObserver.pickInstalledVersionCode(appEntity.packageName)
        val isAbiCompatible = appEntity.abi?.let { abiResourceProvider.checkCompatibility(it) } ?: true
        return AppItem(
            id = id++,
            appId = appEntity.appId,
            ref = appEntity.ref,
            icon = appEntity.icon,
            title = appEntity.title,
            version = appEntity.verName,
            size = resourceProvider.formatFileSize(appEntity.size),
            rating = appEntity.rating,
            downloads = resourceProvider.formatDownloads(appEntity.downloads, appEntity.userDownloads),
            status = appEntity.status,
            declined = appEntity.declined,
            category = appEntity.category?.let { categoryConverter.convert(it) },
            exclusive = appEntity.exclusive,
            openSource = !appEntity.sourceUrl.isNullOrEmpty(),
            mod = appEntity.origin == Origin.MOD,
            isAbiCompatible = isAbiCompatible,
            isInstalled = installedVersionCode != NOT_INSTALLED,
            isUpdatable = installedVersionCode < appEntity.verCode,
            isNew = isRecent(TimeUnit.SECONDS.toMillis(appEntity.time))
        )
    }

}
