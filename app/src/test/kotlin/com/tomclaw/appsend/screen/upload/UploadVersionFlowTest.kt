package com.tomclaw.appsend.screen.upload

import android.content.pm.PackageInfo
import android.net.TestUri
import android.net.Uri
import com.tomclaw.appsend.categories.CategoriesInteractor
import com.tomclaw.appsend.categories.Category
import com.tomclaw.appsend.categories.CategoryConverterImpl
import com.tomclaw.appsend.categories.CategoryItem
import com.tomclaw.appsend.core.Origin
import com.tomclaw.appsend.core.PackageInfoProvider
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.core.permissions.UserCapabilitiesProvider
import com.tomclaw.appsend.dto.AppEntity
import com.tomclaw.appsend.dto.Screenshot
import com.tomclaw.appsend.screen.details.api.AppVersion
import com.tomclaw.appsend.screen.details.api.Details
import com.tomclaw.appsend.screen.details.api.Meta
import com.tomclaw.appsend.screen.gallery.GalleryItem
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
import com.tomclaw.appsend.screen.upload.adapter.screenshots.ScreenshotsItem
import com.tomclaw.appsend.screen.upload.adapter.select_app.SelectAppItem
import com.tomclaw.appsend.screen.upload.adapter.submit.SubmitItem
import com.tomclaw.appsend.screen.upload.adapter.whats_new.WhatsNewItem
import com.tomclaw.appsend.screen.upload.api.AppPrefill
import com.tomclaw.appsend.screen.upload.api.CheckExistResponse
import com.tomclaw.appsend.screen.upload.dto.UploadBaseVersion
import com.tomclaw.appsend.screen.upload.dto.UploadScreenshot
import com.tomclaw.appsend.upload.UploadApk
import com.tomclaw.appsend.upload.UploadInfo
import com.tomclaw.appsend.upload.UploadManager
import com.tomclaw.appsend.upload.UploadPackage
import com.tomclaw.appsend.upload.UploadState
import com.tomclaw.appsend.upload.UploadStatus
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.Item
import com.tomclaw.bananalytics.Bananalytics
import dagger.Lazy
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Scheduler
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.util.Locale

class UploadVersionFlowTest {

    private val longDescription =
        "This is a detailed application description written to comfortably exceed the minimum effective length requirement."
    private val toolsCategory = Category(id = 7, name = mapOf("en" to "Tools"), icon = "")
    private val toolsCategoryItem = CategoryItem(id = 7, title = "Tools", icon = "")
    private val sampleScreenshot = Screenshot(
        scrId = "scr-1",
        original = "https://example.org/orig.jpg",
        preview = "https://example.org/prev.jpg",
        width = 1080,
        height = 1920,
    )

    // --- Converter tests ---------------------------------------------

    @Test
    fun `compact update mode collapsed hides listing fields and shows whats new plus toggle`() {
        val converter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl())
        val items = converter.convert(
            pkg = uploadPkg("com.example.app"),
            apk = uploadApk(verCode = 20, verName = "2.0"),
            checkExist = checkExistResponse(
                originFixed = Origin.OWN,
                versions = listOf(AppVersion("app-1", 10, 10, "1.0", 23, sameEdition = true)),
            ),
            screenshots = listOf(UploadScreenshot("scr-1", TestUri(), TestUri(), 100, 200)),
            category = toolsCategoryItem,
            whatsNew = "Bug fixes",
            description = longDescription,
            exclusive = false,
            origin = Origin.OWN,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
            baseVersion = null,
            isUpdateMode = true,
            listingExpanded = false,
            prefillVersionName = "1.0",
            prefillVersionCode = 10,
            sameEdition = true,
        )

        assertEquals(1, items.filterIsInstance<WhatsNewItem>().size)
        val toggle = items.filterIsInstance<ListingToggleItem>().single()
        assertFalse(toggle.expanded)
        assertEquals("summary:1.0|Tools|1", toggle.summary)

        assertTrue(items.filterIsInstance<OtherVersionsItem>().isEmpty())
        assertTrue(items.filterIsInstance<ScreenshotsItem>().isEmpty())
        assertTrue(items.filterIsInstance<OriginItem>().isEmpty())
        assertTrue(items.filterIsInstance<SelectCategoryItem>().isEmpty())
        assertTrue(items.filterIsInstance<DescriptionItem>().isEmpty())
        assertTrue(items.filterIsInstance<ExclusiveItem>().isEmpty())
        assertTrue(items.filterIsInstance<OpenSourceItem>().isEmpty())

        val submit = items.filterIsInstance<SubmitItem>().single()
        assertTrue(submit.updateMode)
        assertFalse(submit.editMode)
        assertTrue(submit.enabled)
    }

    @Test
    fun `compact update mode expanded reveals listing fields without duplicating whats new or manual prefill`() {
        val converter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl())
        val items = converter.convert(
            pkg = uploadPkg("com.example.app"),
            apk = uploadApk(verCode = 20, verName = "2.0"),
            checkExist = checkExistResponse(
                originFixed = null,
                versions = listOf(AppVersion("app-1", 10, 10, "1.0", 23, sameEdition = true)),
            ),
            screenshots = emptyList(),
            category = toolsCategoryItem,
            whatsNew = "Bug fixes",
            description = longDescription,
            exclusive = false,
            origin = Origin.MIRROR,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
            baseVersion = null,
            isUpdateMode = true,
            listingExpanded = true,
            prefillVersionName = "1.0",
            prefillVersionCode = 10,
            sameEdition = true,
        )

        assertEquals(1, items.filterIsInstance<WhatsNewItem>().size)
        assertTrue(items.filterIsInstance<PrefillVersionItem>().isEmpty())
        assertTrue(items.filterIsInstance<ListingToggleItem>().single().expanded)
        assertEquals(1, items.filterIsInstance<OtherVersionsItem>().size)
        assertEquals(1, items.filterIsInstance<ScreenshotsItem>().size)
        assertEquals(1, items.filterIsInstance<OriginItem>().size)
        assertEquals(1, items.filterIsInstance<SelectCategoryItem>().size)
        assertEquals(1, items.filterIsInstance<DescriptionItem>().size)
        assertEquals(1, items.filterIsInstance<ExclusiveItem>().size)
        assertEquals(1, items.filterIsInstance<OpenSourceItem>().size)
    }

    @Test
    fun `wrong package in base version flow shows error and hides form and submit`() {
        val converter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl())
        val items = converter.convert(
            pkg = uploadPkg("com.other.app"),
            apk = uploadApk(verCode = 20, verName = "2.0"),
            checkExist = null,
            screenshots = emptyList(),
            category = toolsCategoryItem,
            whatsNew = "",
            description = longDescription,
            exclusive = false,
            origin = Origin.OWN,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
            baseVersion = baseVersion(packageName = "com.example.app"),
            isUpdateMode = true,
            listingExpanded = false,
            prefillVersionName = "1.0",
            prefillVersionCode = 10,
            sameEdition = null,
        )

        val errors = items.filterIsInstance<NoticeItem>().filter { it.type == NoticeType.ERROR }
        assertEquals(1, errors.size)
        assertEquals("wrong:com.other.app:com.example.app", errors.single().text)
        assertTrue(items.filterIsInstance<SubmitItem>().isEmpty())
        assertTrue(items.filterIsInstance<WhatsNewItem>().isEmpty())
    }

    @Test
    fun `different signing key and non-higher version code emit warnings without blocking submit`() {
        val converter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl())
        val items = converter.convert(
            pkg = uploadPkg("com.example.app"),
            apk = uploadApk(verCode = 10, verName = "1.0"),
            checkExist = checkExistResponse(originFixed = Origin.MIRROR),
            screenshots = emptyList(),
            category = toolsCategoryItem,
            whatsNew = "",
            description = longDescription,
            exclusive = false,
            origin = Origin.MIRROR,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
            baseVersion = baseVersion(packageName = "com.example.app", verCode = 10, verName = "1.0"),
            isUpdateMode = true,
            listingExpanded = false,
            prefillVersionName = "1.0",
            prefillVersionCode = 10,
            sameEdition = false,
        )

        val warnings = items.filterIsInstance<NoticeItem>().filter { it.type == NoticeType.WARNING }
        assertEquals(listOf("diff_key:1.0", "not_higher:10:1.0:10"), warnings.map { it.text })
        assertTrue(items.filterIsInstance<SubmitItem>().single().enabled)
    }

    @Test
    fun `originFixed mirror hides origin picker and resolves origin to mirror`() {
        val converter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl())
        val response = checkExistResponse(originFixed = Origin.MIRROR)

        val items = converter.convert(
            pkg = uploadPkg("com.example.app"),
            apk = uploadApk(verCode = 20, verName = "2.0"),
            checkExist = response,
            screenshots = emptyList(),
            category = toolsCategoryItem,
            whatsNew = "",
            description = longDescription,
            exclusive = false,
            origin = Origin.MIRROR,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
            baseVersion = null,
            isUpdateMode = false,
            listingExpanded = true,
        )

        assertTrue(items.filterIsInstance<OriginItem>().isEmpty())
        assertEquals(Origin.MIRROR, response.resolveOrigin(null))
        assertEquals(Origin.MIRROR, response.resolveOrigin(Origin.MOD))
    }

    @Test
    fun `base version before apk selection shows update banner and disabled publish version button`() {
        val converter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl())
        val items = converter.convert(
            pkg = null,
            apk = null,
            checkExist = null,
            screenshots = emptyList(),
            category = toolsCategoryItem,
            whatsNew = "",
            description = longDescription,
            exclusive = false,
            origin = Origin.OWN,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
            baseVersion = baseVersion(packageName = "com.example.app", label = "Demo App", verName = "1.2"),
            isUpdateMode = true,
            listingExpanded = false,
            prefillVersionName = "1.2",
            prefillVersionCode = 12,
        )

        assertEquals(1, items.filterIsInstance<SelectAppItem>().size)
        val banner = items.filterIsInstance<NoticeItem>().single { it.type == NoticeType.INFO }
        assertEquals("banner:Demo App:1.2", banner.text)
        val submit = items.filterIsInstance<SubmitItem>().single()
        assertTrue(submit.updateMode)
        assertFalse(submit.enabled)
    }

    // --- Presenter tests ---------------------------------------------

    @Test
    fun `presenter launched with baseVersion sets title, blocks mismatched package, and submits inherited listing`() {
        val harness = PresenterHarness(
            baseVersion = baseVersion(
                packageName = "com.example.app",
                verName = "1.0",
                verCode = 10,
                certSha256 = "cert-aaa",
                description = longDescription,
                origin = Origin.OWN,
                sourceUrl = "https://github.com/example/app",
                screenshots = listOf(sampleScreenshot),
            ),
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(originFixed = Origin.OWN),
        )
        harness.attach()

        assertTrue(harness.view.newVersionTitleSet)
        assertFalse(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)

        // Mismatched package should not hit checkExist.
        harness.presenter.onAppSelected(uploadPkg("com.wrong.pkg"), uploadApk(verCode = 20, verName = "2.0"))
        assertEquals(0, harness.interactor.checkExistCalls.size)
        assertEquals(1, harness.adapter.items.filterIsInstance<NoticeItem>().count { it.type == NoticeType.ERROR })

        // Matching package runs inspectApk + checkExist with certSha256 and stays collapsed.
        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))
        assertEquals(1, harness.interactor.checkExistCalls.size)
        assertEquals("cert-aaa", harness.interactor.checkExistCalls.single().certSha256)
        assertFalse(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)

        harness.presenter.onWhatsNewChanged("Faster startup")
        harness.presenter.onSubmitClick()

        val started = harness.router.startedUploads.single()
        assertEquals("Faster startup", started.whatsNew)
        assertEquals(longDescription, started.description)
        assertEquals(toolsCategoryItem, started.category)
        assertEquals(Origin.OWN, started.origin)
        assertEquals("https://github.com/example/app", started.sourceUrl)
        assertTrue(started.openSource)
    }

    @Test
    fun `presenter launched with baseVersion detects different signing key against baseVersion cert`() {
        val harness = PresenterHarness(
            baseVersion = baseVersion(
                packageName = "com.example.app",
                verName = "1.0",
                verCode = 10,
                certSha256 = "cert-aaa",
                description = longDescription,
                origin = Origin.MIRROR,
            ),
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-bbb"),
            checkExistResponse = checkExistResponse(originFixed = null),
        )
        harness.attach()

        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))

        val warnings = harness.adapter.items.filterIsInstance<NoticeItem>().filter { it.type == NoticeType.WARNING }
        assertEquals(listOf("diff_key:1.0"), warnings.map { it.text })
    }

    @Test
    fun `presenter restores baseVersion compact mode after discarding an already-uploaded apk`() {
        val harness = PresenterHarness(
            baseVersion = baseVersion(
                packageName = "com.example.app",
                verName = "1.0",
                verCode = 10,
                description = longDescription,
                origin = Origin.OWN,
            ),
            fingerprint = ApkFingerprint(sha1 = "sha1-existing", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(
                file = existingAppEntity(),
                meta = Meta(
                    category = toolsCategory,
                    whatsNew = "Existing changelog",
                    description = "Existing build description",
                    exclusive = true,
                    openSource = false,
                    sourceUrl = null,
                    screenshots = null,
                    time = 0L,
                    rateCount = 0,
                    rating = 0f,
                    scores = null,
                    origin = Origin.MIRROR,
                ),
            ),
        )
        harness.attach()

        // Selecting an already-uploaded APK enters edit mode.
        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 10, verName = "1.0"))
        assertTrue(harness.adapter.items.filterIsInstance<SubmitItem>().single().editMode)
        assertTrue(harness.adapter.items.filterIsInstance<ListingToggleItem>().isEmpty())

        // Discarding restores compact update mode with baseVersion's listing and blank whatsNew.
        harness.presenter.onDiscardClick()
        val toggle = harness.adapter.items.filterIsInstance<ListingToggleItem>().single()
        assertFalse(toggle.expanded)
        assertEquals("", harness.adapter.items.filterIsInstance<WhatsNewItem>().single().text)
        assertTrue(harness.adapter.items.filterIsInstance<SubmitItem>().single().updateMode)
    }

    @Test
    fun `general upload auto-applies server prefill and collapses listing when complete`() {
        val harness = PresenterHarness(
            baseVersion = null,
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(
                originFixed = Origin.OWN,
                prefill = AppPrefill(
                    appId = "app-1",
                    verName = "1.5",
                    verCode = 15,
                    label = "Demo App",
                    icon = null,
                    sameEdition = true,
                    category = toolsCategory,
                    description = longDescription,
                    sourceUrl = "https://example.org/repo",
                    exclusive = true,
                    origin = Origin.OWN,
                    screenshots = listOf(sampleScreenshot),
                ),
            ),
        )
        harness.attach()
        assertFalse(harness.view.newVersionTitleSet)

        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))

        assertTrue(harness.view.newVersionTitleSet)
        assertEquals("cert-aaa", harness.interactor.checkExistCalls.single().certSha256)
        val toggle = harness.adapter.items.filterIsInstance<ListingToggleItem>().single()
        assertFalse(toggle.expanded)
        assertEquals("summary:1.5|Tools|1", toggle.summary)

        // Toggling expands and collapses the listing section.
        harness.presenter.onToggleListingClick()
        assertTrue(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)
        assertEquals(1, harness.adapter.items.filterIsInstance<DescriptionItem>().size)

        harness.presenter.onToggleListingClick()
        assertFalse(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)
        assertTrue(harness.adapter.items.filterIsInstance<DescriptionItem>().isEmpty())

        // Discarding resets toolbar title back to default.
        harness.presenter.onDiscardClick()
        assertFalse(harness.view.newVersionTitleSet)
    }

    @Test
    fun `general upload auto-expands listing when server prefill has incomplete required fields`() {
        val harness = PresenterHarness(
            baseVersion = null,
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(
                originFixed = null,
                prefill = AppPrefill(
                    appId = "app-1",
                    verName = "1.5",
                    verCode = 15,
                    label = "Demo App",
                    icon = null,
                    sameEdition = true,
                    category = null,
                    description = "Too short",
                    sourceUrl = null,
                    exclusive = false,
                    origin = null,
                    screenshots = emptyList(),
                ),
            ),
        )
        harness.attach()

        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))

        assertTrue(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)
        assertEquals(1, harness.adapter.items.filterIsInstance<DescriptionItem>().size)
    }

    @Test
    fun `submit auto-expands collapsed listing when validation fails`() {
        val harness = PresenterHarness(
            baseVersion = baseVersion(
                packageName = "com.example.app",
                verName = "1.0",
                verCode = 10,
                description = "Too short",
                origin = Origin.OWN,
            ),
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(originFixed = Origin.OWN),
        )
        harness.attach()
        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))
        // Manually collapse to simulate user collapsing an incomplete listing before hitting submit.
        harness.presenter.onToggleListingClick()
        assertFalse(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)

        harness.presenter.onSubmitClick()

        assertTrue(harness.router.startedUploads.isEmpty())
        assertTrue(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)
        assertTrue(harness.adapter.items.filterIsInstance<DescriptionItem>().single().errorMinLength)
        assertTrue(harness.view.scrolledToTop)
    }

    @Test
    fun `own prefill without screenshots auto-expands listing and blocks submit until screenshot is added`() {
        val harness = PresenterHarness(
            baseVersion = null,
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(
                originFixed = Origin.OWN,
                prefill = AppPrefill(
                    appId = "app-1",
                    verName = "1.5",
                    verCode = 15,
                    label = "Demo App",
                    icon = null,
                    sameEdition = true,
                    category = toolsCategory,
                    description = longDescription,
                    sourceUrl = null,
                    exclusive = false,
                    origin = Origin.OWN,
                    screenshots = emptyList(),
                ),
            ),
        )
        harness.attach()
        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))

        assertTrue(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)
        val beforeSubmit = harness.adapter.items.filterIsInstance<ScreenshotsItem>().single()
        assertTrue(beforeSubmit.required)
        assertFalse(beforeSubmit.errorRequiredField)

        harness.presenter.onSubmitClick()
        assertTrue(harness.router.startedUploads.isEmpty())
        val afterSubmit = harness.adapter.items.filterIsInstance<ScreenshotsItem>().single()
        assertTrue(afterSubmit.errorRequiredField)
        assertTrue(afterSubmit.items.filterIsInstance<ScreenAppendItem>().single().errorRequiredField)

        harness.presenter.onImagesSelected(
            listOf(UploadScreenshot(null, TestUri(), TestUri(), 1080, 1920))
        )
        val afterAdd = harness.adapter.items.filterIsInstance<ScreenshotsItem>().single()
        assertFalse(afterAdd.errorRequiredField)

        harness.presenter.onSubmitClick()
        assertEquals(1, harness.router.startedUploads.size)
        assertEquals(1, harness.router.startedUploads.single().screenshots.size)
    }

    @Test
    fun `own edit mode requires screenshot when screenshots are empty`() {
        val harness = PresenterHarness(
            baseVersion = null,
            fingerprint = ApkFingerprint(sha1 = "sha1-existing", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(
                file = existingAppEntity(),
                meta = Meta(
                    category = toolsCategory,
                    whatsNew = "",
                    description = longDescription,
                    exclusive = false,
                    openSource = false,
                    sourceUrl = null,
                    screenshots = emptyList(),
                    time = 0L,
                    rateCount = 0,
                    rating = 0f,
                    scores = null,
                    origin = Origin.OWN,
                ),
            ),
        )
        harness.attach()
        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 10, verName = "1.0"))

        harness.presenter.onSubmitClick()
        assertTrue(harness.router.startedUploads.isEmpty())
        assertTrue(harness.adapter.items.filterIsInstance<ScreenshotsItem>().single().errorRequiredField)
    }

    @Test
    fun `mirror upload allows submitting without screenshots`() {
        val harness = PresenterHarness(
            baseVersion = baseVersion(
                packageName = "com.example.app",
                verName = "1.0",
                verCode = 10,
                description = longDescription,
                origin = Origin.MIRROR,
                screenshots = emptyList(),
            ),
            fingerprint = ApkFingerprint(sha1 = "sha1-v2", certSha256 = "cert-aaa"),
            checkExistResponse = checkExistResponse(originFixed = Origin.MIRROR),
        )
        harness.attach()
        harness.presenter.onAppSelected(uploadPkg("com.example.app"), uploadApk(verCode = 20, verName = "2.0"))

        assertFalse(harness.adapter.items.filterIsInstance<ListingToggleItem>().single().expanded)
        harness.presenter.onSubmitClick()
        assertEquals(1, harness.router.startedUploads.size)
    }

    // --- Helpers -----------------------------------------------------

    private fun uploadPkg(packageName: String) = UploadPackage(
        uniqueId = "id-$packageName",
        sha1 = null,
        packageName = packageName,
        size = 1024L,
    )

    @Suppress("DEPRECATION")
    private fun uploadApk(verCode: Int, verName: String): UploadApk {
        val info = PackageInfo().apply {
            versionCode = verCode
            versionName = verName
        }
        return UploadApk(
            path = "/tmp/app.apk",
            version = verName,
            size = 1024L,
            packageInfo = info,
        )
    }

    private fun baseVersion(
        packageName: String,
        label: String = "Demo App",
        verName: String = "1.0",
        verCode: Int = 10,
        certSha256: String? = null,
        description: String = longDescription,
        origin: String? = Origin.OWN,
        sourceUrl: String? = null,
        screenshots: List<Screenshot> = emptyList(),
    ) = UploadBaseVersion(
        appId = "app-1",
        packageName = packageName,
        label = label,
        verName = verName,
        verCode = verCode,
        certSha256 = certSha256,
        meta = Meta(
            category = toolsCategory,
            whatsNew = "Old changelog that must not be copied",
            description = description,
            exclusive = false,
            openSource = !sourceUrl.isNullOrEmpty(),
            sourceUrl = sourceUrl,
            screenshots = screenshots,
            time = 0L,
            rateCount = 0,
            rating = 0f,
            scores = null,
            origin = origin,
        ),
    )

    private fun checkExistResponse(
        file: AppEntity? = null,
        meta: Meta? = null,
        prefill: AppPrefill? = null,
        versions: List<AppVersion>? = null,
        originFixed: String? = null,
        ownDenied: String? = null,
    ) = CheckExistResponse(
        info = null,
        warning = null,
        error = null,
        file = file,
        meta = meta,
        prefill = prefill,
        versions = versions,
        maxFileSize = null,
        originFixed = originFixed,
        ownDenied = ownDenied,
    )

    private fun existingAppEntity() = AppEntity(
        appId = "app-existing",
        packageName = "com.example.app",
        icon = null,
        title = "Demo App",
        verName = "1.0",
        verCode = 10,
        time = 0L,
        size = 1024L,
        rating = 0f,
        downloads = 0,
        status = 0,
        category = null,
        exclusive = false,
        sourceUrl = null,
        abi = null,
    )

    private fun fakeResources() = object : UploadResourceProvider {
        override fun shareTitle() = ""
        override fun formatShareText(url: String, defaultLabel: String?, labels: Map<String, String>?, size: Long) = ""
        override fun formatVersion(version: AppVersion) = "${version.verName} (${version.verCode})"
        override fun createTopicError() = ""
        override fun moderationNotice(bypassModerationCapability: Capability?): String? = null
        override fun formatUpdateBanner(label: String, version: String) = "banner:$label:$version"
        override fun formatListingSummary(version: String?, categoryTitle: String?, screenshotsCount: Int) =
            "summary:${version.orEmpty()}|${categoryTitle.orEmpty()}|$screenshotsCount"
        override fun formatWrongPackage(actualPackage: String, expectedPackage: String) =
            "wrong:$actualPackage:$expectedPackage"
        override fun formatDifferentSigningKey(baseVersion: String) = "diff_key:$baseVersion"
        override fun formatVersionNotHigher(newCode: Int, baseVersion: String, baseCode: Int) =
            "not_higher:$newCode:$baseVersion:$baseCode"
    }

    private inner class PresenterHarness(
        baseVersion: UploadBaseVersion?,
        fingerprint: ApkFingerprint,
        checkExistResponse: CheckExistResponse,
    ) {
        val view = FakeUploadView()
        val router = FakeUploadRouter()
        val adapter = FakeAdapterPresenter()
        val interactor = FakeUploadInteractor(fingerprint, checkExistResponse)

        val presenter = UploadPresenterImpl(
            startPackage = null,
            startApkInfo = null,
            startInfo = null,
            baseVersion = baseVersion,
            bananalytics = noopProxy(),
            interactor = interactor,
            categoriesInteractor = object : CategoriesInteractor {
                override fun getCategories(): Single<List<Category>> = Single.just(listOf(toolsCategory))
            },
            categoryConverter = CategoryConverterImpl(Locale.ENGLISH),
            uploadConverter = UploadConverterImpl(fakeResources(), DescriptionValidatorImpl()),
            descriptionValidator = DescriptionValidatorImpl(),
            adapterPresenter = Lazy { adapter },
            uploadManager = object : UploadManager {
                override fun status(id: String): Observable<UploadState> =
                    Observable.just(UploadState(status = UploadStatus.IDLE))
                override fun upload(id: String, pkg: UploadPackage, apk: UploadApk?, info: UploadInfo) = Unit
                override fun cancel(id: String) = Unit
            },
            packageInfoProvider = noopProxy(),
            preferences = object : UploadPreferencesProvider {
                override fun isDarkTheme() = false
                override fun isAgreementAccepted() = true
                override fun setAgreementAccepted(value: Boolean) = Unit
            },
            capabilitiesProvider = object : UserCapabilitiesProvider {
                override fun getCapabilities(): Map<String, Capability>? = null
                override fun observeCapabilities(): Observable<Map<String, Capability>> = Observable.never()
                override fun setCapabilities(capabilities: Map<String, Capability>?) = Unit
                override fun clear() = Unit
            },
            schedulers = object : SchedulersFactory {
                override fun io(): Scheduler = Schedulers.trampoline()
                override fun mainThread(): Scheduler = Schedulers.trampoline()
            },
            state = null,
            uriParser = { TestUri() },
        )

        fun attach() {
            presenter.attachRouter(router)
            presenter.attachView(view)
        }
    }

    private data class CheckExistCall(
        val sha1: String,
        val packageName: String,
        val size: Long,
        val certSha256: String?,
    )

    private class FakeUploadInteractor(
        private val fingerprint: ApkFingerprint,
        private val response: CheckExistResponse,
    ) : UploadInteractor {
        val checkExistCalls = mutableListOf<CheckExistCall>()

        override fun calculateSha1(file: String): Observable<String> = Observable.just(fingerprint.sha1)

        override fun inspectApk(file: String): Observable<ApkFingerprint> = Observable.just(fingerprint)

        override fun checkExist(
            sha1: String,
            packageName: String,
            size: Long,
            certSha256: String?,
        ): Observable<CheckExistResponse> {
            checkExistCalls += CheckExistCall(sha1, packageName, size, certSha256)
            return Observable.just(response)
        }

        override fun loadVersionMeta(appId: String): Observable<Details> = Observable.never()

        override fun uriToFile(uri: Uri): Observable<File> = Observable.never()
    }

    private class FakeAdapterPresenter : AdapterPresenter {
        var items: List<Item> = emptyList()
            private set

        override fun onDataSourceChanged(items: List<Item>) {
            this.items = items.toList()
        }

        override fun getItemCount(): Int = items.size
        override fun getItem(position: Int): Item = items[position]
        override fun getItemId(position: Int): Long = items[position].id
        override fun getItemViewType(position: Int): Int = 0
    }

    private class FakeUploadView : UploadView {
        var newVersionTitleSet = false
        var scrolledToTop = false

        override fun showProgress() = Unit
        override fun showContent() = Unit
        override fun contentUpdated() = Unit
        override fun showError() = Unit
        override fun hideError() = Unit
        override fun showUnauthorizedError() = Unit
        override fun showAgreementError() = Unit
        override fun showCategories(items: List<CategoryItem>) = Unit
        override fun showVersionsDialog(items: List<VersionItem>) = Unit
        override fun showUploadDialog() = Unit
        override fun showUploadProgress() = Unit
        override fun resetUploadProgress() = Unit
        override fun setAppIcon(url: String?) = Unit
        override fun setUploadProgress(value: Int) = Unit
        override fun scrollToTop() {
            scrolledToTop = true
        }
        override fun setNewVersionTitle() {
            newVersionTitleSet = true
        }
        override fun setDefaultTitle() {
            newVersionTitleSet = false
        }
        override fun navigationClicks(): Observable<Unit> = Observable.never()
        override fun retryClicks(): Observable<Unit> = Observable.never()
        override fun categorySelectedClicks(): Observable<CategoryItem> = Observable.never()
        override fun categoryClearedClicks(): Observable<Unit> = Observable.never()
        override fun versionClicks(): Observable<VersionItem> = Observable.never()
        override fun cancelClicks(): Observable<Unit> = Observable.never()
        override fun loginClicks(): Observable<Unit> = Observable.never()
        override fun pickAppClicks(): Observable<Int> = Observable.never()
    }

    private class FakeUploadRouter : UploadPresenter.UploadRouter {
        val startedUploads = mutableListOf<UploadInfo>()

        override fun openApkPicker() = Unit
        override fun openInstalledPicker() = Unit
        override fun openDetailsScreen(appId: String, label: String?, isFinish: Boolean) = Unit
        override fun startUpload(pkg: UploadPackage, apk: UploadApk?, info: UploadInfo) {
            startedUploads += info
        }
        override fun openLoginScreen() = Unit
        override fun openImagePicker() = Unit
        override fun openGallery(items: List<GalleryItem>, current: Int) = Unit
        override fun openAgreementScreen() = Unit
        override fun leaveScreen() = Unit
        override fun hideKeyboard() = Unit
    }

    private inline fun <reified T : Any> noopProxy(): T = requireNotNull(
        T::class.java.cast(
            Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, _, _ -> null }
        )
    )
}
