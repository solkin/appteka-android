package com.tomclaw.appsend.screen.upload.adapter.listing_toggle

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.tomclaw.appsend.R
import com.tomclaw.appsend.util.adapter.BaseItemViewHolder
import com.tomclaw.appsend.util.adapter.ItemView
import com.tomclaw.appsend.util.bind

interface ListingToggleItemView : ItemView {

    fun setSummary(text: String)

    fun setExpanded(expanded: Boolean)

    fun setOnToggleClickListener(listener: (() -> Unit)?)

}

class ListingToggleItemViewHolder(view: View) : BaseItemViewHolder(view), ListingToggleItemView {

    private val context = view.context
    private val card: View = view.findViewById(R.id.listing_toggle_card)
    private val summary: TextView = view.findViewById(R.id.listing_toggle_summary)
    private val action: TextView = view.findViewById(R.id.listing_toggle_action)
    private val chevron: ImageView = view.findViewById(R.id.listing_toggle_chevron)

    private var clickListener: (() -> Unit)? = null

    init {
        card.setOnClickListener { clickListener?.invoke() }
    }

    override fun setSummary(text: String) {
        summary.bind(text)
    }

    override fun setExpanded(expanded: Boolean) {
        action.text = context.getString(
            if (expanded) R.string.upload_listing_hide else R.string.upload_listing_edit
        )
        chevron.rotation = if (expanded) 180f else 0f
    }

    override fun setOnToggleClickListener(listener: (() -> Unit)?) {
        this.clickListener = listener
    }

    override fun onUnbind() {
        this.clickListener = null
    }

}
