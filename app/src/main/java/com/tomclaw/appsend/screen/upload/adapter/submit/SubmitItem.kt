package com.tomclaw.appsend.screen.upload.adapter.submit

import android.os.Parcelable
import com.tomclaw.appsend.util.adapter.Item
import kotlinx.parcelize.Parcelize

@Parcelize
data class SubmitItem(
    override val id: Long,
    val editMode: Boolean,
    val updateMode: Boolean = false,
    val enabled: Boolean,
) : Item, Parcelable
