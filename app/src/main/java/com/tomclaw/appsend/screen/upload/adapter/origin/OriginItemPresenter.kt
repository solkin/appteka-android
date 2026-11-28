package com.tomclaw.appsend.screen.upload.adapter.origin

import com.tomclaw.appsend.util.adapter.ItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.ItemListener

class OriginItemPresenter(
    private val listener: ItemListener,
) : ItemPresenter<OriginItemView, OriginItem> {

    override fun bindView(view: OriginItemView, item: OriginItem, position: Int) {
        with(view) {
            setOwnVisible(item.showOwn)
            setOrigin(item.value)
            if (item.errorRequiredField) {
                showRequiredFieldError()
            } else {
                showDescription(item.value)
            }
            setOnOriginClickListener { listener.onOriginChanged(it) }
        }
    }

}
