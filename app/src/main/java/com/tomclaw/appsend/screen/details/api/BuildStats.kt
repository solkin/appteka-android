package com.tomclaw.appsend.screen.details.api

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import com.tomclaw.appsend.util.GsonModel
import kotlinx.parcelize.Parcelize

@GsonModel
@Parcelize
data class AuthorDownloads(
    @SerializedName("downloads")
    val downloads: Int,
    @SerializedName("builds")
    val builds: Int,
    @SerializedName("is_you")
    val isYou: Boolean = false,
) : Parcelable

@GsonModel
@Parcelize
data class BuildStats(
    @SerializedName("downloads")
    val downloads: Int,
    @SerializedName("rating")
    val rating: Float,
    @SerializedName("rate_count")
    val rateCount: Int,
    @SerializedName("scores")
    val scores: Scores,
    @SerializedName("uploader")
    val uploader: AuthorDownloads? = null,
    @SerializedName("viewer")
    val viewer: AuthorDownloads? = null,
) : Parcelable
