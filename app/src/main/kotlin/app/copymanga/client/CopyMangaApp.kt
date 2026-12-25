package app.copymanga.client

import android.app.Application
import android.os.Build
import app.copymanga.client.di.appModule
import app.copymanga.core.network.core.CopyMangaCdnInterceptor
import app.copymanga.core.network.core.CopyMangaPreferences
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import okhttp3.OkHttpClient
import org.conscrypt.Conscrypt
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import timber.log.Timber
import java.security.Security

class CopyMangaApp : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        // Modern TLS (TLS 1.3) on older Android versions
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            runCatching {
                Security.insertProviderAt(Conscrypt.newProvider(), 1)
            }
        }

        startKoin {
            androidContext(this@CopyMangaApp)
            modules(appModule)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val baseClient = get<OkHttpClient>()
        val preferences = get<CopyMangaPreferences>()
        val imageClient = baseClient.newBuilder()
            .addInterceptor(CopyMangaCdnInterceptor(preferences))
            .build()

        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { imageClient }))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, percent = 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(256L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
