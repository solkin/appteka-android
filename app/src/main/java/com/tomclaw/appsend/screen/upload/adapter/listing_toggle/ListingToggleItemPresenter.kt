package com.tomclaw.appsend.screen.upload.adapter.listing_toggle

import com.tomclaw.appsend.screen.upload.adapter.ItemListener
import com.tomclaw.appsend.util.adapter.ItemPresenter

class ListingToggleItemPresenter(
    private val listener: ItemListener,
) : ItemPresenter<ListingToggleItemView, ListingToggleItem> {

    override fun bindView(view: ListingToggleItemView, item: ListingToggleItem, position: Int) {
        with(view) {
            setSummary(item.summary)
            setExpanded(item.expanded)
            setOnToggleClickListener { listener.onToggleListingClick() }
        }
    }

}
