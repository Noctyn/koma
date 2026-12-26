package app.copymanga.core.data.db

import android.content.Context
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import app.cash.sqldelight.db.SqlDriver
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteConfiguration
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteConnectionFactory
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteDatabaseType
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteDriver
import com.eygraber.sqldelight.androidx.driver.FileProvider

object DatabaseFactory {
    const val DATABASE_NAME = "copymanga_v2.db"

    fun createDriver(context: Context, isDebug: Boolean = false): SqlDriver {
        return AndroidxSqliteDriver(
            connectionFactory = object : AndroidxSqliteConnectionFactory {
                override val driver: SQLiteDriver = BundledSQLiteDriver()

                override fun createConnection(name: String): SQLiteConnection {
                    return driver.open(name).apply {
                        execSQL("PRAGMA journal_mode = WAL")
                        execSQL("PRAGMA synchronous = NORMAL")
                        execSQL("PRAGMA busy_timeout = 5000")
                    }
                }
            },
            databaseType = AndroidxSqliteDatabaseType.FileProvider(
                context.applicationContext,
                DATABASE_NAME,
            ),
            schema = CopyMangaDatabase.Schema,
            configuration = AndroidxSqliteConfiguration(
                isForeignKeyConstraintsEnabled = true,
                cacheSize = if (isDebug) 0 else 25,
            ),
        )
    }

    fun createDatabase(driver: SqlDriver): CopyMangaDatabase {
        return CopyMangaDatabase(driver)
    }
}
