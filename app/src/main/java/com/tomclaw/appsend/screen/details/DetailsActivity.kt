package com.tomclaw.appsend.screen.details

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tomclaw.appsend.util.adapter.ItemBinder
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.SimpleRecyclerAdapter
import com.tomclaw.appsend.appComponent
import com.tomclaw.appsend.R
import com.tomclaw.appsend.core.RatingScope
import com.tomclaw.appsend.download.ApkStorage
import com.tomclaw.appsend.download.DownloadLauncher
import com.tomclaw.appsend.download.DownloadParams
import com.tomclaw.appsend.delivery.AppDelivery
import com.tomclaw.appsend.screen.auth.request_code.createRequestCodeActivityIntent
import com.tomclaw.appsend.screen.chat.createChatActivityIntent
import com.tomclaw.appsend.screen.details.di.DETAILS_ADAPTER_PRESENTER
import com.tomclaw.appsend.screen.details.di.DetailsModule
import com.tomclaw.appsend.screen.gallery.GalleryItem
import com.tomclaw.appsend.screen.gallery.createGalleryActivityIntent
import com.tomclaw.appsend.screen.home.createHomeActivityIntent
import com.tomclaw.appsend.screen.permissions.createPermissionsActivityIntent
import com.tomclaw.appsend.screen.profile.createProfileActivityIntent
import com.tomclaw.appsend.screen.rate.createRateActivityIntent
import com.tomclaw.appsend.screen.ratings.createRatingsActivityIntent
import com.tomclaw.appsend.screen.search.createSearchActivityIntent
import com.tomclaw.appsend.screen.restrict.createUnlinkActivityIntent
import com.tomclaw.appsend.screen.restrict.createUnpublishActivityIntent
import com.tomclaw.appsend.screen.upload.createUploadActivityIntent
import com.tomclaw.appsend.screen.upload.dto.UploadBaseVersion
import com.tomclaw.appsend.upload.UploadPackage
import com.tomclaw.appsend.user.api.UserBrief
import com.tomclaw.appsend.util.Analytics
import javax.inject.Inject
import javax.inject.Named

class DetailsActivity : AppCompatActivity(), DetailsPresenter.DetailsRouter {

    @Inject
    lateinit var presenter: DetailsPresenter

    @Inject
    @Named(DETAILS_ADAPTER_PRESENTER)
    lateinit var adapterPresenter: AdapterPresenter

    @Inject
    lateinit var binder: ItemBinder

    @Inject
    lateinit var preferences: DetailsPreferencesProvider

    @Inject
    lateinit var analytics: Analytics

    @Inject
    lateinit var apkStorage: ApkStorage

    @Inject
    lateinit var appDelivery: AppDelivery

    private val deepLinkParser: DetailsDeepLinkParser by lazy {
        appComponent.detailsDeepLinkParser()
    }

    private val invalidateDetailsResultLauncher =
        registerForActivityResult(StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                setResult(RESULT_OK)
                presenter.invalidateDetails()
            }
        }

    private val backPressedResultLauncher =
        registerForActivityResult(StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                setResult(RESULT_OK)
                presenter.onBackPressed()
            }
        }

    private val downloadLauncher = DownloadLauncher(this, deliver = { appDelivery.deliver(it) }) {
        analytics.trackEvent("details-download-app")
    }
    private var pendingStoragePermissionCallback: (() -> Unit)? = null
    private var pendingDeletePackageCallback: ((Boolean) -> Unit)? = null
    private var pendingDeletePackageName: String? = null

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingStoragePermissionCallback?.invoke()
        } else {
            presenter.showSnackbar(getString(R.string.write_permission_download))
        }
        pendingStoragePermissionCallback = null
    }

    private val deletePackagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingDeletePackageName?.let { onRemoveAppPermitted(it) }
        } else {
            presenter.showSnackbar(getString(R.string.request_delete_packages))
        }
        pendingDeletePackageName = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var appId: String? = null
        var packageName: String? = null
        var ref: String? = null
        var moderation = false
        var finishOnly = false
        var openReview = false

        val data = intent.data
        if (data != null) {
            when (val deepLink = deepLinkParser.parse(data)) {
                is DetailsDeepLink.ByAppId -> {
                    appId = deepLink.appId
                    openReview = deepLink.openReview && savedInstanceState == null
                }
                is DetailsDeepLink.ByPackageName -> packageName = deepLink.packageName
                is DetailsDeepLink.Invalid -> return navigateToStore()
            }
        } else {
            appId = intent.getStringExtra(EXTRA_APP_ID)
            packageName = intent.getStringExtra(EXTRA_PACKAGE)
            ref = intent.getStringExtra(EXTRA_REF)
            moderation = intent.getBooleanExtra(EXTRA_MODERATION, false)
            finishOnly = intent.getBooleanExtra(EXTRA_FINISH_ONLY, false)
        }

        if (appId == null && packageName == null && ref == null) {
            return navigateToStore()
        }

        val presenterState = savedInstanceState?.getBundle(KEY_PRESENTER_STATE)
        appComponent
            .detailsComponent(
                DetailsModule(
                    appId,
                    packageName,
                    ref,
                    moderation,
                    finishOnly,
                    openReview,
                    this,
                    presenterState
                )
            )
            .inject(activity = this)
        setContentView(R.layout.details_activity)

        val adapter = SimpleRecyclerAdapter(adapterPresenter, binder)
        val view = DetailsViewImpl(this, window.decorView, preferences, adapter)

        presenter.attachView(view)

        if (savedInstanceState == null) {
            analytics.trackEvent("open-details-screen")
        }

        // Only intercept back if we need custom behavior (opening store screen)
        if (!finishOnly) {
            onBackPressedDispatcher.addCallback(object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    presenter.onBackPressed()
                }
            })
        }
    }

    @Suppress("DEPRECATION")
    override fun onNewIntent(@SuppressLint("UnsafeIntentLaunch") intent: Intent) {
        super.onNewIntent(intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            overridePendingTransition(0, 0)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        } else {
            overridePendingTransition(0, 0)
        }
        startActivity(intent)
    }

    override fun onStart() {
        super.onStart()
        if (::presenter.isInitialized) {
            presenter.attachRouter(this)
        }
    }

    override fun onStop() {
        if (::presenter.isInitialized) {
            presenter.detachRouter()
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::presenter.isInitialized) {
            presenter.detachView()
        }
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::presenter.isInitialized) {
            outState.putBundle(KEY_PRESENTER_STATE, presenter.saveState())
        }
    }

    override fun leaveScreen() {
        finish()
    }

    override fun notifyContentChanged() {
        setResult(RESULT_OK)
    }

    override fun leaveModeration() {
        setResult(RESULT_OK)
        finish()
    }

    override fun requestStoragePermissions(callback: () -> Unit) {
        if (!apkStorage.isPermissionRequired()) {
            callback()
            return
        }
        val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
        when {
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED -> {
                callback()
            }

            shouldShowRequestPermissionRationale(permission) -> {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.app_name)
                    .setMessage(R.string.write_permission_download)
                    .setPositiveButton(R.string.ok) { _, _ ->
                        pendingStoragePermissionCallback = callback
                        storagePermissionLauncher.launch(permission)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }

            else -> {
                pendingStoragePermissionCallback = callback
                storagePermissionLauncher.launch(permission)
            }
        }
    }

    override fun openPermissionsScreen(permissions: List<String>) {
        val intent = createPermissionsActivityIntent(context = this, permissions)
        startActivity(intent)
    }

    override fun openRatingsScreen(
        appId: String,
        hasBuildScope: Boolean,
        initialScope: RatingScope,
        versionCode: Int?,
        versionName: String?,
        appLabel: String?,
    ) {
        val intent = createRatingsActivityIntent(
            context = this,
            appId = appId,
            hasBuildScope = hasBuildScope,
            initialScope = initialScope,
            versionCode = versionCode,
            versionName = versionName,
            appLabel = appLabel,
        )
        startActivity(intent)
    }

    override fun openProfile(userId: Int) {
        val intent = createProfileActivityIntent(context = this, userId)
        startActivity(intent)
    }

    override fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val launched = intent != null && try {
            startActivity(intent)
            true
        } catch (_: SecurityException) {
            // OEM system apps may expose a launcher entry that needs a vendor permission
            false
        }
        if (!launched) {
            presenter.showSnackbar(resources.getString(R.string.non_launchable_package))
        }
        analytics.trackEvent("details-launch-app")
    }

    override fun removeApp(packageName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val permission = Manifest.permission.REQUEST_DELETE_PACKAGES
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    permission
                ) == PackageManager.PERMISSION_GRANTED -> {
                    onRemoveAppPermitted(packageName)
                }

                shouldShowRequestPermissionRationale(permission) -> {
                    MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.app_name)
                        .setMessage(R.string.request_delete_packages)
                        .setPositiveButton(R.string.ok) { _, _ ->
                            pendingDeletePackageName = packageName
                            deletePackagePermissionLauncher.launch(permission)
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }

                else -> {
                    pendingDeletePackageName = packageName
                    deletePackagePermissionLauncher.launch(permission)
                }
            }
        } else {
            onRemoveAppPermitted(packageName)
        }
    }

    override fun openRateScreen(
        appId: String,
        userBrief: UserBrief,
        rating: Float,
        review: String?,
        label: String?,
        icon: String?
    ) {
        val intent = createRateActivityIntent(
            context = this,
            appId = appId,
            userBrief = userBrief,
            rating = rating,
            review = review,
            label = label,
            icon = icon,
        )
        invalidateDetailsResultLauncher.launch(intent)
    }

    override fun openEditMetaScreen(
        appId: String,
        label: String?,
        icon: String?,
        packageName: String,
        sha1: String,
        size: Long,
    ) {
        val pkg = UploadPackage(
            uniqueId = appId,
            sha1 = sha1,
            packageName = packageName,
            size = size,
        )
        val intent = createUploadActivityIntent(this, pkg, null, null)
        invalidateDetailsResultLauncher.launch(intent)
    }

    override fun openUploadVersionScreen(baseVersion: UploadBaseVersion) {
        val intent = createUploadActivityIntent(
            context = this,
            pkg = null,
            apk = null,
            info = null,
            baseVersion = baseVersion,
        )
        invalidateDetailsResultLauncher.launch(intent)
    }

    override fun openUnpublishScreen(appId: String, label: String?) {
        val intent = createUnpublishActivityIntent(context = this, appId, label)
        invalidateDetailsResultLauncher.launch(intent)
    }

    override fun openUnlinkScreen(appId: String, label: String?) {
        val intent = createUnlinkActivityIntent(this, appId, label)
        backPressedResultLauncher.launch(intent)
    }

    override fun openAbuseScreen(url: String, label: String?, text: String) {
        val addr = "support@appteka.store"
        val subject = "Abuse Report on $label"

        val uri = Uri.fromParts("mailto", addr, null)
        val intent = Intent(Intent.ACTION_SENDTO, uri)
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, text)
        try {
            startActivity(Intent.createChooser(intent, getString(R.string.send_email)))
        } catch (ex: Throwable) {
            Toast.makeText(this, getString(R.string.no_email_clients), Toast.LENGTH_SHORT).show()
        }
    }

    override fun openDetailsScreen(appId: String, label: String?) {
        val intent = createDetailsActivityIntent(this, appId, label = label.orEmpty())
        startActivity(intent)
        finish()
    }

    override fun openDetailsScreenByRef(ref: String, label: String?) {
        val intent = createDetailsActivityIntent(this, ref = ref, label = label.orEmpty())
        startActivity(intent)
        finish()
    }

    override fun openChatScreen(topicId: Int, label: String?) {
        val intent = createChatActivityIntent(this, topicId, label)
        startActivity(intent)
        analytics.trackEvent("details-open-chat")
    }

    override fun openStoreScreen() {
        navigateToStore()
    }

    private fun navigateToStore() {
        val intent = createHomeActivityIntent(context = this)
            .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(intent)
        finish()
    }

    override fun openTagScreen(tag: String) {
        val intent = createSearchActivityIntent(context = this, tags = listOf(tag))
        startActivity(intent)
        analytics.trackEvent("details-open-tag")
    }

    override fun openGooglePlay(packageName: String) {
        try {
            val intent = Intent(ACTION_VIEW, "market://details?id=$packageName".toUri())
            startActivity(intent)
        } catch (ex: ActivityNotFoundException) {
            val intent = Intent(
                ACTION_VIEW,
                "https://play.google.com/store/apps/details?id=$packageName".toUri()
            )
            try {
                startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                presenter.showSnackbar(getString(R.string.no_app_for_link))
            }
        }
        analytics.trackEvent("details-open-google-play")
    }

    override fun startDownload(
        label: String,
        version: String,
        icon: String?,
        appId: String,
        url: String,
        sha1: String?
    ) {
        downloadLauncher.launch(DownloadParams(label, version, icon, appId, url, sha1))
    }

    override fun openShare(title: String, text: String) {
        val intent = Intent()
            .setAction(Intent.ACTION_SEND)
            .putExtra(Intent.EXTRA_TEXT, text)
            .setType("text/plain")
        startActivity(Intent.createChooser(intent, title))
        analytics.trackEvent("details-share")
    }

    override fun openLoginScreen() {
        val intent = createRequestCodeActivityIntent(context = this)
        startActivity(intent)
    }

    override fun openGallery(items: List<GalleryItem>, current: Int) {
        val intent = createGalleryActivityIntent(context = this, items, current)
        startActivity(intent)
    }

    private fun onRemoveAppPermitted(packageName: String) {
        val packageUri = "package:$packageName".toUri()
        val uninstallIntent = Intent(Intent.ACTION_DELETE, packageUri)
        startActivity(uninstallIntent)
        analytics.trackEvent("details-delete-app")
    }

}

/**
 * Opens one build by [appId], or what [ref] addresses, or the page of
 * [packageName]. With both [ref] and [packageName] the package page stands
 * in when the store has no such edition.
 */
fun createDetailsActivityIntent(
    context: Context,
    appId: String? = null,
    packageName: String? = null,
    ref: String? = null,
    label: String,
    moderation: Boolean = false,
    finishOnly: Boolean = false,
): Intent = Intent(context, DetailsActivity::class.java)
    .putExtra(EXTRA_APP_ID, appId)
    .putExtra(EXTRA_PACKAGE, packageName)
    .putExtra(EXTRA_REF, ref)
    .putExtra(EXTRA_LABEL, label)
    .putExtra(EXTRA_MODERATION, moderation)
    .putExtra(EXTRA_FINISH_ONLY, finishOnly)

private const val EXTRA_APP_ID = "app_id"
private const val EXTRA_PACKAGE = "package_name"
private const val EXTRA_REF = "ref"
private const val EXTRA_LABEL = "label"
private const val EXTRA_MODERATION = "moderation"
private const val EXTRA_FINISH_ONLY = "finishOnly"
private const val KEY_PRESENTER_STATE = "presenter_state"
