package com.tomclaw.appsend.screen.upload.adapter.screen_append

import android.view.View
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.tomclaw.appsend.util.adapter.BaseItemViewHolder
import com.tomclaw.appsend.util.adapter.ItemView
import com.tomclaw.appsend.R

interface ScreenAppendItemView : ItemView {

    fun setError(error: Boolean)

    fun setOnClickListener(listener: (() -> Unit)?)

}

class ScreenAppendItemViewHolder(view: View) : BaseItemViewHolder(view), ScreenAppendItemView {

    private val appendScreenButton: MaterialCardView = view.findViewById(R.id.screen_append)
    private val defaultStrokeWidthPx: Int = appendScreenButton.strokeWidth
    private val errorStrokeWidthPx: Int = (2 * view.resources.displayMetrics.density).toInt()

    private var clickListener: (() -> Unit)? = null

    init {
        appendScreenButton.setOnClickListener { clickListener?.invoke() }
    }

    override fun setError(error: Boolean) {
        val colorAttr = if (error) {
            androidx.appcompat.R.attr.colorError
        } else {
            com.google.android.material.R.attr.colorOutline
        }
        appendScreenButton.strokeColor = MaterialColors.getColor(appendScreenButton, colorAttr)
        appendScreenButton.strokeWidth = if (error) errorStrokeWidthPx else defaultStrokeWidthPx
    }

    override fun setOnClickListener(listener: (() -> Unit)?) {
        this.clickListener = listener
    }

    override fun onUnbind() {
        this.clickListener = null
    }

}
