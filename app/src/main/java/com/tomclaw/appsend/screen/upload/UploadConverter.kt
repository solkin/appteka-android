package com.tomclaw.appsend.screen.upload

import android.os.Build
import com.tomclaw.appsend.util.adapter.Item
import com.tomclaw.appsend.categories.CategoryItem
import com.tomclaw.appsend.screen.upload.adapter.category.SelectCategoryItem
import com.tomclaw.appsend.screen.upload.adapter.description.DescriptionItem
import com.tomclaw.appsend.screen.upload.adapter.exclusive.ExclusiveItem
import com.tomclaw.appsend.screen.upload.adapter.listing_toggle.ListingToggleItem
import com.tomclaw.appsend.screen.upload.adapter.notice.NoticeItem
import com.tomclaw.appsend.screen.upload.adapter.notice.NoticeType
import com.tomclaw.appsend.screen.upload.adapter.open_source.OpenSourceItem
import com.tomclaw.appsend.screen.upload.adapter.origin.OriginItem
import com.tomclaw.appsend.screen.upload.adapter.other_versions.OtherVersionsItem
import com.tomclaw.appsend.screen.upload.adapter.other_versions.VersionItem
import com.tomclaw.appsend.screen.upload.adapter.prefill_version.PrefillVersionItem
import com.tomclaw.appsend.screen.upload.adapter.screen_append.ScreenAppendItem
import com.tomclaw.appsend.screen.upload.adapter.screen_image.ScreenImageItem
import com.tomclaw.appsend.screen.upload.adapter.screenshots.ScreenshotsItem
import com.tomclaw.appsend.screen.upload.adapter.select_app.SelectAppItem
import com.tomclaw.appsend.screen.upload.adapter.selected_app.SelectedAppItem
import com.tomclaw.appsend.screen.upload.adapter.submit.SubmitItem
import com.tomclaw.appsend.screen.upload.adapter.whats_new.WhatsNewItem
import com.tomclaw.appsend.screen.upload.api.CheckExistResponse
import com.tomclaw.appsend.screen.upload.dto.UploadBaseVersion
import com.tomclaw.appsend.screen.upload.dto.UploadScreenshot
import com.tomclaw.appsend.core.Origin
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.upload.UploadApk
import com.tomclaw.appsend.upload.UploadPackage
import com.tomclaw.appsend.util.versionCodeCompat

interface UploadConverter {

    fun convert(
        pkg: UploadPackage?,
        apk: UploadApk?,
        checkExist: CheckExistResponse?,
        screenshots: List<UploadScreenshot>,
        category: CategoryItem?,
        whatsNew: String,
        description: String,
        exclusive: Boolean,
        origin: String?,
        openSource: Boolean,
        sourceUrl: String,
        highlightErrors: Boolean,
        selectedPrefillVersion: VersionItem?,
        bypassModerationCapability: Capability?,
        baseVersion: UploadBaseVersion? = null,
        isUpdateMode: Boolean = false,
        listingExpanded: Boolean = true,
        prefillVersionName: String? = null,
        prefillVersionCode: Int? = null,
        sameEdition: Boolean? = null,
    ): List<Item>

}

class UploadConverterImpl(
    private val resourceProvider: UploadResourceProvider,
    private val descriptionValidator: DescriptionValidator
) : UploadConverter {

    override fun convert(
        pkg: UploadPackage?,
        apk: UploadApk?,
        checkExist: CheckExistResponse?,
        screenshots: List<UploadScreenshot>,
        category: CategoryItem?,
        whatsNew: String,
        description: String,
        exclusive: Boolean,
        origin: String?,
        openSource: Boolean,
        sourceUrl: String,
        highlightErrors: Boolean,
        selectedPrefillVersion: VersionItem?,
        bypassModerationCapability: Capability?,
        baseVersion: UploadBaseVersion?,
        isUpdateMode: Boolean,
        listingExpanded: Boolean,
        prefillVersionName: String?,
        prefillVersionCode: Int?,
        sameEdition: Boolean?,
    ): List<Item> {
        var id: Long = 1
        val items = ArrayList<Item>()
        val isEditMode = checkExist?.file?.appId != null

        if (apk != null) {
            items += SelectedAppItem(id++, apk)
        } else if (pkg == null) {
            items += SelectAppItem(id++)
        }

        val wrongPackage = baseVersion != null && pkg != null && pkg.packageName != baseVersion.packageName
        if (baseVersion != null && apk == null && !isEditMode) {
            items += NoticeItem(
                id++,
                NoticeType.INFO,
                resourceProvider.formatUpdateBanner(
                    label = baseVersion.label?.takeIf { it.isNotBlank() } ?: baseVersion.packageName,
                    version = baseVersion.verName,
                ),
                clickable = false,
            )
        }

        // Inform the user how their submission will be processed once an
        // app is selected. Skipped when no app is picked yet — there's
        // nothing to publish to talk about.
        if (apk != null && !wrongPackage) {
            resourceProvider.moderationNotice(bypassModerationCapability)?.let { text ->
                items += NoticeItem(id++, NoticeType.INFO, text, clickable = false)
            }
        }

        var isUploadAvailable = true
        if (baseVersion != null && pkg != null && pkg.packageName != baseVersion.packageName) {
            isUploadAvailable = false
            items += NoticeItem(
                id++,
                NoticeType.ERROR,
                resourceProvider.formatWrongPackage(pkg.packageName, baseVersion.packageName),
                clickable = false,
            )
        }

        val compactUpdate = !isEditMode && isUpdateMode
        var versions: List<VersionItem> = emptyList()

        if (!wrongPackage) {
            checkExist?.let {
                val clickable = checkExist.file != null
                if (checkExist.info?.isEmpty() == false) {
                    items += NoticeItem(id++, NoticeType.INFO, checkExist.info, clickable)
                }
                if (checkExist.warning?.isEmpty() == false) {
                    items += NoticeItem(id++, NoticeType.WARNING, checkExist.warning, clickable)
                }
                if (checkExist.error?.isEmpty() == false) {
                    items += NoticeItem(id++, NoticeType.ERROR, checkExist.error, clickable)
                    isUploadAvailable = false
                }

                checkExist.versions
                    ?.takeIf { it.isNotEmpty() }
                    ?.run {
                        versions = this
                            .sortedBy { it.verCode }
                            .reversed()
                            .map { version ->
                                VersionItem(
                                    versionId = version.appId.hashCode(),
                                    appId = version.appId,
                                    title = resourceProvider.formatVersion(version),
                                    compatible = version.sdkVersion <= Build.VERSION.SDK_INT,
                                    newer = apk?.packageInfo?.versionCodeCompat()
                                        ?.let { version.verCode > it } == true,
                                )
                            }
                        if (!compactUpdate || !isUploadAvailable) {
                            items += OtherVersionsItem(id++, versions)
                        }
                    }
            }
        }

        if (isUploadAvailable) {
            val refVerName = prefillVersionName ?: baseVersion?.verName
            val refVerCode = prefillVersionCode ?: baseVersion?.verCode

            if (compactUpdate && apk != null) {
                if (sameEdition == false && !refVerName.isNullOrBlank()) {
                    items += NoticeItem(
                        id++,
                        NoticeType.WARNING,
                        resourceProvider.formatDifferentSigningKey(refVerName),
                        clickable = false,
                    )
                }
                val apkVerCode = apk.packageInfo.versionCodeCompat().toInt()
                if (refVerCode != null && refVerCode > 0 && apkVerCode > 0 && apkVerCode <= refVerCode && !refVerName.isNullOrBlank()) {
                    items += NoticeItem(
                        id++,
                        NoticeType.WARNING,
                        resourceProvider.formatVersionNotHigher(apkVerCode, refVerName, refVerCode),
                        clickable = false,
                    )
                }
            }

            if (compactUpdate) {
                items += WhatsNewItem(id++, text = whatsNew)
                items += ListingToggleItem(
                    id = id++,
                    summary = resourceProvider.formatListingSummary(
                        version = refVerName,
                        categoryTitle = category?.title,
                        screenshotsCount = screenshots.size,
                    ),
                    expanded = listingExpanded,
                )
            }

            if (!compactUpdate || listingExpanded) {
                if (compactUpdate && versions.isNotEmpty()) {
                    items += OtherVersionsItem(id++, versions)
                }
                // Show manual prefill selector only for non-compact new uploads
                // (e.g. a different edition where auto-prefill didn't apply).
                if (!isEditMode && !compactUpdate && versions.isNotEmpty()) {
                    items += PrefillVersionItem(
                        id = id++,
                        versions = versions,
                        selectedVersion = selectedPrefillVersion
                    )
                }

                val screenshotsRequired = isScreenshotsRequired(checkExist, origin)
                val screenshotsError = highlightErrors && screenshotsRequired && screenshots.isEmpty()
                items += ScreenshotsItem(
                    id = id++,
                    items = screenshots.map {
                        ScreenImageItem(
                            id = it.longId(),
                            original = it.original,
                            preview = it.preview,
                            width = it.width,
                            height = it.height,
                            remote = it.remote()
                        )
                    } + ScreenAppendItem(id++, errorRequiredField = screenshotsError),
                    required = screenshotsRequired,
                    errorRequiredField = screenshotsError,
                )
                // Ahead of the category, the other required choice. When the
                // server fixes the origin (bound package or owner-signed
                // mirror), there is nothing for the uploader to pick.
                if (checkExist?.originFixed.isNullOrBlank()) {
                    items += OriginItem(
                        id = id++,
                        value = origin,
                        showOwn = checkExist.allowsExistingOwn(),
                        errorRequiredField = highlightErrors && origin == null,
                    )
                }
                items += SelectCategoryItem(
                    id++,
                    category = category,
                    errorRequiredField = highlightErrors && category == null
                )
                if (!compactUpdate) {
                    items += WhatsNewItem(id++, text = whatsNew)
                }
                val descriptionBlank = description.isBlank()
                val descriptionTooShort = !descriptionBlank && !descriptionValidator.isValid(description)
                items += DescriptionItem(
                    id++,
                    text = description,
                    errorRequiredField = highlightErrors && descriptionBlank,
                    errorMinLength = highlightErrors && descriptionTooShort
                )
                items += ExclusiveItem(id++, value = exclusive)
                items += OpenSourceItem(id++, value = openSource, url = sourceUrl)
            }

            items += SubmitItem(
                id = id++,
                editMode = isEditMode,
                updateMode = compactUpdate,
                enabled = (isEditMode || apk != null),
            )
        }

        return items
    }

    private fun UploadScreenshot.longId(): Long =
        (scrId?.hashCode() ?: original.toString().hashCode()).toLong()

    private fun UploadScreenshot.remote(): Boolean = scrId != null

}

// "Own" is hidden for new uploads for now, but stays available when editing a
// build that already declared it and the server still accepts it.
internal fun CheckExistResponse?.allowsExistingOwn(): Boolean =
    this?.file?.appId != null &&
        meta?.origin == Origin.OWN &&
        ownDenied.isNullOrBlank()

internal fun CheckExistResponse.resolveOrigin(current: String?): String? = when {
    !originFixed.isNullOrBlank() -> originFixed
    current == Origin.OWN && !allowsExistingOwn() -> null
    else -> current
}

internal fun isScreenshotsRequired(checkExist: CheckExistResponse?, origin: String?): Boolean {
    val effectiveOrigin = checkExist?.originFixed?.takeIf { it.isNotBlank() } ?: origin
    return effectiveOrigin == Origin.OWN
}
