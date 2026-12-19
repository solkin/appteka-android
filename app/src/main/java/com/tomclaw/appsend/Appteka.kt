package com.tomclaw.appsend

import android.app.Application
import android.content.Context
import android.util.Log
import com.tomclaw.appsend.analytics.AnalyticsActivityCallback
import com.tomclaw.appsend.di.AppComponent
import com.tomclaw.appsend.di.AppModule
import com.tomclaw.appsend.di.DaggerAppComponent
import com.tomclaw.appsend.util.ApkIconLoader
import com.tomclaw.appsend.util.AppIconLoader
import com.tomclaw.appsend.util.EdgeToEdgeActivityCallback
import com.tomclaw.appsend.util.MirrorUrlLoader
import com.tomclaw.appsend.util.SvgDecoder
import com.tomclaw.appsend.util.ThemeManager
import com.tomclaw.imageloader.SimpleImageLoader.initImageLoader
import com.tomclaw.imageloader.core.DiskCache
import com.tomclaw.imageloader.core.FileProviderImpl
import com.tomclaw.imageloader.core.MainExecutorImpl
import com.tomclaw.imageloader.core.MemoryCacheImpl
import com.tomclaw.imageloader.util.BitmapDecoder
import com.tomclaw.imageloader.util.loader.ContentLoader
import com.tomclaw.imageloader.util.loader.FileLoader
import com.tomclaw.imageloader.util.loader.UrlLoader
import io.reactivex.rxjava3.exceptions.UndeliverableException
import io.reactivex.rxjava3.plugins.RxJavaPlugins
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.Executors

class Appteka : Application() {

    lateinit var component: AppComponent
        private set

    lateinit var themeManager: ThemeManager
        private set

    override fun onCreate() {
        super.onCreate()
        initRxErrorHandler()
        themeManager = ThemeManager(this)
        themeManager.init()

        registerActivityLifecycleCallbacks(EdgeToEdgeActivityCallback())

        component = DaggerAppComponent.builder()
            .appModule(AppModule(this))
            .build()
        // Before any screen starts: installs open theirs only from the one the user is in
        registerActivityLifecycleCallbacks(component.resumedActivities())

        initSimpleImageLoader()
        initAnalytics()
    }

    private fun initRxErrorHandler() {
        RxJavaPlugins.setErrorHandler { e ->
            val error = when (e) {
                is UndeliverableException -> e.cause
                else -> e
            }
            if (error is HttpException || error is IOException || error is InterruptedException) {
                Log.w(TAG, "Undeliverable exception: ${error.message}")
                return@setErrorHandler
            }
            Thread.currentThread().uncaughtExceptionHandler
                ?.uncaughtException(Thread.currentThread(), error ?: e)
        }
    }

    private fun initSimpleImageLoader() {
        try {
            initImageLoader(
                decoders = listOf(SvgDecoder(), BitmapDecoder()),
                fileProvider = FileProviderImpl(
                    cacheDir,
                    // DiskCache.create recovers from a corrupt journal on its own instead
                    // of throwing, so a bad cache no longer crashes every icon bind.
                    DiskCache.create(cacheDir, DISK_CACHE_SIZE),
                    MirrorUrlLoader(component.hostProvider(), UrlLoader()),
                    FileLoader(assets),
                    ContentLoader(contentResolver),
                    AppIconLoader(this, packageManager),
                    ApkIconLoader(this, packageManager)
                ),
                memoryCache = MemoryCacheImpl(),
                mainExecutor = MainExecutorImpl(),
                backgroundExecutor = Executors.newFixedThreadPool(IMAGE_LOADER_THREADS)
            )
        } catch (ex: Throwable) {
            Log.e(TAG, "Failed to init image loader", ex)
        }
    }

    private fun initAnalytics() {
        component.migrationManager()
        component.analytics().register()
        registerActivityLifecycleCallbacks(
            AnalyticsActivityCallback(component.bananalytics())
        )
    }

    companion object {
        private const val TAG = "Appteka"
        private const val DISK_CACHE_SIZE = 15L * 1024 * 1024 // 15 MB
        private const val IMAGE_LOADER_THREADS = 5
    }
}

val Context.appComponent: AppComponent
    get() = (applicationContext as Appteka).component
