package com.tomclaw.appsend.screen.ratings.adapter

import com.tomclaw.appsend.util.adapter.Item

interface ItemListener {

    fun onProfileClick(item: Item)

    fun onVersionClick(item: Item)

    fun onDeleteClick(item: Item)

    fun onRetryClick(item: Item)

    fun onLoadMore(item: Item)

}
