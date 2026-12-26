package app.copymanga.core.network

import okhttp3.OkHttpClient
import okhttp3.brotli.BrotliInterceptor
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

object OkHttpFactory {

    fun createBaseClient(
        connectTimeoutSec: Long = 15L,
        readTimeoutSec: Long = 25L,
        writeTimeoutSec: Long = 30L,
        callTimeoutSec: Long = 35L,
        enableDebugLogging: Boolean = false,
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSec, TimeUnit.SECONDS)
            .addInterceptor(BrotliInterceptor)

        if (enableDebugLogging) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.HEADERS
                redactHeader("authorization")
                redactHeader("Authorization")
                redactHeader("Cookie")
            }
            builder.addNetworkInterceptor(logging)
        }

        return builder.build()
    }
}
