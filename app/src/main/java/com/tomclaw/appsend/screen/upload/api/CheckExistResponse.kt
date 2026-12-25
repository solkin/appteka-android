package com.tomclaw.appsend.screen.upload.api

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import com.tomclaw.appsend.categories.Category
import com.tomclaw.appsend.dto.AppEntity
import com.tomclaw.appsend.dto.Screenshot
import com.tomclaw.appsend.screen.details.api.AppVersion
import com.tomclaw.appsend.screen.details.api.Meta
import com.tomclaw.appsend.util.GsonModel
import kotlinx.parcelize.Parcelize

@Parcelize
@GsonModel
data class AppPrefill(
    @SerializedName("app_id")
    val appId: String,
    @SerializedName("ver_name")
    val verName: String,
    @SerializedName("ver_code")
    val verCode: Int,
    @SerializedName("label")
    val label: String?,
    @SerializedName("icon")
    val icon: String?,
    @SerializedName("same_edition")
    val sameEdition: Boolean = false,
    @SerializedName("category")
    val category: Category?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("source_url")
    val sourceUrl: String?,
    @SerializedName("exclusive")
    val exclusive: Boolean = false,
    @SerializedName("origin")
    val origin: String? = null,
    @SerializedName("screenshots")
    val screenshots: List<Screenshot>?,
) : Parcelable

@Parcelize
@GsonModel
data class CheckExistResponse(
    @SerializedName("info")
    val info: String?,
    @SerializedName("warning")
    val warning: String?,
    @SerializedName("error")
    val error: String?,
    @SerializedName("file")
    val file: AppEntity?,
    @SerializedName("meta")
    val meta: Meta?,
    @SerializedName("prefill")
    val prefill: AppPrefill? = null,
    @SerializedName("versions")
    val versions: List<AppVersion>?,
    @SerializedName("max_file_size")
    val maxFileSize: Long? = null,
    // The only origin this build can have (e.g. "own" when the package is
    // bound to the uploader, or "mirror" for an owner-signed third-party
    // build). Absent when the choice is open.
    @SerializedName("origin_fixed")
    val originFixed: String? = null,
    // Why "own" is not open to this user, already localized.
    @SerializedName("own_denied")
    val ownDenied: String? = null,
) : Parcelable
