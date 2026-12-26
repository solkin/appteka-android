package com.tomclaw.appsend.screen.details

import com.tomclaw.appsend.delivery.AppDelivery
import com.tomclaw.appsend.delivery.DeliveryState
import com.tomclaw.appsend.screen.details.adapter.abi.AbiResourceProvider
import com.tomclaw.appsend.screen.details.adapter.status.StatusAction
import com.tomclaw.appsend.screen.details.api.DeletionResponse
import com.tomclaw.appsend.screen.details.api.Details
import com.tomclaw.appsend.screen.restrict.api.RestrictResponse
import com.tomclaw.appsend.util.PackageObserver
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.ItemBinder
import com.tomclaw.appsend.util.adapter.SimpleAdapterPresenter
import com.tomclaw.bananalytics.Bananalytics
import dagger.Lazy
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Scheduler
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import io.reactivex.rxjava3.subjects.PublishSubject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class DetailsUnpublishDeleteTest {

    private val unpublishClicks = PublishSubject.create<Unit>()
    private val unpublishConfirmClicks = PublishSubject.create<Unit>()
    private val deleteClicks = PublishSubject.create<Boolean>()

    private var unpublishDialogShown = false
    private var openedUnpublishAppId: String? = null
    private var contentChangedCount = 0
    private var leftScreen = false
    private var loadCount = 0
    private val unpublishedAppIds = mutableListOf<String>()
    private val deletedAppIds = mutableListOf<String>()

    @Test
    fun `owner unpublish confirms via dialog and reloads without RestrictActivity`() {
        val presenter = createPresenter(isOwner = true)

        unpublishClicks.onNext(Unit)
        assertTrue(unpublishDialogShown)
        assertEquals(null, openedUnpublishAppId)

        unpublishConfirmClicks.onNext(Unit)
        assertEquals(listOf("id1"), unpublishedAppIds)
        assertEquals(1, contentChangedCount)
        assertEquals(2, loadCount)
    }

    @Test
    fun `owner status bar unpublish opens confirmation dialog`() {
        val presenter = createPresenter(isOwner = true)

        presenter.onStatusAction(StatusAction.UNPUBLISH)
        assertTrue(unpublishDialogShown)
        assertEquals(null, openedUnpublishAppId)
    }

    @Test
    fun `moderator unpublish on foreign app opens RestrictActivity`() {
        createPresenter(isOwner = false)

        unpublishClicks.onNext(Unit)
        assertFalse(unpublishDialogShown)
        assertEquals("id1", openedUnpublishAppId)
    }

    @Test
    fun `delete notifies caller of content change before leaving screen`() {
        createPresenter(isOwner = true)

        deleteClicks.onNext(true)
        assertEquals(listOf("id1"), deletedAppIds)
        assertEquals(1, contentChangedCount)
        assertTrue(leftScreen)
    }

    private fun createPresenter(isOwner: Boolean): DetailsPresenterImpl {
        val details = testDetails().copy(isOwner = isOwner)
        val interactor = object : DetailsInteractor by proxy<DetailsInteractor>() {
            override fun loadDetails(appId: String?, packageName: String?, ref: String?): Observable<Details> {
                loadCount++
                return Observable.just(details)
            }

            override fun unpublishApplication(appId: String): Single<RestrictResponse> {
                unpublishedAppIds += appId
                return Single.just(RestrictResponse())
            }

            override fun deleteApplication(appId: String): Single<DeletionResponse> {
                deletedAppIds += appId
                return Single.just(DeletionResponse())
            }
        }
        val view = object : DetailsView by proxy<DetailsView>() {
            override fun navigationClicks() = Observable.never<Unit>()
            override fun swipeRefresh() = Observable.never<Unit>()
            override fun shareClicks() = Observable.never<Unit>()
            override fun editClicks() = Observable.never<Unit>()
            override fun uploadVersionClicks() = Observable.never<Unit>()
            override fun unpublishClicks() = unpublishClicks
            override fun unpublishConfirmClicks() = unpublishConfirmClicks
            override fun unlinkClicks() = Observable.never<Unit>()
            override fun deleteClicks() = deleteClicks
            override fun abuseClicks() = Observable.never<Unit>()
            override fun versionClicks() = Observable.never<VersionItem>()
            override fun moderationClicks() = Observable.never<Boolean>()
            override fun reasonPicked() = Observable.never<com.tomclaw.appsend.dto.RejectionReason>()
            override fun declineConfirmed() = Observable.never<DeclineSubmission>()
            override fun retryClicks() = Observable.never<Unit>()
            override fun favoriteClicks() = Observable.never<Boolean>()
            override fun loginClicks() = Observable.never<Unit>()
            override fun securityDownloadConfirmClicks() = Observable.never<Unit>()
            override fun abiDownloadConfirmClicks() = Observable.never<Unit>()
            override fun installExistingClicks() = Observable.never<Unit>()
            override fun replaceConfirmClicks() = Observable.never<Boolean>()
            override fun showUnpublishDialog() {
                unpublishDialogShown = true
            }
        }
        val router = object : DetailsPresenter.DetailsRouter by proxy<DetailsPresenter.DetailsRouter>() {
            override fun openUnpublishScreen(appId: String, label: String?) {
                openedUnpublishAppId = appId
            }

            override fun notifyContentChanged() {
                contentChangedCount++
            }

            override fun leaveScreen() {
                leftScreen = true
            }
        }
        val packageObserver = object : PackageObserver by proxy<PackageObserver>() {
            override fun observe(packageName: String): Observable<Int> = Observable.just(-1)
        }
        val installedProvider = object : InstalledAppProvider {
            override fun installedApp(packageName: String, versionCode: Int) = InstalledApp.NONE
        }
        val delivery = object : AppDelivery by proxy<AppDelivery>() {
            override fun state(appId: String): Observable<DeliveryState> = Observable.just(DeliveryState.Idle)
        }
        val converter = object : DetailsConverter {
            override fun convert(
                details: Details,
                delivery: DeliveryState,
                installed: InstalledApp,
                moderation: Boolean,
                translationData: com.tomclaw.appsend.screen.details.api.TranslationResponse?,
                translationState: Int,
                reviewScope: com.tomclaw.appsend.core.RatingScope,
                buildRatings: List<com.tomclaw.appsend.screen.details.api.RatingEntity>?,
                buildRatingsFailed: Boolean,
            ) = emptyList<com.tomclaw.appsend.util.adapter.Item>()
        }
        val adapter = SimpleAdapterPresenter(ItemBinder.Builder().build())
        val schedulers = object : SchedulersFactory {
            override fun io(): Scheduler = Schedulers.trampoline()
            override fun mainThread(): Scheduler = Schedulers.trampoline()
        }
        return DetailsPresenterImpl(
            appId = "id1",
            packageName = null,
            ref = null,
            moderation = false,
            finishOnly = true,
            openReview = false,
            bananalytics = proxy(),
            interactor = interactor,
            resourceProvider = proxy(),
            abiResourceProvider = proxy<AbiResourceProvider>(),
            adapterPresenter = Lazy<AdapterPresenter> { adapter },
            detailsConverter = converter,
            packageObserver = packageObserver,
            installedAppProvider = installedProvider,
            appDelivery = delivery,
            schedulers = schedulers,
            state = null,
        ).also {
            it.attachRouter(router)
            it.attachView(view)
        }
    }

    private inline fun <reified T : Any> proxy(): T =
        T::class.java.cast(
            Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        ) as T

}
