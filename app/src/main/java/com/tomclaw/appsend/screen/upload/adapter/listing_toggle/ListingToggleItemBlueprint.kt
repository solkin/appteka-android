package com.tomclaw.appsend.screen.upload.adapter.listing_toggle

import com.tomclaw.appsend.R
import com.tomclaw.appsend.util.adapter.Item
import com.tomclaw.appsend.util.adapter.ItemBlueprint
import com.tomclaw.appsend.util.adapter.ViewHolderBuilder

class ListingToggleItemBlueprint(
    override val presenter: ListingToggleItemPresenter,
) : ItemBlueprint<ListingToggleItemView, ListingToggleItem> {

    override val viewHolderProvider = ViewHolderBuilder.ViewHolderProvider(
        layoutId = R.layout.upload_block_listing_toggle,
        creator = { _, view -> ListingToggleItemViewHolder(view) }
    )

    override fun isRelevantItem(item: Item) = item is ListingToggleItem

}
