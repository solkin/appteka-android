package com.tomclaw.appsend.screen.upload.adapter.listing_toggle

import android.os.Parcelable
import com.tomclaw.appsend.util.adapter.Item
import kotlinx.parcelize.Parcelize

@Parcelize
data class ListingToggleItem(
    override val id: Long,
    val summary: String,
    val expanded: Boolean,
) : Item, Parcelable
