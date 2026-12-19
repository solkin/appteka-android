package com.tomclaw.appsend.screen.installed

import com.tomclaw.appsend.screen.installed.api.UpdateEntity

/**
 * Update check result. [otherEditions] are newer builds of another
 * publisher: they install only after the installed app is removed, so they
 * are never offered as updates.
 */
data class InstalledUpdates(
    val entries: List<UpdateEntity>,
    val otherEditions: List<UpdateEntity>,
) {

    companion object {
        val EMPTY = InstalledUpdates(entries = emptyList(), otherEditions = emptyList())
    }

}

/** True while [skippedVerCode] suppresses [updateVerCode] for an app at [installedVerCode]. */
fun isUpdateSkipped(installedVerCode: Long, updateVerCode: Int, skippedVerCode: Int?): Boolean =
    skippedVerCode != null &&
        updateVerCode <= skippedVerCode &&
        installedVerCode < skippedVerCode

/** True once [skippedVerCode] is obsolete because the app caught up or a newer build arrived. */
fun isSkipStale(installedVerCode: Long, updateVerCode: Int?, skippedVerCode: Int?): Boolean =
    skippedVerCode != null &&
        (installedVerCode >= skippedVerCode || (updateVerCode != null && updateVerCode > skippedVerCode))
