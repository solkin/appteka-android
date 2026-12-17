package com.tomclaw.appsend.screen.details.adapter

import com.tomclaw.appsend.core.RatingScope
import com.tomclaw.appsend.screen.details.adapter.play.PlaySecurityStatus
import com.tomclaw.appsend.screen.details.adapter.screenshot.ScreenshotItem
import com.tomclaw.appsend.screen.details.adapter.status.StatusAction

interface ItemListener {

    fun onProfileClick(userId: Int)

    fun onReviewVersionClick(appId: String)

    fun onPermissionsClick(permissions: List<String>)

    fun onScoresClick()

    fun onReviewScopeSelected(scope: RatingScope)

    fun onBuildReviewsRetry()

    fun onPlayRatingClick()

    fun onPlayDownloadsClick()

    fun onInstallClick()

    fun onLaunchClick(packageName: String)

    fun onRemoveClick(packageName: String)

    fun onCancelClick(appId: String)

    fun onDiscussClick()

    fun onTranslateClick()

    fun onGooglePlayClick()

    fun onRateClick(rating: Float, review: String?)

    fun onVersionsClick()

    fun onStatusAction(type: StatusAction)

    fun onScreenshotClick(items: List<ScreenshotItem>, clicked: Int)

    fun onRequestSecurityScan(appId: String)

    fun onSecurityInfoClick(status: PlaySecurityStatus, score: Int?)

    fun onRequestAIReview(appId: String)

    fun onTagClick(tag: String)

    fun onSimilarAppClick(appId: String, title: String)

}
