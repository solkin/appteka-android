package com.tomclaw.appsend.screen.details.adapter.rating

import com.tomclaw.appsend.categories.DEFAULT_LOCALE
import com.tomclaw.appsend.screen.details.DetailsResourceProvider
import com.tomclaw.appsend.screen.details.adapter.ItemListener
import com.tomclaw.appsend.util.adapter.ItemPresenter
import java.util.Locale

class RatingItemPresenter(
    private val resourceProvider: DetailsResourceProvider,
    private val locale: Locale,
    private val listener: ItemListener,
) : ItemPresenter<RatingItemView, RatingItem> {

    override fun bindView(view: RatingItemView, item: RatingItem, position: Int) {
        item.user.icon?.let(view::setUserIcon)
        view.setUserBadge(item.user.primaryBadge)
        val name = item.user.name.takeIf { !it.isNullOrBlank() }
            ?: item.user.icon?.label?.get(locale.language)
            ?: item.user.icon?.label?.get(DEFAULT_LOCALE).orEmpty()
        view.setUserName(name)
        view.setRating(item.score.toFloat())
        view.setDate(resourceProvider.formatReviewDate(item.time))
        val versionLabel = resourceProvider.formatReviewVersion(item.versionName)
        val versionAppId = item.versionAppId
        val hasVersionLink = versionAppId != null && versionLabel != null
        view.setVersion(versionLabel, clickable = hasVersionLink)
        view.setComment(item.text)
        val openVersionTitle = versionLabel
            ?.takeIf { hasVersionLink }
            ?.let(resourceProvider::openVersionAction)
        if (openVersionTitle != null) {
            view.showRatingMenu(openVersionTitle)
        } else {
            view.hideRatingMenu()
        }
        view.setOnProfileClickListener { listener.onProfileClick(item.user.id) }
        view.setOnVersionClickListener(
            if (hasVersionLink) {
                { listener.onReviewVersionClick(versionAppId) }
            } else {
                null
            }
        )
    }

}
