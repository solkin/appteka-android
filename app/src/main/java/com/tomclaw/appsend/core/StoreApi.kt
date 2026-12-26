package com.tomclaw.appsend.core

import com.tomclaw.appsend.categories.CategoriesResponse
import com.tomclaw.appsend.core.content.ContentFlagsResponse
import com.tomclaw.appsend.core.permissions.api.UserCapabilitiesResponse
import com.tomclaw.appsend.dto.StoreResponse
import com.tomclaw.appsend.dto.TagsResponse
import com.tomclaw.appsend.screen.auth.request_code.api.RequestCodeResponse
import com.tomclaw.appsend.screen.auth.verify_code.api.VerifyCodeResponse
import com.tomclaw.appsend.screen.chat.api.HistoryResponse
import com.tomclaw.appsend.screen.chat.api.MsgTranslateResponse
import com.tomclaw.appsend.screen.chat.api.ReadTopicResponse
import com.tomclaw.appsend.screen.chat.api.ReportMessageResponse
import com.tomclaw.appsend.screen.chat.api.SendMessageResponse
import com.tomclaw.appsend.screen.chat.api.TopicInfoResponse
import com.tomclaw.appsend.screen.details.api.CreateTopicResponse
import com.tomclaw.appsend.screen.details.api.DeletionResponse
import com.tomclaw.appsend.screen.details.api.RequestAIReviewResponse
import com.tomclaw.appsend.screen.details.api.RequestScanResponse
import com.tomclaw.appsend.screen.details.api.Details
import com.tomclaw.appsend.screen.details.api.MarkFavoriteResponse
import com.tomclaw.appsend.screen.details.api.AIReviewResponse
import com.tomclaw.appsend.screen.details.api.ModerationDecisionResponse
import com.tomclaw.appsend.dto.RejectionReasonsResponse
import com.tomclaw.appsend.screen.details.api.TranslationResponse
import com.tomclaw.appsend.screen.downloads.api.DeleteDownloadedResponse
import com.tomclaw.appsend.screen.downloads.api.DownloadsResponse
import com.tomclaw.appsend.screen.favorite.api.FavoriteResponse
import com.tomclaw.appsend.screen.feed.api.DeletePostResponse
import com.tomclaw.appsend.screen.feed.api.FeedReactionResponse
import com.tomclaw.appsend.screen.feed.api.FeedResponse
import com.tomclaw.appsend.screen.feed.api.ReadResponse
import com.tomclaw.appsend.screen.home.api.StartupResponse
import com.tomclaw.appsend.screen.installed.api.CheckUpdatesRequest
import com.tomclaw.appsend.screen.installed.api.CheckUpdatesResponse
import com.tomclaw.appsend.screen.moderation.api.ModerationResponse
import com.tomclaw.appsend.screen.post.api.FeedConfigResponse
import com.tomclaw.appsend.screen.post.api.FeedPostResponse
import com.tomclaw.appsend.screen.profile.api.EliminateUserResponse
import com.tomclaw.appsend.screen.profile.api.ProfileResponse
import com.tomclaw.appsend.screen.profile.api.SetUserNameResponse
import com.tomclaw.appsend.screen.profile.api.SubscribeResponse
import com.tomclaw.appsend.screen.profile.api.UnsubscribeResponse
import com.tomclaw.appsend.screen.profile.api.UserAppsResponse
import com.tomclaw.appsend.screen.rate.api.SubmitReviewResponse
import com.tomclaw.appsend.screen.ratings.api.DeleteRatingResponse
import com.tomclaw.appsend.screen.ratings.api.RatingsResponse
import com.tomclaw.appsend.screen.reviews.api.ReviewsResponse
import com.tomclaw.appsend.screen.store.api.AppsListResponse
import com.tomclaw.appsend.screen.topics.api.PinTopicResponse
import com.tomclaw.appsend.screen.topics.api.TopicsResponse
import com.tomclaw.appsend.screen.restrict.api.RestrictResponse
import com.tomclaw.appsend.screen.upload.api.CheckExistResponse
import com.tomclaw.appsend.screen.uploads.api.UploadsResponse
import com.tomclaw.appsend.screen.users.api.PublishersResponse
import com.tomclaw.appsend.screen.users.api.SubscribersResponse
import com.tomclaw.appsend.upload.SetMetaResponse
import com.tomclaw.appsend.upload.UploadScreenshotsResponse
import com.tomclaw.appsend.user.api.UserBrief
import io.reactivex.rxjava3.core.Single
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface StoreApi {

    // Store feed: category and flag filters are optional query params.
    // Null values are omitted by Retrofit, so an unfiltered call is the
    // plain top list. category/list stays server-side for old clients.
    @GET("1/app/top/list")
    fun getTopList(
        @Query("app_id") appId: String?,
        @Query("locale") locale: String,
        @Query("category_id") categoryId: Int? = null,
        @Query("open_source") openSource: Boolean? = null,
        @Query("exclusive") exclusive: Boolean? = null
    ): Single<StoreResponse<AppsListResponse>>

    // Text and tags are independent filters: either alone, or both to
    // narrow a text search to apps carrying every listed tag. Tags are
    // comma-separated, since a tag can itself contain spaces
    // ("file manager").
    @GET("1/app/search")
    fun searchApps(
        @Query("query") query: String?,
        @Query("tags") tags: String?,
        @Query("offset") offset: Int?,
        @Query("locale") locale: String
    ): Single<StoreResponse<AppsListResponse>>

    // The content-classification vocabulary, worded for this locale.
    // Shared by everyone and changed about never, so callers are free
    // to hold on to an answer for the life of a screen.
    @GET("1/content/flags")
    fun getContentFlags(
        @Query("locale") locale: String
    ): Single<StoreResponse<ContentFlagsResponse>>

    // The tag vocabulary with per-tag app counts, most used first.
    // min_count trims the long tail of tags belonging to a couple of
    // apps each.
    @GET("1/tags")
    fun getTags(
        @Query("min_count") minCount: Int?
    ): Single<StoreResponse<TagsResponse>>

    @GET("1/app/moderation/list")
    fun getModerationList(
        @Query("app_id") appId: String?,
        @Query("locale") locale: String
    ): Single<StoreResponse<ModerationResponse>>

    @GET("1/chat/topics")
    fun getTopicsList(
        @Query("offset") offset: Int,
        @Query("locale") locale: String
    ): Single<StoreResponse<TopicsResponse>>

    @GET("1/chat/topic")
    fun getTopicInfo(
        @Query("topic_id") topicId: Int
    ): Single<StoreResponse<TopicInfoResponse>>

    @FormUrlEncoded
    @POST("1/chat/topic/pin")
    fun pinTopic(
        @Field("topic_id") topicId: Int
    ): Single<StoreResponse<PinTopicResponse>>

    @GET("1/chat/history")
    fun getChatHistory(
        @Query("topic_id") topicId: Int,
        @Query("from") from: Int,
        @Query("till") till: Int,
        @Query("locale") locale: String
    ): Single<StoreResponse<HistoryResponse>>

    @GET("1/user/brief")
    fun getUserBrief(
        @Query("user_id") userId: Int?
    ): Single<StoreResponse<UserBrief>>

    @Multipart
    @POST("1/chat/push")
    fun sendMessage(
        @Part("topic_id") topicId: okhttp3.RequestBody,
        @Part("text") text: okhttp3.RequestBody?,
        @Part attachments: List<MultipartBody.Part>?,
        @Part("cookie") cookie: okhttp3.RequestBody
    ): Single<StoreResponse<SendMessageResponse>>

    @FormUrlEncoded
    @POST("1/chat/report")
    fun reportMessage(
        @Field("msg_id") msgId: Int
    ): Single<StoreResponse<ReportMessageResponse>>

    @GET("1/chat/translate")
    fun translateMessage(
        @Query("msg_id") msgId: Int,
        @Query("locale") locale: String,
    ): Single<StoreResponse<MsgTranslateResponse>>

    @FormUrlEncoded
    @POST("1/chat/topic/read")
    fun readTopic(
        @Field("topic_id") topicId: Int,
        @Field("msg_id") msgId: Int
    ): Single<StoreResponse<ReadTopicResponse>>

    @GET("1/categories")
    fun getCategories(): Single<StoreResponse<CategoriesResponse>>

    @GET("1/app/info")
    fun getInfo(
        @Query("app_id") appId: String?,
        @Query("package") packageName: String?,
        @Query("ref") ref: String?,
        @Query("locale") locale: String
    ): Single<StoreResponse<Details>>

    @GET("1/app/info/translate")
    fun getInfoTranslation(
        @Query("app_id") appId: String,
        @Query("locale") locale: String
    ): Single<StoreResponse<TranslationResponse>>

    @FormUrlEncoded
    @POST("1/app/rate")
    fun submitReview(
        @Field("app_id") appId: String,
        @Field("score") score: Int,
        @Field("text") text: String?
    ): Single<StoreResponse<SubmitReviewResponse>>

    @POST("1/app/moderation/submit")
    fun sendModerationDecision(
        @Query("app_id") appId: String,
        @Query("decision") decision: Int,
        @Query("reason_code") reasonCode: Int?,
        @Query("reason_comment") reasonComment: String?,
    ): Single<StoreResponse<ModerationDecisionResponse>>

    // scope picks the pick list: "moderation" for a decline,
    // "unpublish" for a takedown, "block" for a permanent block. Access
    // follows the scope — the ACL that allows the action allows its
    // reasons.
    @GET("1/app/moderation/reasons")
    fun getRejectionReasons(
        @Query("locale") locale: String,
        @Query("scope") scope: String,
    ): Single<StoreResponse<RejectionReasonsResponse>>

    @GET("1/app/moderation/ai-review")
    fun getAIReview(
        @Query("app_id") appId: String,
        @Query("locale") locale: String
    ): Single<StoreResponse<AIReviewResponse>>

    @POST("1/app/moderation/apply-ai")
    fun applyAIReview(
        @Query("app_id") appId: String
    ): Single<StoreResponse<ModerationDecisionResponse>>

    @DELETE("1/app/delete")
    fun deleteApplication(
        @Query("app_id") appId: String
    ): Single<StoreResponse<DeletionResponse>>

    @Multipart
    @POST("1/chat/topic/create")
    fun createTopic(
        @Part("package") packageName: okhttp3.RequestBody?,
        @Part("title") title: okhttp3.RequestBody?,
        @Part("description") description: okhttp3.RequestBody?,
        @Part avatar: MultipartBody.Part?,
    ): Single<StoreResponse<CreateTopicResponse>>

    @GET("1/app/check_exist")
    fun checkExist(
        @Query("sha1") sha1: String,
        @Query("package") packageName: String,
        @Query("size") size: Long,
        @Query("locale") locale: String,
        @Query("cert_sha256") certSha256: String? = null,
    ): Single<StoreResponse<CheckExistResponse>>

    @FormUrlEncoded
    @POST("1/app/meta")
    fun setMeta(
        @Field("app_id") appId: String,
        @Field("category") category: Int,
        @Field("description") description: String,
        @Field("whats_new") whatsNew: String,
        @Field("exclusive") exclusive: Boolean,
        @Field("origin") origin: String,
        @Field("source_url") sourceUrl: String?,
        @Field("scr_ids") scrIds: List<String>?,
        @Field("private") private: Boolean,
    ): Single<StoreResponse<SetMetaResponse>>

    @POST("1/app/favorite/mark")
    fun markFavorite(
        @Query("app_id") appId: String,
        @Query("is_favorite") isFavorite: Boolean
    ): Single<StoreResponse<MarkFavoriteResponse>>

    @GET("1/app/favorite/list")
    fun getFavoriteList(
        @Query("user_id") userId: Int,
        @Query("app_id") appId: String?,
        @Query("locale") locale: String
    ): Single<StoreResponse<FavoriteResponse>>

    @GET("1/user/app/list")
    fun getUploadsList(
        @Query("user_id") userId: Int,
        @Query("app_id") appId: String?,
        @Query("locale") locale: String
    ): Single<StoreResponse<UploadsResponse>>

    @GET("1/auth/request")
    fun requestCode(
        @Query("email") email: String,
    ): Single<StoreResponse<RequestCodeResponse>>

    @GET("1/auth/verify")
    fun verifyCode(
        @Query("request_id") requestId: String,
        @Query("code") code: String,
        @Query("name") name: String?,
    ): Single<StoreResponse<VerifyCodeResponse>>

    @FormUrlEncoded
    @POST("1/auth/request")
    fun requestEmailChange(
        @Field("email") email: String,
    ): Single<StoreResponse<RequestCodeResponse>>

    @FormUrlEncoded
    @POST("1/auth/verify")
    fun verifyEmailChange(
        @Field("request_id") requestId: String,
        @Field("code") code: String,
    ): Single<StoreResponse<VerifyCodeResponse>>

    @GET("2/user/profile")
    fun getProfile(
        @Query("user_id") userId: Int?,
    ): Single<StoreResponse<ProfileResponse>>

    @GET("1/user/app/list")
    fun getUserApps(
        @Query("user_id") userId: Int?,
        @Query("app_id") appId: String?,
    ): Single<StoreResponse<UserAppsResponse>>

    @GET("1/user/reviews")
    fun getUserReviews(
        @Query("user_id") userId: Int,
        @Query("rate_id") rateId: Int?,
        @Query("locale") locale: String,
    ): Single<StoreResponse<ReviewsResponse>>

    @GET("1/user/capabilities")
    fun getUserCapabilities(): Single<StoreResponse<UserCapabilitiesResponse>>

    @DELETE("1/user/eliminate")
    fun eliminateUser(
        @Query("user_id") userId: Int
    ): Single<StoreResponse<EliminateUserResponse>>

    @GET("1/startup")
    fun getStartup(): Single<StoreResponse<StartupResponse>>

    @GET("1/app/rating")
    fun getRatings(
        @Query("app_id") appId: String,
        @Query("rate_id") rateId: Int?,
        @Query("count") count: Int?,
        @Query("scope") scope: String? = null,
    ): Single<StoreResponse<RatingsResponse>>

    @DELETE("1/app/rate/delete")
    fun deleteRating(
        @Query("rate_id") rateId: Int
    ): Single<StoreResponse<DeleteRatingResponse>>

    @POST("1/user/set_name")
    fun setUserName(
        @Query("name") name: String,
    ): Single<StoreResponse<SetUserNameResponse>>

    /**
     * Patch the caller's profile. Each part is independently
     * optional: a missing part leaves the column untouched, a
     * present-empty part clears it. The avatar pipeline is the
     * same: a non-empty file part replaces, a 0-byte file part
     * clears.
     *
     * The wire-side semantics drive the in-memory contract — see
     * [com.tomclaw.appsend.screen.edit_profile.EditProfileInteractor]
     * for the multipart construction that preserves "absent vs
     * present-empty".
     */
    @Multipart
    @PATCH("2/user/profile")
    fun updateProfile(
        @Part("name") name: okhttp3.RequestBody?,
        @Part("bio") bio: okhttp3.RequestBody?,
        @Part avatar: MultipartBody.Part?,
        @Part("content_filter") contentFilter: okhttp3.RequestBody?,
    ): Single<StoreResponse<ProfileResponse>>

    @POST("1/feed/subscribe")
    fun subscribe(
        @Query("pub_id") pubId: Int,
    ): Single<StoreResponse<SubscribeResponse>>

    @POST("1/feed/unsubscribe")
    fun unsubscribe(
        @Query("pub_id") pubId: Int,
    ): Single<StoreResponse<UnsubscribeResponse>>

    @GET("1/feed/subscribers/list")
    fun getSubscribersList(
        @Query("user_id") userId: Int?,
        @Query("id") rowId: Int?,
    ): Single<StoreResponse<SubscribersResponse>>

    @GET("1/feed/publishers/list")
    fun getPublishersList(
        @Query("user_id") userId: Int?,
        @Query("id") rowId: Int?,
    ): Single<StoreResponse<PublishersResponse>>

    @GET("1/feed/read")
    fun readFeed(
        @Query("post_id") postId: Int?,
    ): Single<StoreResponse<ReadResponse>>

    @GET("1/feed/list")
    fun getFeedList(
        @Query("user_id") userId: Int?,
        @Query("post_id") postId: Int?,
        @Query("direction") direction: String?,
    ): Single<StoreResponse<FeedResponse>>

    @POST("1/app/updates")
    fun checkUpdates(
        @Body request: CheckUpdatesRequest
    ): Single<StoreResponse<CheckUpdatesResponse>>

    @FormUrlEncoded
    @POST("1/feed/post")
    fun postFeed(
        @Field("text") text: String,
        @Field("scr_ids") scrIds: List<String>?,
        @Field("react_ids") reactionIds: List<String>?,
    ): Single<StoreResponse<FeedPostResponse>>

    @Multipart
    @POST("1/screenshot/upload")
    fun uploadScreenshots(
        @Part images: List<MultipartBody.Part>,
    ): Single<StoreResponse<UploadScreenshotsResponse>>

    @DELETE("1/feed/delete")
    fun deletePost(
        @Query("post_id") postId: Int
    ): Single<StoreResponse<DeletePostResponse>>

    @DELETE("1/feed/config")
    fun feedConfig(): Single<StoreResponse<FeedConfigResponse>>

    @FormUrlEncoded
    @POST("1/feed/reaction")
    fun feedReaction(
        @Field("tag") tag: String,
        @Field("react_id") reactId: String,
    ): Single<StoreResponse<FeedReactionResponse>>

    @GET("1/user/downloaded/list")
    fun getDownloadsList(
        @Query("user_id") userId: Int,
        @Query("app_id") appId: String?,
        @Query("locale") locale: String
    ): Single<StoreResponse<DownloadsResponse>>

    @DELETE("1/user/downloaded/delete")
    fun deleteDownloaded(
        @Query("app_id") appId: String
    ): Single<StoreResponse<DeleteDownloadedResponse>>

    // reasonCode names the catalog reason the author is shown; comment
    // is the moderator's own words, optional unless the reason demands
    // one.
    @FormUrlEncoded
    @POST("1/app/unlink")
    fun unlink(
        @Field("app_id") appId: String,
        @Field("reason_code") reasonCode: Int,
        @Field("comment") comment: String,
    ): Single<StoreResponse<RestrictResponse>>

    // An author hiding their own app owes no explanation, so both
    // fields go out empty in that case and the server records it as the
    // author's own action.
    @FormUrlEncoded
    @POST("1/app/unpublish")
    fun unpublish(
        @Field("app_id") appId: String,
        @Field("reason_code") reasonCode: Int? = null,
        @Field("comment") comment: String? = null,
    ): Single<StoreResponse<RestrictResponse>>

    @FormUrlEncoded
    @POST("1/app/scan")
    fun requestSecurityScan(
        @Field("app_id") appId: String,
    ): Single<StoreResponse<RequestScanResponse>>

    @FormUrlEncoded
    @POST("1/app/ai_review")
    fun requestAIReview(
        @Field("app_id") appId: String,
    ): Single<StoreResponse<RequestAIReviewResponse>>

}

const val RATING_SCOPE_BUILD = "build"
