package com.tomclaw.appsend.util

import android.content.res.Resources
import com.tomclaw.appsend.R
import java.text.DateFormat

/**
 * Version label for a review ("v2.0"). Strips an existing leading "v" before
 * digits so "v2.0" never turns into "vv2.0".
 */
fun formatReviewVersion(versionName: String?): String? {
    val version = normalizeReviewVersion(versionName) ?: return null
    return "v$version"
}

/**
 * Review date, followed by the version it was left on when there is one.
 * The format string adds its own "v", so a version name that already starts
 * with one ("v2.0") loses it instead of turning into "vv2.0".
 */
fun Resources.formatReviewDate(dateFormatter: DateFormat, time: Long, versionName: String?): String {
    val date = dateFormatter.format(time)
    val version = normalizeReviewVersion(versionName)
    return if (version.isNullOrEmpty()) {
        date
    } else {
        getString(R.string.review_date_with_version, date, version)
    }
}

private fun normalizeReviewVersion(versionName: String?): String? {
    val trimmed = versionName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val hasPrefix = trimmed.length > 1 && trimmed[0].equals('v', ignoreCase = true) && trimmed[1].isDigit()
    return if (hasPrefix) trimmed.substring(1) else trimmed
}
