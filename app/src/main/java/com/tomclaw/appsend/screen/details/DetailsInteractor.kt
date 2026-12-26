package com.tomclaw.appsend.screen.details

import com.tomclaw.appsend.core.RATING_SCOPE_BUILD
import com.tomclaw.appsend.core.StoreApi
import com.tomclaw.appsend.screen.details.api.CreateTopicResponse
import com.tomclaw.appsend.screen.details.api.DeletionResponse
import com.tomclaw.appsend.screen.details.api.Details
import com.tomclaw.appsend.screen.details.api.MarkFavoriteResponse
import com.tomclaw.appsend.screen.details.api.AIReview
import com.tomclaw.appsend.screen.details.api.ModerationDecisionResponse
import com.tomclaw.appsend.screen.details.api.RatingEntity
import com.tomclaw.appsend.dto.RejectionReason
import com.tomclaw.appsend.dto.SCOPE_MODERATION
import com.tomclaw.appsend.screen.details.api.RequestAIReviewResponse
import com.tomclaw.appsend.screen.details.api.RequestScanResponse
import com.tomclaw.appsend.screen.details.api.TranslationResponse
import com.tomclaw.appsend.screen.restrict.api.RestrictResponse
import com.tomclaw.appsend.user.api.UserBrief
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.appsend.util.isHttpError
import com.tomclaw.bananalytics.Bananalytics
import com.tomclaw.bananalytics.api.BreadcrumbCategory
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale

interface DetailsInteractor {

    fun loadDetails(appId: String?, packageName: String?, ref: String?): Observable<Details>

    fun sendModerationDecision(
        appId: String,
        isApprove: Boolean,
        reasonCode: Int? = null,
        reasonComment: String? = null,
    ): Single<ModerationDecisionResponse>

    fun loadRejectionReasons(): Single<List<RejectionReason>>

    fun loadAIReview(appId: String): Maybe<AIReview>

    fun applyAIReview(appId: String): Single<ModerationDecisionResponse>

    fun deleteApplication(appId: String): Single<DeletionResponse>

    fun unpublishApplication(appId: String): Single<RestrictResponse>

    fun createTopic(packageName: String): Single<CreateTopicResponse>

    fun markFavorite(appId: String, isFavorite: Boolean): Single<MarkFavoriteResponse>

    fun getUserBrief(): Single<UserBrief>

    fun translate(appId: String): Single<TranslationResponse>

    fun requestSecurityScan(appId: String): Single<RequestScanResponse>

    fun requestAIReview(appId: String): Single<RequestAIReviewResponse>

    fun loadBuildRatings(appId: String): Single<List<RatingEntity>>

}

class DetailsInteractorImpl(
    private val bananalytics: Bananalytics,
    private val api: StoreApi,
    private val locale: Locale,
    private val schedulers: SchedulersFactory
) : DetailsInteractor {

    override fun loadDetails(appId: String?, packageName: String?, ref: String?): Observable<Details> {
        bananalytics.leaveBreadcrumb("Load details: ${appId ?: ref ?: packageName}", BreadcrumbCategory.NETWORK)
        return getInfo(appId, packageName, ref)
            .onErrorResumeNext { ex ->
                // An address made from the device's own key names an edition
                // the store may not have; the package page is the answer then.
                if (appId == null && ref != null && packageName != null && ex.isHttpError(404)) {
                    getInfo(appId = null, packageName = packageName, ref = null)
                } else {
                    Single.error(ex)
                }
            }
            .toObservable()
            .subscribeOn(schedulers.io())
    }

    private fun getInfo(appId: String?, packageName: String?, ref: String?): Single<Details> {
        return api
            .getInfo(
                appId = appId,
                packageName = packageName,
                ref = ref,
                locale = locale.language,
            )
            .map { it.result }
    }

    override fun sendModerationDecision(
        appId: String,
        isApprove: Boolean,
        reasonCode: Int?,
        reasonComment: String?,
    ): Single<ModerationDecisionResponse> {
        val decision = if (isApprove) MODERATION_APPROVE else MODERATION_DENY
        return api
            .sendModerationDecision(
                appId = appId,
                decision = decision,
                reasonCode = reasonCode,
                reasonComment = reasonComment?.takeIf { it.isNotBlank() },
            )
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun loadRejectionReasons(): Single<List<RejectionReason>> {
        return api
            .getRejectionReasons(locale = locale.language, scope = SCOPE_MODERATION)
            .map { it.result.reasons }
            .subscribeOn(schedulers.io())
    }

    override fun loadAIReview(appId: String): Maybe<AIReview> {
        return api
            .getAIReview(appId = appId, locale = locale.language)
            .filter { it.result.review != null }
            .map { it.result.review!! }
            .subscribeOn(schedulers.io())
    }

    override fun applyAIReview(appId: String): Single<ModerationDecisionResponse> {
        return api
            .applyAIReview(appId = appId)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun deleteApplication(appId: String): Single<DeletionResponse> {
        bananalytics.leaveBreadcrumb("Delete app: $appId", BreadcrumbCategory.NETWORK)
        return api.deleteApplication(appId = appId)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun unpublishApplication(appId: String): Single<RestrictResponse> {
        bananalytics.leaveBreadcrumb("Unpublish app: $appId", BreadcrumbCategory.NETWORK)
        return api.unpublish(appId = appId)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun createTopic(packageName: String): Single<CreateTopicResponse> {
        val textPlain = "text/plain".toMediaTypeOrNull()
        return api.createTopic(
            packageName = packageName.toRequestBody(textPlain),
            title = null,
            description = null,
            avatar = null,
        )
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun markFavorite(appId: String, isFavorite: Boolean): Single<MarkFavoriteResponse> {
        return api
            .markFavorite(
                appId = appId,
                isFavorite = isFavorite,
            )
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun getUserBrief(): Single<UserBrief> {
        return api
            .getUserBrief(userId = null)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun translate(appId: String): Single<TranslationResponse> {
        return api
            .getInfoTranslation(appId, locale.language)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun requestSecurityScan(appId: String): Single<RequestScanResponse> {
        return api
            .requestSecurityScan(appId)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun requestAIReview(appId: String): Single<RequestAIReviewResponse> {
        return api
            .requestAIReview(appId)
            .map { it.result }
            .subscribeOn(schedulers.io())
    }

    override fun loadBuildRatings(appId: String): Single<List<RatingEntity>> {
        return api
            .getRatings(
                appId = appId,
                rateId = null,
                count = BUILD_REVIEWS_PREVIEW_COUNT,
                scope = RATING_SCOPE_BUILD,
            )
            .map { it.result.entries }
            .subscribeOn(schedulers.io())
    }

}

private const val BUILD_REVIEWS_PREVIEW_COUNT = 3

const val MODERATION_APPROVE = 1
const val MODERATION_DENY = -1
