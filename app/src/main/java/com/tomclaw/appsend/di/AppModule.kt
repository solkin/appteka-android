package com.tomclaw.appsend.di

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.gson.Gson
import com.tomclaw.appsend.BuildConfig
import com.google.gson.GsonBuilder
import com.tomclaw.appsend.analytics.EnvironmentProviderImpl
import com.tomclaw.appsend.categories.CategoriesInteractor
import com.tomclaw.appsend.categories.CategoriesInteractorImpl
import com.tomclaw.appsend.core.ApiHolder
import com.tomclaw.appsend.core.AppInfoProvider
import com.tomclaw.appsend.core.AppInfoProviderImpl
import com.tomclaw.appsend.core.BANANALYTICS_API_KEY
import com.tomclaw.appsend.core.BANANALYTICS_URL
import com.tomclaw.appsend.core.DeviceIdProvider
import com.tomclaw.appsend.core.DeviceIdProviderImpl
import com.tomclaw.appsend.core.HostProvider
import com.tomclaw.appsend.core.HostProviderImpl
import com.tomclaw.appsend.core.HttpClientHolder
import com.tomclaw.appsend.core.HttpClientHolderImpl
import com.tomclaw.appsend.core.MigrationManager
import com.tomclaw.appsend.core.MigrationManagerImpl
import com.tomclaw.appsend.core.PackageInfoProvider
import com.tomclaw.appsend.core.PackageInfoProviderImpl
import com.tomclaw.appsend.core.PersistentCookieJar
import com.tomclaw.appsend.core.ProxyChecker
import com.tomclaw.appsend.core.ProxyCheckerImpl
import com.tomclaw.appsend.core.ProxyConfigProvider
import com.tomclaw.appsend.core.ProxyConfigProviderImpl
import com.tomclaw.appsend.core.StandByApi
import com.tomclaw.appsend.core.StoreApi
import com.tomclaw.appsend.core.StreamsProvider
import com.tomclaw.appsend.core.permissions.UserCapabilitiesInteractor
import com.tomclaw.appsend.core.permissions.UserCapabilitiesInteractorImpl
import com.tomclaw.appsend.core.permissions.UserCapabilitiesProvider
import com.tomclaw.appsend.core.permissions.UserCapabilitiesProviderImpl
import com.tomclaw.appsend.core.StreamsProviderImpl
import com.tomclaw.appsend.core.TimeProvider
import com.tomclaw.appsend.core.TimeProviderImpl
import com.tomclaw.appsend.core.UserAgentProvider
import com.tomclaw.appsend.core.UserAgentProviderImpl
import com.tomclaw.appsend.delivery.AppDelivery
import com.tomclaw.appsend.delivery.AppDeliveryImpl
import com.tomclaw.appsend.download.ApkStorage
import com.tomclaw.appsend.download.DownloadManager
import com.tomclaw.appsend.download.DownloadManagerImpl
import com.tomclaw.appsend.download.DownloadNotifications
import com.tomclaw.appsend.download.DownloadNotificationsImpl
import com.tomclaw.appsend.download.LegacyApkStorage
import com.tomclaw.appsend.download.MediaStoreApkStorage
import com.tomclaw.appsend.dto.DeviceInfo
import com.tomclaw.appsend.install.AppInstaller
import com.tomclaw.appsend.install.AppInstallerImpl
import com.tomclaw.appsend.install.InstallPreferences
import com.tomclaw.appsend.install.InstallPreferencesImpl
import com.tomclaw.appsend.install.InstallTracker
import com.tomclaw.appsend.install.SessionInstallMethod
import com.tomclaw.appsend.install.SystemInstallMethod
import com.tomclaw.appsend.screen.details.DetailsDeepLinkParser
import com.tomclaw.appsend.screen.details.DetailsDeepLinkParserImpl
import com.tomclaw.appsend.screen.installed.InstalledInfoProvider
import com.tomclaw.appsend.screen.installed.InstalledInfoProviderImpl
import com.tomclaw.appsend.screen.installed.InstalledPreferencesProvider
import com.tomclaw.appsend.screen.installed.InstalledPreferencesProviderImpl
import com.tomclaw.appsend.screen.installed.InstalledUpdatesInteractor
import com.tomclaw.appsend.screen.installed.InstalledUpdatesInteractorImpl
import com.tomclaw.appsend.screen.installed.InstalledUpdatesProvider
import com.tomclaw.appsend.screen.installed.InstalledUpdatesProviderImpl
import com.tomclaw.appsend.screen.profile.ProfileDeepLinkParser
import com.tomclaw.appsend.screen.profile.ProfileDeepLinkParserImpl
import com.tomclaw.appsend.upload.UploadManager
import com.tomclaw.appsend.upload.UploadManagerImpl
import com.tomclaw.appsend.upload.UploadNotifications
import com.tomclaw.appsend.upload.UploadNotificationsImpl
import com.tomclaw.appsend.user.ModerationProvider
import com.tomclaw.appsend.user.ModerationProviderImpl
import com.tomclaw.appsend.Appteka
import com.tomclaw.appsend.util.ActivityStarter
import com.tomclaw.appsend.util.Analytics
import com.tomclaw.appsend.util.AnalyticsImpl
import com.tomclaw.appsend.util.EditionKeyProvider
import com.tomclaw.appsend.util.EditionKeyProviderImpl
import com.tomclaw.appsend.util.Logger
import com.tomclaw.appsend.util.LoggerImpl
import com.tomclaw.appsend.util.PackageObserver
import com.tomclaw.appsend.util.PackageObserverImpl
import com.tomclaw.appsend.util.ResumedActivities
import com.tomclaw.appsend.util.SchedulersFactory
import com.tomclaw.appsend.util.SchedulersFactoryImpl
import com.tomclaw.appsend.util.ThemeManager
import com.tomclaw.bananalytics.Bananalytics
import com.tomclaw.bananalytics.BananalyticsConfig
import com.tomclaw.bananalytics.BananalyticsImpl
import com.tomclaw.bananalytics.EnvironmentProvider
import com.tomclaw.cache.DiskLruCache
import dagger.Module
import dagger.Provides
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Named
import javax.inject.Singleton

@Module
class AppModule(private val app: Application) {

    @Provides
    @Singleton
    internal fun provideContext(): Context = app

    @Provides
    @Singleton
    internal fun provideThemeManager(): ThemeManager = (app as Appteka).themeManager

    @Provides
    @Singleton
    internal fun provideSchedulersFactory(): SchedulersFactory = SchedulersFactoryImpl()

    @Provides
    @Singleton
    @Named(USER_DIR)
    fun provideFilesDir(): File = app.filesDir

    @Provides
    @Singleton
    @Named(PICKED_MEDIA_CACHE)
    internal fun providePickedMediaCache(context: Context): DiskLruCache {
        val dir = File(context.cacheDir, "picked_media").apply { mkdirs() }
        return DiskLruCache.create(dir, PICKED_MEDIA_CACHE_SIZE)
    }

    @Provides
    @Singleton
    internal fun provideDevice(): DeviceInfo = DeviceInfo(
        // A firmware list with an empty entry would make every request invalid.
        abis = Build.SUPPORTED_ABIS.filter { it.isNotBlank() },
        sdk = Build.VERSION.SDK_INT,
    )

    @Provides
    @Singleton
    internal fun provideApkStorage(context: Context): ApkStorage {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStoreApkStorage(context)
        } else {
            LegacyApkStorage(context)
        }
    }

    @Provides
    @Singleton
    internal fun provideLogger(): Logger = LoggerImpl()

    @Provides
    @Singleton
    internal fun provideLocale(): Locale = Locale.getDefault()

    @Provides
    @Singleton
    @Named(TIME_FORMATTER)
    internal fun provideTimeFormatter(locale: Locale): DateFormat =
        SimpleDateFormat("HH:mm", locale)

    @Provides
    @Singleton
    @Named(DATE_FORMATTER)
    internal fun provideDateFormatter(locale: Locale): DateFormat =
        SimpleDateFormat("dd.MM.yy", locale)

    @Provides
    @Singleton
    internal fun provideTimeProvider(context: Context): TimeProvider = TimeProviderImpl(context)

    @Provides
    @Singleton
    internal fun provideUserAgentProvider(
        appInfoProvider: AppInfoProvider,
        locale: Locale
    ): UserAgentProvider = UserAgentProviderImpl(appInfoProvider, locale)

    @Provides
    @Singleton
    internal fun provideDeviceIdProvider(
        @Named(USER_DIR) filesDir: File
    ): DeviceIdProvider =
        DeviceIdProviderImpl(app, filesDir)

    @Provides
    @Singleton
    internal fun provideAppInfoProvider(
        packageManager: PackageManager,
        locale: Locale
    ): AppInfoProvider = AppInfoProviderImpl(app, packageManager, locale)

    @Provides
    @Singleton
    internal fun provideMigrationManager(appInfoProvider: AppInfoProvider): MigrationManager =
        MigrationManagerImpl(app, appInfoProvider)

    @Provides
    @Singleton
    internal fun provideEnvironmentProvider(
        locale: Locale,
        appInfoProvider: AppInfoProvider,
        deviceIdProvider: DeviceIdProvider,
    ): EnvironmentProvider = EnvironmentProviderImpl(locale, appInfoProvider, deviceIdProvider)

    @Provides
    @Singleton
    internal fun provideBananalyticsConfig(): BananalyticsConfig = BananalyticsConfig(
        baseUrl = BANANALYTICS_URL,
        apiKey = BANANALYTICS_API_KEY,
    )

    @Provides
    @Singleton
    internal fun provideBananalytics(
        @Named(USER_DIR) filesDir: File,
        config: BananalyticsConfig,
        environmentProvider: EnvironmentProvider,
    ): Bananalytics = BananalyticsImpl(
        filesDir = filesDir,
        config = config,
        environmentProvider = environmentProvider,
        isDebug = BuildConfig.DEBUG
    )

    @Provides
    @Singleton
    internal fun provideDownloadNotifications(analytics: Analytics): DownloadNotifications =
        DownloadNotificationsImpl(app, analytics)

    @Provides
    @Singleton
    internal fun provideUploadNotifications(analytics: Analytics): UploadNotifications =
        UploadNotificationsImpl(app, analytics)

    @Provides
    @Singleton
    internal fun provideModerationProvider(): ModerationProvider = ModerationProviderImpl()

    @Provides
    @Singleton
    internal fun provideInstalledInfoProvider(
        packageManager: PackageManager,
    ): InstalledInfoProvider = InstalledInfoProviderImpl(packageManager)

    @Provides
    @Singleton
    internal fun provideInstalledPreferencesProvider(
        context: Context,
    ): InstalledPreferencesProvider = InstalledPreferencesProviderImpl(context)

    @Provides
    @Singleton
    internal fun provideInstalledUpdatesProvider(): InstalledUpdatesProvider =
        InstalledUpdatesProviderImpl()

    @Provides
    @Singleton
    internal fun provideInstalledUpdatesInteractor(
        api: StoreApi,
        locale: Locale,
        infoProvider: InstalledInfoProvider,
        preferencesProvider: InstalledPreferencesProvider,
        packageObserver: PackageObserver,
        updatesProvider: InstalledUpdatesProvider,
        schedulers: SchedulersFactory,
    ): InstalledUpdatesInteractor = InstalledUpdatesInteractorImpl(
        api,
        locale,
        infoProvider,
        preferencesProvider,
        packageObserver,
        updatesProvider,
        schedulers,
    )

    @Provides
    @Singleton
    internal fun provideUserCapabilitiesProvider(): UserCapabilitiesProvider =
        UserCapabilitiesProviderImpl()

    @Provides
    @Singleton
    internal fun provideUserCapabilitiesInteractor(
        api: StoreApi,
        provider: UserCapabilitiesProvider,
        schedulers: SchedulersFactory,
    ): UserCapabilitiesInteractor =
        UserCapabilitiesInteractorImpl(api, provider, schedulers)

    @Provides
    @Singleton
    internal fun provideCategoriesInteractor(
        api: StoreApi,
        schedulers: SchedulersFactory
    ): CategoriesInteractor = CategoriesInteractorImpl(api, schedulers)

    @Provides
    @Singleton
    internal fun provideGson(): Gson = GsonBuilder().create()

    @Provides
    @Singleton
    internal fun provideAnalytics(
        bananalytics: Bananalytics
    ): Analytics = AnalyticsImpl(bananalytics)

    @Provides
    @Singleton
    internal fun providePackageObserver(
        context: Context
    ): PackageObserver = PackageObserverImpl(context, context.packageManager)

    @Provides
    @Singleton
    internal fun provideEditionKeyProvider(
        packageManager: PackageManager
    ): EditionKeyProvider = EditionKeyProviderImpl(packageManager)

    @Provides
    @Singleton
    internal fun provideManager(
        context: Context
    ): PackageManager = context.packageManager

    @Provides
    @Singleton
    internal fun provideDownloadManager(
        apkStorage: ApkStorage,
        cookieJar: CookieJar,
        proxyConfigProvider: ProxyConfigProvider,
        userAgentProvider: UserAgentProvider,
        hostProvider: HostProvider,
    ): DownloadManager = DownloadManagerImpl(apkStorage, cookieJar, proxyConfigProvider, userAgentProvider, hostProvider)

    @Provides
    @Singleton
    internal fun provideInstallTracker(): InstallTracker = InstallTracker()

    @Provides
    @Singleton
    internal fun provideInstallPreferences(context: Context): InstallPreferences =
        InstallPreferencesImpl(context)

    @Provides
    @Singleton
    internal fun provideResumedActivities(): ResumedActivities = ResumedActivities()

    @Provides
    @Singleton
    internal fun provideActivityStarter(activities: ResumedActivities): ActivityStarter = activities

    @Provides
    @Singleton
    internal fun provideSessionInstallMethod(
        context: Context,
        tracker: InstallTracker,
        notifications: DownloadNotifications,
        analytics: Analytics,
        activities: ActivityStarter,
    ): SessionInstallMethod = SessionInstallMethod(context, tracker, notifications, analytics, activities)

    @Provides
    @Singleton
    internal fun provideAppInstaller(
        context: Context,
        preferences: InstallPreferences,
        tracker: InstallTracker,
        session: SessionInstallMethod,
        activities: ActivityStarter,
        notifications: DownloadNotifications,
    ): AppInstaller = AppInstallerImpl(
        preferences,
        tracker,
        session,
        SystemInstallMethod(context, activities, notifications),
    )

    @Provides
    @Singleton
    internal fun provideAppDelivery(
        downloadManager: DownloadManager,
        appInstaller: AppInstaller,
        schedulers: SchedulersFactory,
    ): AppDelivery = AppDeliveryImpl(downloadManager, appInstaller, schedulers)

    @Provides
    @Singleton
    internal fun provideUploadManager(
        context: Context,
        cookieJar: CookieJar,
        proxyConfigProvider: ProxyConfigProvider,
        hostProvider: HostProvider,
        api: StoreApi,
        gson: Gson
    ): UploadManager = UploadManagerImpl(context, cookieJar, proxyConfigProvider, hostProvider, api, gson)

    @Provides
    @Singleton
    internal fun provideHostProvider(): HostProvider = HostProviderImpl(app)

    @Provides
    @Singleton
    internal fun provideCookieJar(
        @Named(USER_DIR) filesDir: File,
        hostProvider: HostProvider,
    ): CookieJar = PersistentCookieJar(filesDir, isStoreHost = hostProvider::isStoreHost)

    @Provides
    @Singleton
    internal fun provideProxyConfigProvider(): ProxyConfigProvider =
        ProxyConfigProviderImpl(app)

    @Provides
    @Singleton
    internal fun provideProxyChecker(hostProvider: HostProvider): ProxyChecker =
        ProxyCheckerImpl(hostProvider)

    @Provides
    @Singleton
    internal fun provideHttpClientHolder(
        cookieJar: CookieJar,
        userAgentProvider: UserAgentProvider,
        deviceIdProvider: DeviceIdProvider,
        appInfoProvider: AppInfoProvider,
        device: DeviceInfo,
        proxyConfigProvider: ProxyConfigProvider,
        hostProvider: HostProvider,
    ): HttpClientHolderImpl = HttpClientHolderImpl(
        app = app,
        cookieJar = cookieJar,
        userAgentProvider = userAgentProvider,
        deviceIdProvider = deviceIdProvider,
        appInfoProvider = appInfoProvider,
        device = device,
        proxyConfigProvider = proxyConfigProvider,
        hostProvider = hostProvider,
    )

    @Provides
    @Singleton
    internal fun provideHttpClientHolderInterface(
        holder: HttpClientHolderImpl
    ): HttpClientHolder = holder

    @Provides
    @Singleton
    internal fun provideOkHttpClient(holder: HttpClientHolder): OkHttpClient = holder.getClient()

    @Provides
    @Singleton
    internal fun provideApiHolder(
        httpClientHolder: HttpClientHolder,
        gson: Gson
    ): ApiHolder = ApiHolder(httpClientHolder, gson)

    @Provides
    @Singleton
    internal fun provideStoreApi(apiHolder: ApiHolder): StoreApi = apiHolder.storeApi

    @Provides
    @Singleton
    internal fun provideStandByApi(apiHolder: ApiHolder): StandByApi = apiHolder.standByApi

    @Provides
    @Singleton
    internal fun provideStreamsProvider(httpClientHolder: HttpClientHolder): StreamsProvider =
        StreamsProviderImpl(context = app, httpClientHolder)

    @Provides
    @Singleton
    internal fun providePackageInfoProvider(packageManager: PackageManager): PackageInfoProvider =
        PackageInfoProviderImpl(packageManager)

    @Provides
    @Singleton
    internal fun provideDetailsDeepLinkParser(hostProvider: HostProvider): DetailsDeepLinkParser =
        DetailsDeepLinkParserImpl(hostProvider)

    @Provides
    @Singleton
    internal fun provideProfileDeepLinkParser(hostProvider: HostProvider): ProfileDeepLinkParser =
        ProfileDeepLinkParserImpl(hostProvider)

}

const val TIME_FORMATTER = "TimeFormatter"
const val DATE_FORMATTER = "DateFormatter"
const val USER_DIR = "user"
const val PICKED_MEDIA_CACHE = "PickedMediaCache"

private const val PICKED_MEDIA_CACHE_SIZE = 10L * 1024 * 1024
