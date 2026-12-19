package com.tomclaw.appsend.di

import com.tomclaw.appsend.core.HostProvider
import com.tomclaw.appsend.core.MigrationManager
import com.tomclaw.appsend.screen.details.DetailsDeepLinkParser
import com.tomclaw.appsend.screen.profile.ProfileDeepLinkParser
import com.tomclaw.appsend.download.di.DownloadServiceComponent
import com.tomclaw.appsend.download.di.DownloadServiceModule
import com.tomclaw.appsend.install.InstallActivity
import com.tomclaw.appsend.install.InstallFailureActivity
import com.tomclaw.appsend.install.InstallResultReceiver
import com.tomclaw.appsend.install.InstallService
import com.tomclaw.appsend.util.Analytics
import com.tomclaw.appsend.util.ResumedActivities
import com.tomclaw.bananalytics.Bananalytics
import com.tomclaw.appsend.screen.about.di.AboutComponent
import com.tomclaw.appsend.screen.about.di.AboutModule
import com.tomclaw.appsend.screen.agreement.di.AgreementComponent
import com.tomclaw.appsend.screen.agreement.di.AgreementModule
import com.tomclaw.appsend.screen.avatar_crop.di.AvatarCropComponent
import com.tomclaw.appsend.screen.avatar_crop.di.AvatarCropModule
import com.tomclaw.appsend.screen.bdui.di.BduiScreenComponent
import com.tomclaw.appsend.screen.bdui.di.BduiScreenModule
import com.tomclaw.appsend.screen.auth.request_code.di.RequestCodeComponent
import com.tomclaw.appsend.screen.auth.request_code.di.RequestCodeModule
import com.tomclaw.appsend.screen.auth.verify_code.di.VerifyCodeComponent
import com.tomclaw.appsend.screen.auth.verify_code.di.VerifyCodeModule
import com.tomclaw.appsend.screen.change_email.di.ChangeEmailComponent
import com.tomclaw.appsend.screen.change_email.di.ChangeEmailModule
import com.tomclaw.appsend.screen.chat.di.ChatComponent
import com.tomclaw.appsend.screen.chat.di.ChatModule
import com.tomclaw.appsend.screen.create_chat.di.CreateChatComponent
import com.tomclaw.appsend.screen.create_chat.di.CreateChatModule
import com.tomclaw.appsend.screen.details.di.DetailsComponent
import com.tomclaw.appsend.screen.details.di.DetailsModule
import com.tomclaw.appsend.screen.distro.di.DistroComponent
import com.tomclaw.appsend.screen.distro.di.DistroModule
import com.tomclaw.appsend.screen.downloads.di.DownloadsComponent
import com.tomclaw.appsend.screen.downloads.di.DownloadsModule
import com.tomclaw.appsend.screen.edit_profile.di.EditProfileComponent
import com.tomclaw.appsend.screen.edit_profile.di.EditProfileModule
import com.tomclaw.appsend.screen.favorite.di.FavoriteComponent
import com.tomclaw.appsend.screen.favorite.di.FavoriteModule
import com.tomclaw.appsend.screen.feed.di.FeedComponent
import com.tomclaw.appsend.screen.feed.di.FeedModule
import com.tomclaw.appsend.screen.gallery.di.GalleryComponent
import com.tomclaw.appsend.screen.gallery.di.GalleryModule
import com.tomclaw.appsend.screen.home.di.HomeComponent
import com.tomclaw.appsend.screen.home.di.HomeModule
import com.tomclaw.appsend.screen.installed.di.InstalledComponent
import com.tomclaw.appsend.screen.installed.di.InstalledModule
import com.tomclaw.appsend.screen.moderation.di.ModerationComponent
import com.tomclaw.appsend.screen.moderation.di.ModerationModule
import com.tomclaw.appsend.screen.permissions.di.PermissionsComponent
import com.tomclaw.appsend.screen.permissions.di.PermissionsModule
import com.tomclaw.appsend.screen.post.di.PostComponent
import com.tomclaw.appsend.screen.post.di.PostModule
import com.tomclaw.appsend.screen.profile.di.ProfileComponent
import com.tomclaw.appsend.screen.profile.di.ProfileModule
import com.tomclaw.appsend.screen.rate.di.RateComponent
import com.tomclaw.appsend.screen.rate.di.RateModule
import com.tomclaw.appsend.screen.ratings.di.RatingsComponent
import com.tomclaw.appsend.screen.ratings.di.RatingsModule
import com.tomclaw.appsend.screen.restrict.di.RestrictComponent
import com.tomclaw.appsend.screen.restrict.di.RestrictModule
import com.tomclaw.appsend.screen.reviews.di.ReviewsComponent
import com.tomclaw.appsend.screen.reviews.di.ReviewsModule
import com.tomclaw.appsend.screen.search.di.SearchComponent
import com.tomclaw.appsend.screen.search.di.SearchModule
import com.tomclaw.appsend.screen.settings.di.SettingsActivityComponent
import com.tomclaw.appsend.screen.settings.di.SettingsActivityModule
import com.tomclaw.appsend.screen.settings.di.SettingsComponent
import com.tomclaw.appsend.screen.settings.di.SettingsModule
import com.tomclaw.appsend.screen.store.di.StoreComponent
import com.tomclaw.appsend.screen.store.di.StoreModule
import com.tomclaw.appsend.screen.users.di.SubscribersComponent
import com.tomclaw.appsend.screen.users.di.SubscribersModule
import com.tomclaw.appsend.screen.subscriptions.di.SubscriptionsComponent
import com.tomclaw.appsend.screen.subscriptions.di.SubscriptionsModule
import com.tomclaw.appsend.screen.topics.di.TopicsComponent
import com.tomclaw.appsend.screen.topics.di.TopicsModule
import com.tomclaw.appsend.screen.upload.di.UploadComponent
import com.tomclaw.appsend.screen.upload.di.UploadModule
import com.tomclaw.appsend.screen.uploads.di.UploadsComponent
import com.tomclaw.appsend.screen.uploads.di.UploadsModule
import com.tomclaw.appsend.upload.di.UploadServiceComponent
import com.tomclaw.appsend.upload.di.UploadServiceModule
import dagger.Component
import javax.inject.Singleton

@Singleton
@Component(modules = [AppModule::class])
interface AppComponent {

    fun moderationComponent(module: ModerationModule): ModerationComponent

    fun topicsComponent(module: TopicsModule): TopicsComponent

    fun chatComponent(module: ChatModule): ChatComponent

    fun createChatComponent(module: CreateChatModule): CreateChatComponent

    fun storeComponent(module: StoreModule): StoreComponent

    fun searchComponent(module: SearchModule): SearchComponent

    fun settingsActivityComponent(module: SettingsActivityModule): SettingsActivityComponent

    fun settingsComponent(module: SettingsModule): SettingsComponent

    fun detailsComponent(module: DetailsModule): DetailsComponent

    fun rateComponent(module: RateModule): RateComponent

    fun uploadComponent(module: UploadModule): UploadComponent

    fun downloadServiceComponent(module: DownloadServiceModule): DownloadServiceComponent

    fun uploadServiceComponent(module: UploadServiceModule): UploadServiceComponent

    fun favoriteComponent(module: FavoriteModule): FavoriteComponent

    fun requestCodeComponent(module: RequestCodeModule): RequestCodeComponent

    fun verifyCodeComponent(module: VerifyCodeModule): VerifyCodeComponent

    fun changeEmailComponent(module: ChangeEmailModule): ChangeEmailComponent

    fun editProfileComponent(module: EditProfileModule): EditProfileComponent

    fun avatarCropComponent(module: AvatarCropModule): AvatarCropComponent

    fun permissionsComponent(module: PermissionsModule): PermissionsComponent

    fun galleryComponent(module: GalleryModule): GalleryComponent

    fun profileComponent(module: ProfileModule): ProfileComponent

    fun reviewsComponent(module: ReviewsModule): ReviewsComponent

    fun homeComponent(module: HomeModule): HomeComponent

    fun ratingsComponent(module: RatingsModule): RatingsComponent

    fun agreementComponent(module: AgreementModule): AgreementComponent

    fun bduiScreenComponent(module: BduiScreenModule): BduiScreenComponent

    fun aboutComponent(module: AboutModule): AboutComponent

    fun installedComponent(module: InstalledModule): InstalledComponent

    fun distroComponent(module: DistroModule): DistroComponent

    fun subscribersComponent(module: SubscribersModule): SubscribersComponent

    fun subscriptionsComponent(module: SubscriptionsModule): SubscriptionsComponent

    fun feedComponent(module: FeedModule): FeedComponent

    fun postComponent(module: PostModule): PostComponent

    fun downloadComponent(module: DownloadsModule): DownloadsComponent

    fun restrictComponent(module: RestrictModule): RestrictComponent

    fun uploadsComponent(module: UploadsModule): UploadsComponent

    fun inject(receiver: InstallResultReceiver)

    fun inject(activity: InstallActivity)

    fun inject(activity: InstallFailureActivity)

    fun inject(service: InstallService)

    fun analytics(): Analytics

    fun bananalytics(): Bananalytics

    fun migrationManager(): MigrationManager

    fun hostProvider(): HostProvider

    fun resumedActivities(): ResumedActivities

    fun detailsDeepLinkParser(): DetailsDeepLinkParser

    fun profileDeepLinkParser(): ProfileDeepLinkParser

}
