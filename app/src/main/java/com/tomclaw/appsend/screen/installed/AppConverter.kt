package com.tomclaw.appsend.screen.installed

import com.tomclaw.appsend.screen.installed.adapter.app.AppItem
import com.tomclaw.appsend.screen.installed.api.UpdateEntity
import com.tomclaw.appsend.util.isRecent

interface AppConverter {

    fun convert(
        appEntity: InstalledAppEntity,
        update: UpdateEntity?,
        skippedUpdate: UpdateEntity?,
        otherEdition: UpdateEntity?,
        showMenu: Boolean,
    ): AppItem

}

class AppConverterImpl : AppConverter {

    private var id: Long = 1

    override fun convert(
        appEntity: InstalledAppEntity,
        update: UpdateEntity?,
        skippedUpdate: UpdateEntity?,
        otherEdition: UpdateEntity?,
        showMenu: Boolean,
    ): AppItem {
        return AppItem(
            id = id++,
            icon = appEntity.icon,
            title = appEntity.label,
            version = appEntity.verName,
            versionCode = appEntity.verCode,
            size = appEntity.size,
            installTime = appEntity.firstInstallTime,
            updateTime = appEntity.lastUpdateTime,
            path = appEntity.path,
            packageName = appEntity.packageName,
            update = update,
            skippedUpdate = skippedUpdate,
            // A system app cannot be removed, so the other build is out of reach.
            otherEdition = otherEdition.takeIf { appEntity.isUserApp },
            isUserApp = appEntity.isUserApp,
            editionKey = appEntity.editionKey,
            showMenu = showMenu,
            isNew = isRecent(appEntity.firstInstallTime),
        )
    }

}
