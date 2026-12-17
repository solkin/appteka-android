package com.tomclaw.appsend.screen.ratings

import android.content.res.Resources
import com.tomclaw.appsend.R
import com.tomclaw.appsend.util.formatReviewDate
import com.tomclaw.appsend.util.formatReviewVersion
import java.text.DateFormat

interface RatingsResourceProvider {

    fun formatReviewDate(time: Long): String

    fun formatReviewDate(time: Long, versionName: String?): String

    fun formatReviewVersion(versionName: String?): String?

    fun openVersionAction(versionName: String): String

}

class RatingsResourceProviderImpl(
    private val resources: Resources,
    private val dateFormatter: DateFormat,
) : RatingsResourceProvider {

    override fun formatReviewDate(time: Long): String {
        return dateFormatter.format(time)
    }

    override fun formatReviewDate(time: Long, versionName: String?): String {
        return resources.formatReviewDate(dateFormatter, time, versionName)
    }

    override fun formatReviewVersion(versionName: String?): String? {
        return com.tomclaw.appsend.util.formatReviewVersion(versionName)
    }

    override fun openVersionAction(versionName: String): String {
        return resources.getString(R.string.review_open_version, versionName)
    }

}
