package com.tomclaw.appsend.screen.upload.dto

import android.os.Parcelable
import com.tomclaw.appsend.screen.details.api.Meta
import kotlinx.parcelize.Parcelize

/**
 * Snapshot of the app build from which the user tapped "New version" on the
 * details screen. Pins the expected package name and pre-populates listing
 * fields so only the new APK and "What's new" need attention.
 */
@Parcelize
data class UploadBaseVersion(
    val appId: String,
    val packageName: String,
    val label: String?,
    val verName: String,
    val verCode: Int,
    val certSha256: String?,
    val meta: Meta?,
) : Parcelable
