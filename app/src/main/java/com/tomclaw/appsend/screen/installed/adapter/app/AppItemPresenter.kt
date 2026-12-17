package com.tomclaw.appsend.screen.installed.adapter.app

import com.tomclaw.appsend.delivery.DeliveryState
import com.tomclaw.appsend.delivery.isActive
import com.tomclaw.appsend.delivery.progress
import com.tomclaw.appsend.util.adapter.ItemPresenter
import com.tomclaw.appsend.screen.installed.AppsResourceProvider
import com.tomclaw.appsend.screen.installed.adapter.ItemListener

class AppItemPresenter(
    private val listener: ItemListener,
    private val resourceProvider: AppsResourceProvider
) : ItemPresenter<AppItemView, AppItem> {

    override fun bindView(view: AppItemView, item: AppItem, position: Int) {
        view.setIcon(item.icon)
        view.setTitle(item.title)
        view.setVersion(item.version)
        view.setSize(resourceProvider.formatFileSize(item.size))
        view.setUpdateTime(
            if (item.updateTime == item.installTime) {
                resourceProvider.installDate(item.updateTime)
            } else {
                resourceProvider.updateDate(item.updateTime)
            }
        )
        val update = item.update
        val skipped = item.skippedUpdate
        val updateInfoText = when {
            update != null -> resourceProvider.updateInfo(update.verName, update.size)
            skipped != null -> resourceProvider.skippedUpdateInfo(skipped.verName)
            else -> null
        }
        view.setUpdateInfo(updateInfoText)
        view.setOtherEditionHint(item.otherEdition != null)
        when {
            update == null -> {
                view.hideUpdateProgress()
                view.hideUpdateButton()
            }

            item.updateState == DeliveryState.AwaitingConfirmation -> {
                view.hideUpdateProgress()
                view.showContinueButton()
            }

            item.updateState.isActive -> {
                item.updateState.progress
                    ?.let(view::setUpdateProgress)
                    ?: view.showUpdateProgressIndeterminate()
                view.showCancelButton()
            }

            else -> {
                view.hideUpdateProgress()
                view.showUpdateButton()
            }
        }
        if (item.showMenu) view.showMenu() else view.hideMenu()
        if (item.isNew) view.showBadge() else view.hideBadge()
        view.setOnClickListener { listener.onItemClick(item) }
        view.setOnMenuClickListener(
            if (item.showMenu) {
                { listener.onMenuClick(item) }
            } else {
                null
            }
        )
        view.setOnUpdateClickListener {
            if (item.updateState.isActive) {
                listener.onUpdateCancelClick(item)
            } else {
                listener.onUpdateClick(item)
            }
        }
    }

}
