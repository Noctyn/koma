package app.copymanga.client.di

import app.cash.sqldelight.db.SqlDriver
import app.copymanga.client.BuildConfig
import app.copymanga.core.data.db.CopyMangaDatabase
import app.copymanga.core.data.db.DatabaseFactory
import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.download.DownloadManager
import app.copymanga.core.data.prefs.AndroidPrefStore
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.BookshelfTagStore
import app.copymanga.core.data.repository.CloudSyncService
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.network.OkHttpFactory
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.prefs.PrefStore
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    // Preferences
    single<PrefStore> { AndroidPrefStore(androidContext()) }
    single { CopyMangaPreferences(get()) }
    single { ReaderPreferences(get()) }

    // Serialization & Networking
    single {
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            explicitNulls = false
            isLenient = true
        }
    }
    single<OkHttpClient> {
        OkHttpFactory.createBaseClient(enableDebugLogging = BuildConfig.DEBUG)
    }
    single { CopyMangaLineManager(get(), get(), get()) }
    single { CopyMangaApiService(get(), get(), get(), get()) }

    // SQLDelight Database & Repositories
    single<SqlDriver> { DatabaseFactory.createDriver(androidContext(), isDebug = BuildConfig.DEBUG) }
    single<CopyMangaDatabase> { DatabaseFactory.createDatabase(get()) }
    single { BookshelfRepository(get()) }
    single { BookshelfTagStore(get()) }
    single { HistoryRepository(get(), get()) }
    single { CloudSyncService(get(), get(), get(), get(), get()) }
    single { CopyMangaProgressStore(get()) }
    single { DownloadRepository(get()) }
    single { ChapterStorage(androidContext()) }
    single { DownloadManager(get(), get(), get(), get(), get()) }
}
