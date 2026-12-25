package com.tomclaw.appsend.screen.upload

import android.net.Uri
import android.os.Bundle
import androidx.core.net.toUri
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.Item
import com.tomclaw.appsend.categories.CategoriesInteractor
import com.tomclaw.appsend.categories.Category
import com.tomclaw.appsend.categories.CategoryConverter
import com.tomclaw.appsend.categories.CategoryItem
import com.tomclaw.appsend.core.PackageInfoProvider
import com.tomclaw.appsend.core.permissions.CapabilityAction
import com.tomclaw.appsend.core.permissions.UserCapabilitiesProvider
import com.tomclaw.appsend.screen.gallery.GalleryItem
import com.tomclaw.appsend.screen.upload.adapter.ItemListener
import com.tomclaw.appsend.screen.upload.adapter.other_versions.VersionItem
import com.tomclaw.appsend.screen.upload.adapter.screen_image.ScreenImageItem
import com.tomclaw.appsend.screen.upload.api.AppPrefill
import com.tomclaw.appsend.screen.upload.api.CheckExistResponse
import com.tomclaw.appsend.screen.upload.dto.UploadBaseVersion
import com.tomclaw.appsend.screen.upload.dto.UploadScreenshot
import com.tomclaw.appsend.upload.UploadApk
import com.tomclaw.appsend.upload.UploadInfo
import com.tomclaw.appsend.upload.UploadManager
import com.tomclaw.appsend.upload.UploadPackage
import com.tomclaw.appsend.upload.UploadStatus
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.appsend.util.createApkIconURI
import com.tomclaw.appsend.util.filterUnauthorizedErrors
import com.tomclaw.appsend.util.getParcelableArrayListCompat
import com.tomclaw.appsend.util.getParcelableCompat
import com.tomclaw.appsend.util.retryWhenNonAuthErrors
import com.tomclaw.bananalytics.Bananalytics
import com.tomclaw.bananalytics.api.BreadcrumbCategory
import dagger.Lazy
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.kotlin.plusAssign

interface UploadPresenter : ItemListener {

    fun attachView(view: UploadView)

    fun detachView()

    fun attachRouter(router: UploadRouter)

    fun detachRouter()

    fun saveState(): Bundle

    fun onAppSelected(pkg: UploadPackage, apk: UploadApk)

    fun onFileSelected(uri: Uri)

    fun onAuthorized()

    fun onImagesSelected(images: List<UploadScreenshot>)

    fun onAgreementAccepted()

    fun onAgreementDeclined()

    fun onBackPressed()

    interface UploadRouter {

        fun openApkPicker()

        fun openInstalledPicker()

        fun openDetailsScreen(appId: String, label: String?, isFinish: Boolean)

        fun startUpload(pkg: UploadPackage, apk: UploadApk?, info: UploadInfo)

        fun openLoginScreen()

        fun openImagePicker()

        fun openGallery(items: List<GalleryItem>, current: Int)

        fun openAgreementScreen()

        fun leaveScreen()

        fun hideKeyboard()

    }

}

class UploadPresenterImpl(
    startPackage: UploadPackage?,
    startApkInfo: UploadApk?,
    startInfo: UploadInfo?,
    private val baseVersion: UploadBaseVersion? = null,
    private val bananalytics: Bananalytics,
    private val interactor: UploadInteractor,
    private val categoriesInteractor: CategoriesInteractor,
    private val categoryConverter: CategoryConverter,
    private val uploadConverter: UploadConverter,
    private val descriptionValidator: DescriptionValidator,
    private val adapterPresenter: Lazy<AdapterPresenter>,
    private val uploadManager: UploadManager,
    private val packageInfoProvider: PackageInfoProvider,
    private val preferences: UploadPreferencesProvider,
    private val capabilitiesProvider: UserCapabilitiesProvider,
    private val schedulers: SchedulersFactory,
    state: Bundle?
) : UploadPresenter {

    private var view: UploadView? = null
    private var router: UploadPresenter.UploadRouter? = null

    private var pkg: UploadPackage? = state
        ?.getParcelableCompat(KEY_PACKAGE_INFO, UploadPackage::class.java)
        ?: startPackage
    private var apk: UploadApk? = state
        ?.getParcelableCompat(KEY_APK_INFO, UploadApk::class.java)
        ?: startApkInfo
    private var checkExist: CheckExistResponse? = state
        ?.getParcelableCompat(KEY_CHECK_EXIST, CheckExistResponse::class.java)
        ?: startInfo?.checkExist
    private var screenshots: ArrayList<UploadScreenshot> = state
        ?.getParcelableArrayListCompat(KEY_SCREENSHOTS, UploadScreenshot::class.java)
        ?: ArrayList(startInfo?.screenshots ?: baseVersion?.meta?.screenshots?.map {
            UploadScreenshot(
                it.scrId,
                it.original.toUri(),
                it.preview.toUri(),
                it.width,
                it.height
            )
        } ?: emptyList())
    private var category: CategoryItem? =
        state?.getParcelableCompat(KEY_CATEGORY_ID, CategoryItem::class.java)
            ?: startInfo?.category
            ?: baseVersion?.meta?.category?.let { categoryConverter.convert(it) }
    private var whatsNew: String = state?.getString(KEY_WHATS_NEW) ?: startInfo?.whatsNew.orEmpty()
    private var description: String =
        state?.getString(KEY_DESCRIPTION)
            ?: startInfo?.description
            ?: baseVersion?.meta?.description.orEmpty()
    private var exclusive: Boolean =
        (state?.getBoolean(KEY_EXCLUSIVE) ?: startInfo?.exclusive ?: baseVersion?.meta?.exclusive) == true
    private var origin: String? =
        state?.getString(KEY_ORIGIN) ?: startInfo?.origin ?: baseVersion?.meta?.origin
    private var openSource: Boolean =
        (state?.getBoolean(KEY_OPEN_SOURCE)
            ?: startInfo?.openSource
            ?: baseVersion?.meta?.let { it.openSource ?: !it.sourceUrl.isNullOrEmpty() }) == true
    private var sourceUrl: String =
        state?.getString(KEY_SOURCE_URL)
            ?: startInfo?.sourceUrl
            ?: baseVersion?.meta?.sourceUrl.orEmpty()
    private var highlightErrors: Boolean = state?.getBoolean(KEY_HIGHLIGHT_ERRORS) == true
    private var selectedPrefillVersion: VersionItem? =
        state?.getParcelableCompat(KEY_PREFILL_VERSION, VersionItem::class.java)
    private var isUpdateMode: Boolean =
        state?.getBoolean(KEY_IS_UPDATE_MODE) ?: (baseVersion != null)
    private var listingExpanded: Boolean =
        state?.getBoolean(KEY_LISTING_EXPANDED) ?: (baseVersion == null)
    private var prefillVersionName: String? =
        state?.getString(KEY_PREFILL_VERSION_NAME) ?: baseVersion?.verName
    private var prefillVersionCode: Int? =
        if (state != null && state.containsKey(KEY_PREFILL_VERSION_CODE)) {
            state.getInt(KEY_PREFILL_VERSION_CODE)
        } else {
            baseVersion?.verCode
        }
    private var apkCertSha256: String? = state?.getString(KEY_APK_CERT_SHA256)
    private var sameEdition: Boolean? =
        if (state != null && state.containsKey(KEY_SAME_EDITION)) {
            state.getBoolean(KEY_SAME_EDITION)
        } else {
            null
        }
    private var isPrefillLoading: Boolean = false

    private val items = ArrayList<Item>()

    private val subscriptions = CompositeDisposable()
    private val statusSubscription = CompositeDisposable()

    override fun attachView(view: UploadView) {
        this.view = view
        if (isUpdateMode) {
            view.setNewVersionTitle()
        } else {
            view.setDefaultTitle()
        }

        subscriptions += view.navigationClicks().subscribe { onBackPressed() }
        subscriptions += view.retryClicks().subscribe {
            view.hideError()
            if (!startUpload()) {
                view.showContent()
                invalidate()
            }
        }
        subscriptions += view.categorySelectedClicks().subscribe { categoryItem ->
            onCategorySelected(categoryItem)
        }
        subscriptions += view.categoryClearedClicks().subscribe {
            onCategorySelected()
        }
        subscriptions += view.versionClicks().subscribe { versionItem ->
            router?.openDetailsScreen(
                appId = versionItem.appId,
                label = versionItem.title,
                isFinish = false
            )
        }
        subscriptions += view.cancelClicks().subscribe {
            pkg?.uniqueId?.let { uniqueId ->
                uploadManager.cancel(uniqueId)
            }
        }
        subscriptions += view.loginClicks().subscribe {
            router?.openLoginScreen()
        }
        subscriptions += view.pickAppClicks().subscribe { menu ->
            when (menu) {
                MENU_APK -> router?.openApkPicker()
                MENU_INSTALLED -> router?.openInstalledPicker()
            }
        }

        invalidate()
    }

    override fun detachView() {
        subscriptions.clear()
        statusSubscription.clear()
        this.view = null
    }

    override fun attachRouter(router: UploadPresenter.UploadRouter) {
        this.router = router
    }

    override fun detachRouter() {
        this.router = null
    }

    override fun saveState() = Bundle().apply {
        putParcelable(KEY_PACKAGE_INFO, pkg)
        putParcelable(KEY_APK_INFO, apk)
        putParcelable(KEY_CHECK_EXIST, checkExist)
        putParcelableArrayList(KEY_SCREENSHOTS, screenshots)
        putParcelable(KEY_CATEGORY_ID, category)
        putString(KEY_WHATS_NEW, whatsNew)
        putString(KEY_DESCRIPTION, description)
        putBoolean(KEY_EXCLUSIVE, exclusive)
        putString(KEY_ORIGIN, origin)
        putBoolean(KEY_OPEN_SOURCE, openSource)
        putString(KEY_SOURCE_URL, sourceUrl)
        putBoolean(KEY_HIGHLIGHT_ERRORS, highlightErrors)
        putParcelable(KEY_PREFILL_VERSION, selectedPrefillVersion)
        putBoolean(KEY_IS_UPDATE_MODE, isUpdateMode)
        putBoolean(KEY_LISTING_EXPANDED, listingExpanded)
        putString(KEY_PREFILL_VERSION_NAME, prefillVersionName)
        prefillVersionCode?.let { putInt(KEY_PREFILL_VERSION_CODE, it) }
        putString(KEY_APK_CERT_SHA256, apkCertSha256)
        sameEdition?.let { putBoolean(KEY_SAME_EDITION, it) }
    }

    override fun onAppSelected(pkg: UploadPackage, apk: UploadApk) {
        onPackageChanged(pkg, apk)
    }

    override fun onFileSelected(uri: Uri) {
        subscriptions += interactor
            .uriToFile(uri)
            .observeOn(schedulers.mainThread())
            .subscribe(
                { file ->
                    packageInfoProvider.getPackageInfo(file.absolutePath)?.let { packageInfo ->
                        onAppSelected(
                            pkg = UploadPackage(
                                uniqueId = file.path,
                                sha1 = null,
                                packageName = packageInfo.packageName,
                                size = file.length()
                            ),
                            apk = UploadApk(
                                path = file.path,
                                version = packageInfo.versionName.orEmpty(),
                                size = file.length(),
                                packageInfo = packageInfo
                            ),
                        )
                    }
                },
                { }
            )
    }

    override fun onAuthorized() {
        invalidate()
    }

    override fun onImagesSelected(images: List<UploadScreenshot>) {
        screenshots = ArrayList((screenshots + images).distinctBy { it.original })
        bindForm()
    }

    override fun onAgreementAccepted() {
        preferences.setAgreementAccepted(value = true)
        startUpload()
    }

    override fun onAgreementDeclined() {
        preferences.setAgreementAccepted(value = false)
        view?.showAgreementError()
    }

    override fun onDiscardClick() {
        onPackageChanged(pkg = null, apk = null)
    }

    override fun onToggleListingClick() {
        listingExpanded = !listingExpanded
        bindForm()
    }

    override fun onBackPressed() {
        router?.leaveScreen()
    }

    private fun checkAppUploaded() {
        val pkg = pkg ?: return
        val apk = apk

        // When updating a specific app, block a mismatched package locally
        // before hitting check_exist.
        if (baseVersion != null && pkg.packageName != baseVersion.packageName) {
            bindForm()
            return
        }

        val fingerprintObserver = if (pkg.sha1 != null) {
            Single.create { it.onSuccess(ApkFingerprint(sha1 = pkg.sha1, certSha256 = null)) }.toObservable()
        } else if (apk != null) {
            interactor.inspectApk(apk.path)
        } else {
            subscribeStatusChange(pkg)
            return
        }

        subscriptions += fingerprintObserver
            .flatMap { fp ->
                apkCertSha256 = fp.certSha256
                interactor.checkExist(fp.sha1, pkg.packageName, pkg.size, fp.certSha256)
            }
            .observeOn(schedulers.mainThread())
            .retryWhenNonAuthErrors()
            .doOnSubscribe {
                view?.hideError()
                view?.showProgress()
            }
            .doAfterTerminate {
                subscribeStatusChange(pkg)
            }
            .subscribe(
                { onCheckExistLoaded(it) },
                {
                    it.filterUnauthorizedErrors({ view?.showUnauthorizedError() }) {
                        onCheckExistError()
                    }
                }
            )
    }

    private fun onCheckExistLoaded(response: CheckExistResponse) {
        this.checkExist = response
        if (response.file != null) {
            isUpdateMode = false
            listingExpanded = true
            response.meta?.let { meta ->
                this.screenshots = meta.screenshots?.map {
                    UploadScreenshot(
                        it.scrId,
                        it.original.toUri(),
                        it.preview.toUri(),
                        it.width,
                        it.height
                    )
                }?.let { ArrayList(it) } ?: ArrayList()
                this.category = meta.category?.let { categoryConverter.convert(it) } ?: this.category
                this.whatsNew = meta.whatsNew.orEmpty()
                this.description = meta.description.orEmpty()
                this.exclusive = meta.exclusive == true
                // This very build: whatever it declares is the answer to keep.
                this.origin = meta.origin
                this.openSource = meta.openSource ?: !meta.sourceUrl.isNullOrEmpty()
                this.sourceUrl = meta.sourceUrl.orEmpty()
            }
            this.origin = response.resolveOrigin(origin)
        } else if (baseVersion != null) {
            isUpdateMode = true
            prefillVersionName = baseVersion.verName
            prefillVersionCode = baseVersion.verCode
            sameEdition = when {
                !baseVersion.certSha256.isNullOrBlank() && !apkCertSha256.isNullOrBlank() ->
                    baseVersion.certSha256.equals(apkCertSha256, ignoreCase = true)
                else -> response.prefill?.sameEdition
            }
            this.origin = response.resolveOrigin(origin ?: response.prefill?.origin)
            listingExpanded = !isListingComplete(response)
        } else if (response.prefill != null) {
            applyAutoPrefill(response.prefill, response)
        } else {
            this.origin = response.resolveOrigin(origin)
        }
        view?.showContent()
        bindForm()
        bindUploadAppIcon()
    }

    private fun applyAutoPrefill(prefill: AppPrefill, response: CheckExistResponse) {
        this.screenshots = prefill.screenshots?.map {
            UploadScreenshot(
                it.scrId,
                it.original.toUri(),
                it.preview.toUri(),
                it.width,
                it.height
            )
        }?.let { ArrayList(it) } ?: ArrayList()
        this.category = prefill.category?.let { categoryConverter.convert(it) }
        this.description = prefill.description.orEmpty()
        this.exclusive = prefill.exclusive
        this.openSource = !prefill.sourceUrl.isNullOrEmpty()
        this.sourceUrl = prefill.sourceUrl.orEmpty()
        this.origin = response.resolveOrigin(prefill.origin)
        this.isUpdateMode = true
        this.prefillVersionName = prefill.verName
        this.prefillVersionCode = prefill.verCode
        this.sameEdition = prefill.sameEdition
        this.listingExpanded = !isListingComplete(response)
        view?.setNewVersionTitle()
    }

    private fun isListingComplete(response: CheckExistResponse? = checkExist): Boolean {
        val hasOrigin = !response?.originFixed.isNullOrBlank() || !origin.isNullOrBlank()
        return hasOrigin && category != null && descriptionValidator.isValid(description)
    }

    private fun onCheckExistError() {
        view?.showContent()
        view?.showError()
    }

    // Pushes the rebuilt list to the adapter too, without rebinding: the
    // adapter keeps its own copy, and a row scrolled off screen and back is
    // bound from it — a stale copy undid what had just been typed.
    private fun updateItems() {
        items.clear()
        items += uploadConverter.convert(
            pkg = pkg,
            apk = apk,
            checkExist = checkExist,
            screenshots = screenshots,
            category = category,
            whatsNew = whatsNew,
            description = description,
            exclusive = exclusive,
            origin = origin,
            openSource = openSource,
            sourceUrl = sourceUrl,
            highlightErrors = highlightErrors,
            selectedPrefillVersion = selectedPrefillVersion,
            bypassModerationCapability = capabilitiesProvider.getCapabilities()
                ?.get(CapabilityAction.APP_UPLOAD_BYPASS_MODERATION),
            baseVersion = baseVersion,
            isUpdateMode = isUpdateMode,
            listingExpanded = listingExpanded,
            prefillVersionName = prefillVersionName,
            prefillVersionCode = prefillVersionCode,
            sameEdition = sameEdition,
        )
        adapterPresenter.get().onDataSourceChanged(items)
    }

    private fun bindForm() {
        updateItems()
        view?.contentUpdated()
    }

    private fun bindUploadAppIcon() {
        val iconUrl = when {
            apk?.packageInfo != null -> createApkIconURI(apk?.path.orEmpty())
            checkExist?.file?.icon != null -> checkExist?.file?.icon
            else -> null
        }
        view?.setAppIcon(iconUrl)
    }

    private fun onPackageChanged(pkg: UploadPackage?, apk: UploadApk?) {
        val thisPkg = this.pkg
        val nextPkg = pkg
        val wasEditMode = checkExist?.file != null
        if (baseVersion == null) {
            if (nextPkg == null || (thisPkg != null && thisPkg.packageName != nextPkg.packageName)) {
                clearForm()
            }
        } else if (wasEditMode) {
            restoreBaseVersion(baseVersion)
        } else {
            highlightErrors = false
        }
        this.pkg = pkg
        this.apk = apk
        this.checkExist = null
        this.apkCertSha256 = null
        this.sameEdition = null
        invalidate()
    }

    private fun restoreBaseVersion(base: UploadBaseVersion) {
        screenshots = ArrayList(base.meta?.screenshots?.map {
            UploadScreenshot(
                it.scrId,
                it.original.toUri(),
                it.preview.toUri(),
                it.width,
                it.height
            )
        } ?: emptyList())
        category = base.meta?.category?.let { categoryConverter.convert(it) }
        whatsNew = ""
        description = base.meta?.description.orEmpty()
        exclusive = base.meta?.exclusive == true
        origin = base.meta?.origin
        openSource = base.meta?.let { it.openSource ?: !it.sourceUrl.isNullOrEmpty() } == true
        sourceUrl = base.meta?.sourceUrl.orEmpty()
        highlightErrors = false
        selectedPrefillVersion = null
        isUpdateMode = true
        listingExpanded = false
        prefillVersionName = base.verName
        prefillVersionCode = base.verCode
        sameEdition = null
    }

    private fun invalidate() {
        if (checkExist == null && pkg != null) {
            checkAppUploaded()
        } else {
            bindForm()
            subscribeStatusChange(pkg)
        }
    }

    private fun clearForm() {
        screenshots = ArrayList()
        category = null
        whatsNew = ""
        description = ""
        exclusive = false
        origin = null
        openSource = false
        sourceUrl = ""
        highlightErrors = false
        selectedPrefillVersion = null
        isUpdateMode = false
        listingExpanded = true
        prefillVersionName = null
        prefillVersionCode = null
        sameEdition = null
        view?.setDefaultTitle()
        bindForm()
    }

    private fun subscribeStatusChange(pkg: UploadPackage?) {
        statusSubscription.clear()
        pkg ?: return
        bindUploadAppIcon()
        statusSubscription += uploadManager.status(id = pkg.uniqueId)
            .subscribeOn(schedulers.io())
            .observeOn(schedulers.mainThread())
            .subscribe({ state ->
                when (state.status) {
                    UploadStatus.IDLE -> view?.showContent()
                    UploadStatus.COMPLETED -> {
                        if (state.result?.appId != null) {
                            router?.openDetailsScreen(
                                appId = state.result.appId,
                                label = checkExist?.file?.title.orEmpty(),
                                isFinish = true
                            )
                        } else {
                            view?.showError()
                        }
                    }

                    UploadStatus.AWAIT -> {
                        view?.resetUploadProgress()
                        view?.showUploadProgress()
                    }

                    UploadStatus.ERROR -> view?.showError()
                    UploadStatus.STARTED -> {
                        view?.showUploadProgress()
                    }

                    else -> view?.setUploadProgress(state.percent)
                }
            }, {})
    }

    override fun onSelectAppClick() {
        view?.showUploadDialog()
    }

    override fun onNoticeClick() {
        val file = checkExist?.file ?: return
        router?.openDetailsScreen(appId = file.appId, label = file.title, isFinish = false)
    }

    override fun onCategoryClick() {
        loadCategories()
    }

    override fun onWhatsNewChanged(text: String) {
        whatsNew = text
        updateItems()
    }

    override fun onDescriptionChanged(text: String) {
        description = text
        updateItems()
    }

    override fun onExclusiveChanged(value: Boolean) {
        exclusive = value
        updateItems()
    }

    override fun onOriginChanged(value: String) {
        if (value == origin) return
        origin = value
        bindForm()
    }

    override fun onOpenSourceChanged(value: Boolean, url: String) {
        openSource = value
        sourceUrl = url
        updateItems()
    }

    override fun onSubmitClick() {
        bananalytics.leaveBreadcrumb("Submit upload clicked", BreadcrumbCategory.USER_ACTION)
        highlightErrors = true
        val uploadStarted = startUpload()
        if (!uploadStarted) {
            if (isUpdateMode && !listingExpanded && !isListingComplete()) {
                listingExpanded = true
            }
            bindForm()
            view?.scrollToTop()
        }
    }

    private fun startUpload(): Boolean {
        if (!preferences.isAgreementAccepted()) {
            router?.openAgreementScreen()
            return false
        }

        val pkg = pkg ?: return false
        if (baseVersion != null && pkg.packageName != baseVersion.packageName) return false
        val category = category ?: return false
        val checkExist = checkExist ?: return false
        val effectiveOrigin = checkExist.originFixed?.takeIf { it.isNotBlank() } ?: origin ?: return false
        description.ifBlank { null } ?: return false
        if (!descriptionValidator.isValid(description)) return false

        val info = UploadInfo(
            checkExist,
            screenshots,
            category,
            description,
            whatsNew,
            exclusive,
            openSource,
            // The server reads "open source" off the link alone: a switched
            // off one must not keep sending the URL typed before.
            sourceUrl = if (openSource) sourceUrl.trim() else "",
            origin = effectiveOrigin,
        )

        router?.hideKeyboard()
        router?.startUpload(pkg, apk, info)
        return true
    }

    override fun onOtherVersionsClick(items: List<VersionItem>) {
        view?.showVersionsDialog(items)
    }

    override fun onScreenAppendClick() {
        router?.openImagePicker()
    }

    override fun onScreenshotClick(item: ScreenImageItem) {
        router?.openGallery(
            items = screenshots.map { GalleryItem(it.original, it.width, it.height) },
            current = screenshots.indexOfFirst { it.original == item.original },
        )
    }

    override fun onScreenshotDelete(item: ScreenImageItem) {
        screenshots.remove(screenshots.first { it.original == item.original })
        bindForm()
    }

    override fun onPrefillVersionSelected(version: VersionItem?) {
        if (version == null) {
            // Clear prefill - reset to empty form (but keep whatsNew as is)
            selectedPrefillVersion = null
            screenshots = ArrayList()
            category = null
            description = ""
            exclusive = false
            openSource = false
            sourceUrl = ""
            bindForm()
            return
        }

        if (isPrefillLoading) return
        isPrefillLoading = true
        selectedPrefillVersion = version

        subscriptions += interactor.loadVersionMeta(version.appId)
            .observeOn(schedulers.mainThread())
            .retryWhenNonAuthErrors()
            .doOnSubscribe { view?.showProgress() }
            .doAfterTerminate {
                isPrefillLoading = false
                view?.showContent()
            }
            .subscribe(
                { details -> onPrefillMetaLoaded(details) },
                { onPrefillMetaError() }
            )
    }

    private fun onPrefillMetaLoaded(details: com.tomclaw.appsend.screen.details.api.Details) {
        details.meta?.let { meta ->
            this.screenshots = meta.screenshots?.map {
                UploadScreenshot(
                    it.scrId,
                    it.original.toUri(),
                    it.preview.toUri(),
                    it.width,
                    it.height
                )
            }?.let { ArrayList(it) } ?: ArrayList()
            this.category = meta.category?.let { categoryConverter.convert(it) }
            // Note: whatsNew is NOT prefilled as per requirements
            // Neither is origin: it is a claim about that build, possibly by
            // another uploader, and says nothing about this one.
            this.description = meta.description.orEmpty()
            this.exclusive = meta.exclusive == true
            this.openSource = meta.openSource ?: !meta.sourceUrl.isNullOrEmpty()
            this.sourceUrl = meta.sourceUrl.orEmpty()
        }
        bindForm()
    }

    private fun onPrefillMetaError() {
        selectedPrefillVersion = null
        view?.showError()
    }

    private fun loadCategories() {
        subscriptions += categoriesInteractor.getCategories()
            .toObservable()
            .observeOn(schedulers.mainThread())
            .retryWhenNonAuthErrors()
            .subscribe(
                { onCategoriesLoaded(it) },
                { onCategoriesLoadingError() }
            )
    }

    private fun onCategoriesLoadingError() {
        view?.showError()
    }

    private fun onCategoriesLoaded(categories: List<Category>) {
        val items = categories.map { categoryConverter.convert(it) }.sortedBy { it.title }
        view?.showCategories(items)
    }

    private fun onCategorySelected(categoryItem: CategoryItem? = null) {
        category = categoryItem
        bindForm()
    }

}

private const val KEY_PACKAGE_INFO = "package_info"
private const val KEY_APK_INFO = "apk_info"
private const val KEY_CHECK_EXIST = "check_exist"
private const val KEY_SCREENSHOTS = "screenshots"
private const val KEY_CATEGORY_ID = "category"
private const val KEY_WHATS_NEW = "whats_new"
private const val KEY_DESCRIPTION = "description"
private const val KEY_EXCLUSIVE = "exclusive"
private const val KEY_ORIGIN = "origin"
private const val KEY_OPEN_SOURCE = "open_source"
private const val KEY_SOURCE_URL = "source_url"
private const val KEY_HIGHLIGHT_ERRORS = "highlight_errors"
private const val KEY_PREFILL_VERSION = "prefill_version"
private const val KEY_IS_UPDATE_MODE = "is_update_mode"
private const val KEY_LISTING_EXPANDED = "listing_expanded"
private const val KEY_PREFILL_VERSION_NAME = "prefill_version_name"
private const val KEY_PREFILL_VERSION_CODE = "prefill_version_code"
private const val KEY_APK_CERT_SHA256 = "apk_cert_sha256"
private const val KEY_SAME_EDITION = "same_edition"
