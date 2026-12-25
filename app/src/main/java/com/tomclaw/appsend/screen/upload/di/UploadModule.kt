package com.tomclaw.appsend.screen.upload.di

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import com.tomclaw.appsend.util.adapter.ItemBinder
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.SimpleAdapterPresenter
import com.tomclaw.appsend.util.adapter.ItemBlueprint
import com.tomclaw.appsend.categories.CategoriesInteractor
import com.tomclaw.appsend.categories.CategoryConverter
import com.tomclaw.appsend.categories.CategoryConverterImpl
import com.tomclaw.appsend.core.PackageInfoProvider
import com.tomclaw.appsend.core.StoreApi
import com.tomclaw.appsend.core.StreamsProvider
import com.tomclaw.appsend.screen.upload.DescriptionValidator
import com.tomclaw.appsend.screen.upload.DescriptionValidatorImpl
import com.tomclaw.appsend.screen.upload.UploadConverter
import com.tomclaw.appsend.screen.upload.UploadConverterImpl
import com.tomclaw.appsend.screen.upload.UploadInteractor
import com.tomclaw.appsend.screen.upload.UploadInteractorImpl
import com.tomclaw.appsend.screen.upload.UploadPreferencesProvider
import com.tomclaw.appsend.screen.upload.UploadPreferencesProviderImpl
import com.tomclaw.appsend.screen.upload.UploadPresenter
import com.tomclaw.appsend.screen.upload.UploadPresenterImpl
import com.tomclaw.appsend.screen.upload.UploadResourceProvider
import com.tomclaw.appsend.screen.upload.UploadResourceProviderImpl
import com.tomclaw.appsend.screen.upload.adapter.category.SelectCategoryItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.category.SelectCategoryItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.description.DescriptionItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.description.DescriptionItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.exclusive.ExclusiveItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.exclusive.ExclusiveItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.listing_toggle.ListingToggleItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.listing_toggle.ListingToggleItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.notice.NoticeItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.notice.NoticeItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.open_source.OpenSourceItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.open_source.OpenSourceItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.origin.OriginItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.origin.OriginItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.other_versions.OtherVersionsItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.other_versions.OtherVersionsItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.prefill_version.PrefillVersionItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.prefill_version.PrefillVersionItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.screen_append.ScreenAppendItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.screen_append.ScreenAppendItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.screen_image.ScreenImageItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.screen_image.ScreenImageItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.screenshots.ScreenshotsItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.screenshots.ScreenshotsItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.select_app.SelectAppItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.select_app.SelectAppItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.selected_app.SelectedAppItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.selected_app.SelectedAppItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.selected_app.SelectedAppResourceProvider
import com.tomclaw.appsend.screen.upload.adapter.selected_app.SelectedAppResourceProviderImpl
import com.tomclaw.appsend.screen.upload.adapter.submit.SubmitItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.submit.SubmitItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.whats_new.WhatsNewItemBlueprint
import com.tomclaw.appsend.screen.upload.adapter.whats_new.WhatsNewItemPresenter
import com.tomclaw.appsend.screen.upload.dto.UploadBaseVersion
import com.tomclaw.appsend.upload.UploadApk
import com.tomclaw.appsend.upload.UploadInfo
import com.tomclaw.appsend.upload.UploadManager
import com.tomclaw.appsend.upload.UploadPackage
import com.tomclaw.appsend.util.EditionKeyProvider
import com.tomclaw.appsend.util.PerActivity
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.bananalytics.Bananalytics
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.multibindings.IntoSet
import java.util.Locale
import javax.inject.Named

@Module
class UploadModule(
    private val context: Context,
    private val pkg: UploadPackage?,
    private val apk: UploadApk?,
    private val meta: UploadInfo?,
    private val baseVersion: UploadBaseVersion?,
    private val state: Bundle?
) {

    @Provides
    @PerActivity
    internal fun providePresenter(
        bananalytics: Bananalytics,
        interactor: UploadInteractor,
        categoriesInteractor: CategoriesInteractor,
        categoryConverter: CategoryConverter,
        uploadConverter: UploadConverter,
        descriptionValidator: DescriptionValidator,
        @Named(UPLOAD_ADAPTER_PRESENTER) adapterPresenter: Lazy<AdapterPresenter>,
        uploadManager: UploadManager,
        packageInfoProvider: PackageInfoProvider,
        preferences: UploadPreferencesProvider,
        capabilitiesProvider: com.tomclaw.appsend.core.permissions.UserCapabilitiesProvider,
        schedulers: SchedulersFactory
    ): UploadPresenter = UploadPresenterImpl(
        pkg,
        apk,
        meta,
        baseVersion,
        bananalytics,
        interactor,
        categoriesInteractor,
        categoryConverter,
        uploadConverter,
        descriptionValidator,
        adapterPresenter,
        uploadManager,
        packageInfoProvider,
        preferences,
        capabilitiesProvider,
        schedulers,
        state
    )

    @Provides
    @PerActivity
    internal fun provideInteractor(
        api: StoreApi,
        locale: Locale,
        streamsProvider: StreamsProvider,
        editionKeyProvider: EditionKeyProvider,
        schedulers: SchedulersFactory
    ): UploadInteractor =
        UploadInteractorImpl(api, locale, context, streamsProvider, editionKeyProvider, schedulers)

    @Provides
    @PerActivity
    internal fun provideCategoryConverter(locale: Locale): CategoryConverter =
        CategoryConverterImpl(locale)

    @Provides
    @PerActivity
    internal fun provideUploadPreferencesProvider(): UploadPreferencesProvider {
        return UploadPreferencesProviderImpl(context)
    }

    @Provides
    @PerActivity
    internal fun provideUploadResourceProvider(
        locale: Locale
    ): UploadResourceProvider {
        return UploadResourceProviderImpl(context.resources, locale)
    }

    @Provides
    @PerActivity
    internal fun provideDescriptionValidator(): DescriptionValidator {
        return DescriptionValidatorImpl()
    }

    @Provides
    @PerActivity
    internal fun provideUploadConverterProvider(
        resourceProvider: UploadResourceProvider,
        descriptionValidator: DescriptionValidator
    ): UploadConverter {
        return UploadConverterImpl(resourceProvider, descriptionValidator)
    }

    @Provides
    @PerActivity
    @Named(UPLOAD_ADAPTER_PRESENTER)
    internal fun provideUploadAdapterPresenter(binder: ItemBinder): AdapterPresenter {
        return SimpleAdapterPresenter(binder)
    }

    @Provides
    @PerActivity
    @Named(SCREENSHOT_ADAPTER_PRESENTER)
    internal fun provideScreenshotAdapterPresenter(binder: ItemBinder): AdapterPresenter {
        return SimpleAdapterPresenter(binder)
    }

    @Provides
    @PerActivity
    internal fun provideItemBinder(
        blueprintSet: Set<@JvmSuppressWildcards ItemBlueprint<*, *>>
    ): ItemBinder {
        return ItemBinder.Builder().apply {
            blueprintSet.forEach { registerItem(it) }
        }.build()
    }

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideSelectAppItemBlueprint(
        presenter: SelectAppItemPresenter
    ): ItemBlueprint<*, *> = SelectAppItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideSelectAppItemPresenter(
        presenter: UploadPresenter
    ) = SelectAppItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideSelectedAppItemBlueprint(
        presenter: SelectedAppItemPresenter
    ): ItemBlueprint<*, *> = SelectedAppItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideSelectedAppItemPresenter(
        presenter: UploadPresenter,
        resourceProvider: SelectedAppResourceProvider,
        packageManager: PackageManager,
    ) = SelectedAppItemPresenter(presenter, resourceProvider, packageManager)

    @Provides
    @PerActivity
    internal fun provideSelectedAppResourceProvider(): SelectedAppResourceProvider =
        SelectedAppResourceProviderImpl(context.resources)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideNoticeItemBlueprint(
        presenter: NoticeItemPresenter
    ): ItemBlueprint<*, *> = NoticeItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideNoticeItemPresenter(
        presenter: UploadPresenter
    ) = NoticeItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideSelectCategoryItemBlueprint(
        presenter: SelectCategoryItemPresenter
    ): ItemBlueprint<*, *> = SelectCategoryItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideSelectCategoryItemPresenter(
        presenter: UploadPresenter
    ) = SelectCategoryItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideWhatsNewItemBlueprint(
        presenter: WhatsNewItemPresenter
    ): ItemBlueprint<*, *> = WhatsNewItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideWhatsNewItemPresenter(
        presenter: UploadPresenter
    ) = WhatsNewItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideDescriptionItemBlueprint(
        presenter: DescriptionItemPresenter
    ): ItemBlueprint<*, *> = DescriptionItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideDescriptionItemPresenter(
        presenter: UploadPresenter
    ) = DescriptionItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideExclusiveItemBlueprint(
        presenter: ExclusiveItemPresenter
    ): ItemBlueprint<*, *> = ExclusiveItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideExclusiveItemPresenter(
        presenter: UploadPresenter
    ) = ExclusiveItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideOriginItemBlueprint(
        presenter: OriginItemPresenter
    ): ItemBlueprint<*, *> = OriginItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideOriginItemPresenter(
        presenter: UploadPresenter
    ) = OriginItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideOpenSourceItemBlueprint(
        presenter: OpenSourceItemPresenter
    ): ItemBlueprint<*, *> = OpenSourceItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideOpenSourceItemPresenter(
        presenter: UploadPresenter
    ) = OpenSourceItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideSubmitItemBlueprint(
        presenter: SubmitItemPresenter
    ): ItemBlueprint<*, *> = SubmitItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideSubmitItemPresenter(
        presenter: UploadPresenter
    ) = SubmitItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideOtherVersionsItemBlueprint(
        presenter: OtherVersionsItemPresenter
    ): ItemBlueprint<*, *> = OtherVersionsItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideOtherVersionsItemPresenter(
        presenter: UploadPresenter
    ) = OtherVersionsItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideListingToggleItemBlueprint(
        presenter: ListingToggleItemPresenter
    ): ItemBlueprint<*, *> = ListingToggleItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideListingToggleItemPresenter(
        presenter: UploadPresenter
    ) = ListingToggleItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun providePrefillVersionItemBlueprint(
        presenter: PrefillVersionItemPresenter
    ): ItemBlueprint<*, *> = PrefillVersionItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun providePrefillVersionItemPresenter(
        presenter: UploadPresenter
    ) = PrefillVersionItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideScreenshotsItemBlueprint(
        presenter: ScreenshotsItemPresenter,
        @Named(SCREENSHOT_ADAPTER_PRESENTER) adapterPresenter: Lazy<AdapterPresenter>,
        binder: Lazy<ItemBinder>,
    ): ItemBlueprint<*, *> = ScreenshotsItemBlueprint(presenter, adapterPresenter, binder)

    @Provides
    @PerActivity
    internal fun provideScreenshotsItemPresenter(
        presenter: UploadPresenter,
        @Named(SCREENSHOT_ADAPTER_PRESENTER) adapterPresenter: Lazy<AdapterPresenter>,
    ) = ScreenshotsItemPresenter(presenter, adapterPresenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideScreenAppendItemBlueprint(
        presenter: ScreenAppendItemPresenter
    ): ItemBlueprint<*, *> = ScreenAppendItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideScreenAppendItemPresenter(
        presenter: UploadPresenter
    ) = ScreenAppendItemPresenter(presenter)

    @Provides
    @IntoSet
    @PerActivity
    internal fun provideScreenImageItemBlueprint(
        presenter: ScreenImageItemPresenter
    ): ItemBlueprint<*, *> = ScreenImageItemBlueprint(presenter)

    @Provides
    @PerActivity
    internal fun provideScreenImageItemPresenter(
        presenter: UploadPresenter
    ) = ScreenImageItemPresenter(presenter)

}

const val UPLOAD_ADAPTER_PRESENTER = "UploadAdapterPresenter"
const val SCREENSHOT_ADAPTER_PRESENTER = "ScreenshotAdapterPresenter"
