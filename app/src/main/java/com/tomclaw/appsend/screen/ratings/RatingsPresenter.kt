package com.tomclaw.appsend.screen.ratings

import android.os.Bundle
import com.tomclaw.appsend.core.RatingScope
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.Item
import com.tomclaw.appsend.screen.details.api.RatingEntity
import com.tomclaw.appsend.screen.ratings.adapter.ItemListener
import com.tomclaw.appsend.screen.ratings.adapter.rating.RatingItem
import com.tomclaw.appsend.user.api.UserBrief
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.appsend.util.filterCapabilityErrors
import com.tomclaw.appsend.util.getParcelableArrayListCompat
import com.tomclaw.appsend.util.getParcelableCompat
import com.tomclaw.appsend.util.retryWhenNonAuthErrors
import dagger.Lazy
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.disposables.SerialDisposable
import io.reactivex.rxjava3.kotlin.Observables
import io.reactivex.rxjava3.kotlin.plusAssign

interface RatingsPresenter : ItemListener {

    fun attachView(view: RatingsView)

    fun detachView()

    fun attachRouter(router: RatingsRouter)

    fun detachRouter()

    fun saveState(): Bundle

    fun onBackPressed()

    fun onUpdate()

    fun invalidateApps()

    interface RatingsRouter {

        fun openUserProfile(userId: Int)

        fun openAppScreen(appId: String)

        fun leaveScreen()

    }

}

class RatingsPresenterImpl(
    private val interactor: RatingsInteractor,
    private val adapterPresenter: Lazy<AdapterPresenter>,
    private val converter: RatingConverter,
    private val schedulers: SchedulersFactory,
    private val hasBuildScope: Boolean = false,
    initialScope: RatingScope = RatingScope.EDITION,
    private val versionCode: Int? = null,
    private val versionName: String = "",
    state: Bundle?
) : RatingsPresenter {

    private var view: RatingsView? = null
    private var router: RatingsPresenter.RatingsRouter? = null

    private val subscriptions = CompositeDisposable()
    private val ratingsRequest = SerialDisposable()

    private var scope: RatingScope = state?.getString(KEY_SCOPE)?.let(RatingScope::parse)
        ?: if (hasBuildScope) initialScope else RatingScope.EDITION
    private var items: List<RatingItem>? =
        state?.getParcelableArrayListCompat(KEY_APPS, RatingItem::class.java)
    private var isError: Boolean = state?.getBoolean(KEY_ERROR) == true
    private var brief: UserBrief? = state?.getParcelableCompat(KEY_BRIEF, UserBrief::class.java)

    override fun attachView(view: RatingsView) {
        this.view = view

        if (hasBuildScope) {
            view.setBuildScopeVersion(versionName)
            bindScopeToggle()
        } else {
            view.hideScopeToggle()
        }

        subscriptions += view.navigationClicks().subscribe {
            onBackPressed()
        }
        subscriptions += view.retryClicks().subscribe {
            loadRatings()
        }
        subscriptions += view.refreshClicks().subscribe {
            invalidateApps()
        }
        subscriptions += view.editionScopeClicks().subscribe {
            onScopeSelected(RatingScope.EDITION)
        }
        subscriptions += view.buildScopeClicks().subscribe {
            onScopeSelected(RatingScope.BUILD)
        }

        if (isError) {
            onError()
            onReady()
        } else {
            items?.let { onReady() } ?: loadRatings()
        }
    }

    override fun detachView() {
        subscriptions.clear()
        ratingsRequest.set(null)
        this.view = null
    }

    override fun attachRouter(router: RatingsPresenter.RatingsRouter) {
        this.router = router
    }

    override fun detachRouter() {
        this.router = null
    }

    override fun saveState() = Bundle().apply {
        putString(KEY_SCOPE, scope.name)
        putParcelableArrayList(KEY_APPS, items?.let { ArrayList(items.orEmpty()) })
        putBoolean(KEY_ERROR, isError)
        putParcelable(KEY_BRIEF, brief)
    }

    private fun bindScopeToggle() {
        when (scope) {
            RatingScope.BUILD -> view?.showScopeBuild()
            RatingScope.EDITION -> view?.showScopeEdition()
        }
    }

    private fun onScopeSelected(selected: RatingScope) {
        if (selected == scope) return
        scope = selected
        bindScopeToggle()
        items = null
        isError = false
        loadRatings()
    }

    override fun invalidateApps() {
        items = null
        loadRatings()
    }

    private fun loadRatings() {
        ratingsRequest.set(
            Observables
                .zip(
                    interactor.listRatings(offsetRateId = null, scope = scope),
                    interactor.getUserBrief()
                )
                .observeOn(schedulers.mainThread())
                .doOnSubscribe { if (view?.isPullRefreshing() == false) view?.showProgress() }
                .retryWhenNonAuthErrors()
                .doAfterTerminate { onReady() }
                .subscribe(
                    {
                        onBriefLoaded(it.second.userBrief)
                        onLoaded(it.first)
                    },
                    {
                        it.printStackTrace()
                        onError()
                    }
                )
        )
    }

    private fun loadRatings(offsetRateId: Int) {
        ratingsRequest.set(
            interactor.listRatings(offsetRateId, scope = scope)
                .observeOn(schedulers.mainThread())
                .retryWhenNonAuthErrors()
                .doAfterTerminate { onReady() }
                .subscribe(
                    { onLoaded(it) },
                    { onLoadMoreError() }
                )
        )
    }

    private fun onBriefLoaded(brief: UserBrief?) {
        this.brief = brief
    }

    private fun onLoaded(entities: List<RatingEntity>) {
        isError = false
        val newItems = entities
            .map { converter.convert(it, brief, versionCode) }
            .toList()
            .apply { if (isNotEmpty()) last().hasMore = true }
        this.items = this.items
            ?.apply { if (isNotEmpty()) last().hasProgress = false }
            ?.plus(newItems) ?: newItems
    }

    private fun onReady() {
        val items = this.items
        when {
            isError -> {
                view?.showError()
            }

            items.isNullOrEmpty() -> when (scope) {
                RatingScope.BUILD -> view?.showBuildPlaceholder()
                RatingScope.EDITION -> view?.showPlaceholder()
            }

            else -> {
                adapterPresenter.get().onDataSourceChanged(items)
                view?.let {
                    it.contentUpdated()
                    if (it.isPullRefreshing()) {
                        it.stopPullRefreshing()
                    } else {
                        it.showContent()
                    }
                }
            }
        }
    }

    private fun onError() {
        this.isError = true
    }

    private fun onLoadMoreError() {
        items?.last()
            ?.apply {
                hasProgress = false
                hasMore = false
                hasError = true
            }
    }

    override fun onBackPressed() {
        router?.leaveScreen()
    }

    override fun onUpdate() {
        view?.contentUpdated()
    }

    override fun onProfileClick(item: Item) {
        val review = items?.find { it.id == item.id } ?: return
        router?.openUserProfile(review.user.id)
    }

    override fun onVersionClick(item: Item) {
        val review = items?.find { it.id == item.id } ?: return
        val appId = review.versionAppId ?: return
        router?.openAppScreen(appId)
    }

    override fun onDeleteClick(item: Item) {
        val review = items?.find { it.id == item.id } ?: return
        subscriptions += interactor.deleteRating(review.rateId)
            .observeOn(schedulers.mainThread())
            .retryWhenNonAuthErrors()
            .doAfterTerminate { onReady() }
            .subscribe(
                { onRatingDeleted(item) },
                { ex ->
                    ex.filterCapabilityErrors(
                        authError = { view?.showUnauthorizedError() },
                        capabilityDenied = { cap -> view?.showCapabilityDenied(cap) },
                        other = { view?.showRatingRemovalFailed() },
                    )
                }
            )
    }

    private fun onRatingDeleted(item: Item) {
        this.items = items?.filter { it.id != item.id }
        onReady()
    }

    override fun onRetryClick(item: Item) {
        val review = items?.find { it.id == item.id } ?: return
        if (items?.isNotEmpty() == true) {
            items?.last()?.let {
                it.hasProgress = true
                it.hasError = false
            }
            items?.indexOf(review)?.let {
                view?.contentUpdated(it)
            }
        }
        loadRatings(review.rateId)
    }

    override fun onLoadMore(item: Item) {
        val app = items?.find { it.id == item.id } ?: return
        loadRatings(app.rateId)
    }

}

private const val KEY_SCOPE = "scope"
private const val KEY_APPS = "apps"
private const val KEY_ERROR = "error"
private const val KEY_BRIEF = "brief"
