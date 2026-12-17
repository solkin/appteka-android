package com.tomclaw.appsend.screen.details.api

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.dto.UserMark
import com.tomclaw.appsend.util.GsonModel
import kotlinx.parcelize.Parcelize

@GsonModel
@Parcelize
data class RatingEntity(
    @SerializedName("rate_id")
    val rateId: Int,
    @SerializedName("score")
    val score: Int,
    @SerializedName("text")
    val text: String?,
    @SerializedName("time")
    val time: Long,
    @SerializedName("user")
    val user: UserMark,
    @SerializedName("app_id")
    val appId: String? = null,
    @SerializedName("ver_name")
    val verName: String? = null,
    @SerializedName("ver_code")
    val verCode: Int? = null,
    @SerializedName("capabilities")
    val capabilities: Map<String, Capability>? = null,
) : Parcelable

/**
 * Version to print next to the review date. A review left on the build being
 * viewed gets none: the screen already says which build that is.
 */
fun RatingEntity.versionNameUnlessCurrent(currentVersionCode: Int?): String? =
    verName.takeIf { verCode == null || verCode != currentVersionCode }

/**
 * Build id to open when tapping the review's version badge. Matches
 * [versionNameUnlessCurrent] so reviews of the build already on screen
 * never offer a redundant jump to themselves.
 */
fun RatingEntity.versionAppIdUnlessCurrent(currentVersionCode: Int?): String? =
    appId?.takeIf { it.isNotBlank() && (verCode == null || verCode != currentVersionCode) }
