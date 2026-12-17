package com.tomclaw.appsend.screen.details

import android.content.res.Resources
import com.tomclaw.appsend.R
import com.tomclaw.appsend.categories.DEFAULT_LOCALE
import com.tomclaw.appsend.core.Origin
import com.tomclaw.appsend.screen.details.api.AppEdition
import com.tomclaw.appsend.screen.details.api.AppVersion
import com.tomclaw.appsend.util.FileHelper
import com.tomclaw.appsend.util.formatCompactDownloads
import com.tomclaw.appsend.util.formatReviewDate
import com.tomclaw.appsend.util.formatReviewVersion
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Locale

interface DetailsResourceProvider {

    fun shareTitle(): String

    fun formatShareText(
        url: String,
        defaultLabel: String?,
        labels: Map<String, String>?,
        size: Long
    ): String

    fun formatAbuseText(
        label: String?,
        packageName: String,
        version: String,
        versionCode: Int,
        size: Long,
        url: String,
    ): String

    fun formatVersion(version: AppVersion): String

    fun createTopicError(): String

    fun unlinkedStatusText(reasonText: String?, reasonComment: String?): String

    fun privateStatusText(): String

    fun moderationStatusText(): String

    fun declinedStatusText(reasonText: String, reasonComment: String?): String

    fun rejectionReasonsLoadFailed(): String

    fun devRequestPendingTitle(): String

    fun devRequestPendingText(): String

    fun devRequestRejectedTitle(): String

    fun devRequestRejectedText(reason: String?): String

    fun devRequestApprovedTitle(): String

    fun devRequestApprovedText(): String

    fun aiReviewTitle(decision: Int, confidence: Float): String

    fun editMetaAction(): String

    fun unpublishAction(): String

    fun otherEditionInstalledText(): String

    fun openOwnEditionAction(): String

    fun replaceTitle(): String

    fun replaceWarningTitle(): String

    fun replaceWarningMessage(): String

    fun editionTitle(edition: AppEdition): String

    fun editionSummary(edition: AppEdition): String

    fun markedFavorite(): String

    fun unmarkedFavorite(): String

    fun markFavoriteError(): String

    fun unmarkFavoriteError(): String

    fun rateAppError(): String

    fun translationError(): String

    fun requestScanAction(): String

    fun retryScanAction(): String

    fun securityNotScannedText(): String

    fun securityPendingText(): String

    fun securityScanningText(): String

    fun securitySafeText(): String

    fun securitySuspiciousText(): String

    fun securityMalwareText(): String

    fun securityUnknownText(): String

    fun securityFailedText(): String

    fun securityScanRequestedText(): String

    fun securityScanErrorText(): String

    fun aiReviewErrorText(): String

    fun aiNoteIdlePrompt(): String

    fun aiNotePending(): String

    fun securityWarningMalwareTitle(): String

    fun securityWarningMalwareMessage(): String

    fun securityWarningSuspiciousTitle(): String

    fun securityWarningSuspiciousMessage(): String

    fun securityWarningDownloadAnyway(): String

    fun abiWarningTitle(): String

    fun abiWarningMessage(): String

    fun reinstallTitle(): String

    fun installOldVersionTitle(): String

    fun downgradeWarningTitle(): String

    fun downgradeWarningMessage(): String

    fun downgradeRemoveAndInstall(): String

    fun downgradeInstallOver(): String

    fun formatReviewDate(time: Long): String

    fun formatReviewDate(time: Long, versionName: String?): String

    fun formatReviewVersion(versionName: String?): String?

    fun openVersionAction(versionName: String): String

    fun formatDownloadsCount(count: Int): String

    fun formatCompactDownloadsCount(count: Int): String

    fun downloadsThisBuildLabel(versionName: String): String

    fun downloadsYourBuildsLabel(builds: Int): String

    fun downloadsAuthorBuildsLabel(authorName: String, builds: Int): String

    fun downloadsShareValue(downloads: Int, percent: Int): String

    fun unknownAuthorName(): String

}

class DetailsResourceProviderImpl(
    val resources: Resources,
    val locale: Locale,
    private val dateFormatter: DateFormat,
) : DetailsResourceProvider {

    private val integerFormatter: NumberFormat = NumberFormat.getIntegerInstance(locale)

    override fun shareTitle(): String {
        return resources.getString(R.string.send_url_to)
    }

    override fun formatShareText(
        url: String,
        defaultLabel: String?,
        labels: Map<String, String>?,
        size: Long
    ): String {
        val localizedLabel = labels
            ?.let {
                labels[locale.language] ?: labels[DEFAULT_LOCALE]
            }
            ?: defaultLabel.orEmpty()
        val sizeString = FileHelper.formatBytes(resources, size)
        return resources.getString(R.string.uploaded_url, localizedLabel, sizeString, url)
    }

    override fun formatAbuseText(
        label: String?,
        packageName: String,
        version: String,
        versionCode: Int,
        size: Long,
        url: String
    ): String {
        val lines = listOf(
            "Label: $label",
            "Package: $packageName",
            "Version: $version ($versionCode)",
            "Size: ${FileHelper.formatBytes(resources, size)}",
            "URL: $url",
            "--",
            "Abuse reason (write here): "
        )
        return lines.reduce { acc, line -> "$acc\n$line" }
    }

    override fun formatVersion(version: AppVersion): String {
        return resources.getString(R.string.app_version_format, version.verName, version.verCode)
    }

    override fun createTopicError(): String {
        return resources.getString(R.string.error_app_topic_creation)
    }

    // Blocking is terminal, so the text says so outright instead of
    // leaving the author waiting for a verdict that will never come.
    // The reason rides above it whenever a moderator recorded one —
    // older blocks have none, and fall back to the plain wording.
    override fun unlinkedStatusText(reasonText: String?, reasonComment: String?): String {
        val permanent = resources.getString(R.string.unlinked_status_permanent)
        val reason = listOfNotNull(
            reasonText?.takeIf { it.isNotBlank() },
            reasonComment?.takeIf { it.isNotBlank() },
        ).joinToString(separator = "\n")
        return when {
            reason.isEmpty() -> resources.getString(R.string.unlinked_status_text) +
                    "\n" + permanent
            else -> reason + "\n" + permanent
        }
    }

    override fun privateStatusText(): String {
        return resources.getString(R.string.private_status_text)
    }

    override fun moderationStatusText(): String {
        return resources.getString(R.string.moderation_status_text)
    }

    override fun declinedStatusText(reasonText: String, reasonComment: String?): String {
        return if (reasonComment.isNullOrBlank()) {
            resources.getString(R.string.moderation_declined_status_text, reasonText)
        } else {
            resources.getString(
                R.string.moderation_declined_status_text_with_comment,
                reasonText,
                reasonComment,
            )
        }
    }

    override fun rejectionReasonsLoadFailed(): String {
        return resources.getString(R.string.moderation_decline_reasons_load_failed)
    }

    override fun devRequestPendingTitle(): String {
        return resources.getString(R.string.dev_request_pending_title)
    }

    override fun devRequestPendingText(): String {
        return resources.getString(R.string.dev_request_pending_text)
    }

    override fun devRequestRejectedTitle(): String {
        return resources.getString(R.string.dev_request_rejected_title)
    }

    // The admin's reason goes first when there is one; what happens to the
    // app is the same either way.
    override fun devRequestRejectedText(reason: String?): String {
        val outcome = resources.getString(R.string.dev_request_rejected_text)
        return when {
            reason.isNullOrBlank() -> outcome
            else -> reason.trim() + "\n" + outcome
        }
    }

    override fun devRequestApprovedTitle(): String {
        return resources.getString(R.string.dev_request_approved_title)
    }

    override fun devRequestApprovedText(): String {
        return resources.getString(R.string.dev_request_approved_text)
    }

    override fun aiReviewTitle(decision: Int, confidence: Float): String {
        val verdict = when (decision) {
            1 -> resources.getString(R.string.ai_review_verdict_approve)
            -1 -> resources.getString(R.string.ai_review_verdict_reject)
            else -> resources.getString(R.string.ai_review_verdict_uncertain)
        }
        val percent = (confidence * 100).toInt()
        return resources.getString(R.string.ai_review_title_format, verdict, percent)
    }

    override fun editMetaAction(): String {
        return resources.getString(R.string.edit_meta)
    }

    override fun unpublishAction(): String {
        return resources.getString(R.string.unpublish_file)
    }

    override fun otherEditionInstalledText(): String {
        return resources.getString(R.string.other_edition_installed)
    }

    override fun openOwnEditionAction(): String {
        return resources.getString(R.string.open_own_edition)
    }

    override fun replaceTitle(): String {
        return resources.getString(R.string.replace_with_edition)
    }

    override fun replaceWarningTitle(): String {
        return resources.getString(R.string.replace_warning_title)
    }

    override fun replaceWarningMessage(): String {
        return resources.getString(R.string.other_edition_reinstall)
    }

    override fun editionTitle(edition: AppEdition): String {
        val names = edition.publishers
            .orEmpty()
            .mapNotNull { it.name?.trim()?.takeIf { n -> n.isNotEmpty() } }
        val total = maxOf(edition.publishersCount ?: names.size, names.size)
        return formatEditionPublishers(
            names = names,
            totalCount = total,
            unknownLabel = resources.getString(R.string.edition_unknown_publisher),
            formatTwo = { a, b -> resources.getString(R.string.edition_publishers_two, a, b) },
            formatThree = { a, b, c -> resources.getString(R.string.edition_publishers_three, a, b, c) },
            formatWithOthers = { list -> resources.getString(R.string.edition_publishers_and_others, list) },
        )
    }

    // What sets the edition apart, then its size: "Mod · 3 versions · 120 downloads".
    override fun editionSummary(edition: AppEdition): String {
        val label = when {
            edition.key == null -> resources.getString(R.string.edition_unverified)
            edition.official == true -> resources.getString(R.string.official_short)
            edition.origin == Origin.MOD -> resources.getString(R.string.origin_mod)
            edition.origin == Origin.MIRROR || edition.origin == Origin.OWN ->
                resources.getString(R.string.origin_mirror)

            else -> null
        }
        val versions = edition.versions.orEmpty().size
        val downloads = edition.downloads ?: 0
        return listOfNotNull(
            label,
            resources.getQuantityString(R.plurals.other_versions_count, versions, versions),
            resources.getQuantityString(R.plurals.edition_downloads, downloads, downloads),
        ).joinToString(resources.getString(R.string.summary_separator))
    }

    override fun markedFavorite(): String {
        return resources.getString(R.string.marked_favorite)
    }

    override fun unmarkedFavorite(): String {
        return resources.getString(R.string.unmarked_favorite)
    }

    override fun markFavoriteError(): String {
        return resources.getString(R.string.mark_favorite_error)
    }

    override fun unmarkFavoriteError(): String {
        return resources.getString(R.string.unmark_favorite_error)
    }

    override fun rateAppError(): String {
        return resources.getString(R.string.error_rate_app)
    }

    override fun translationError(): String {
        return resources.getString(R.string.translation_error)
    }

    override fun requestScanAction(): String {
        return resources.getString(R.string.request_security_scan)
    }

    override fun retryScanAction(): String {
        return resources.getString(R.string.retry_security_scan)
    }

    override fun securityNotScannedText(): String {
        return resources.getString(R.string.security_not_scanned)
    }

    override fun securityPendingText(): String {
        return resources.getString(R.string.security_pending)
    }

    override fun securityScanningText(): String {
        return resources.getString(R.string.security_scanning)
    }

    override fun securitySafeText(): String {
        return resources.getString(R.string.security_safe)
    }

    override fun securitySuspiciousText(): String {
        return resources.getString(R.string.security_suspicious)
    }

    override fun securityMalwareText(): String {
        return resources.getString(R.string.security_malware)
    }

    override fun securityUnknownText(): String {
        return resources.getString(R.string.security_unknown)
    }

    override fun securityFailedText(): String {
        return resources.getString(R.string.security_failed)
    }

    override fun securityScanRequestedText(): String {
        return resources.getString(R.string.security_scan_requested)
    }

    override fun securityScanErrorText(): String {
        return resources.getString(R.string.security_scan_error)
    }

    override fun aiReviewErrorText(): String {
        return resources.getString(R.string.ai_review_error)
    }

    override fun aiNoteIdlePrompt(): String {
        return resources.getString(R.string.ai_note_idle_prompt)
    }

    override fun aiNotePending(): String {
        return resources.getString(R.string.ai_note_pending)
    }

    override fun securityWarningMalwareTitle(): String {
        return resources.getString(R.string.security_warning_malware_title)
    }

    override fun securityWarningMalwareMessage(): String {
        return resources.getString(R.string.security_warning_malware_message)
    }

    override fun securityWarningSuspiciousTitle(): String {
        return resources.getString(R.string.security_warning_suspicious_title)
    }

    override fun securityWarningSuspiciousMessage(): String {
        return resources.getString(R.string.security_warning_suspicious_message)
    }

    override fun securityWarningDownloadAnyway(): String {
        return resources.getString(R.string.security_warning_download_anyway)
    }

    override fun abiWarningTitle(): String {
        return resources.getString(R.string.abi_warning_title)
    }

    override fun abiWarningMessage(): String {
        return resources.getString(R.string.abi_warning_message)
    }

    override fun reinstallTitle(): String {
        return resources.getString(R.string.reinstall)
    }

    override fun installOldVersionTitle(): String {
        return resources.getString(R.string.install_old_version)
    }

    override fun downgradeWarningTitle(): String {
        return resources.getString(R.string.downgrade_warning_title)
    }

    override fun downgradeWarningMessage(): String {
        return resources.getString(R.string.downgrade_warning_message)
    }

    override fun downgradeRemoveAndInstall(): String {
        return resources.getString(R.string.downgrade_remove_and_install)
    }

    override fun downgradeInstallOver(): String {
        return resources.getString(R.string.downgrade_install_over)
    }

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

    override fun formatDownloadsCount(count: Int): String {
        return integerFormatter.format(count)
    }

    override fun formatCompactDownloadsCount(count: Int): String {
        return formatCompactDownloads(count, locale)
    }

    override fun downloadsThisBuildLabel(versionName: String): String {
        return resources.getString(R.string.downloads_this_build, versionName)
    }

    override fun downloadsYourBuildsLabel(builds: Int): String {
        return resources.getString(R.string.downloads_your_builds, builds)
    }

    override fun downloadsAuthorBuildsLabel(authorName: String, builds: Int): String {
        return resources.getString(R.string.downloads_author_builds, authorName, builds)
    }

    override fun downloadsShareValue(downloads: Int, percent: Int): String {
        return resources.getString(
            R.string.downloads_share_value,
            integerFormatter.format(downloads),
            percent,
        )
    }

    override fun unknownAuthorName(): String {
        return resources.getString(R.string.edition_unknown_publisher)
    }

}

internal fun formatEditionPublishers(
    names: List<String>,
    totalCount: Int,
    unknownLabel: String,
    formatTwo: (String, String) -> String,
    formatThree: (String, String, String) -> String,
    formatWithOthers: (String) -> String,
): String {
    if (names.isEmpty()) return unknownLabel
    val hasOthers = totalCount > names.size
    if (hasOthers) {
        return formatWithOthers(names.joinToString(", "))
    }
    return when (names.size) {
        1 -> names[0]
        2 -> formatTwo(names[0], names[1])
        else -> formatThree(names[0], names[1], names[2])
    }
}
