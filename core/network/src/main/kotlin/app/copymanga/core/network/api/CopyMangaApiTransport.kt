package app.copymanga.core.network.api

import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.awaitResponse
import app.copymanga.core.network.core.isPreSendConnectionFailure
import app.copymanga.core.network.dto.ApiResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.coroutines.coroutineContext

internal class CopyMangaApiTransport(
    private val apiClient: OkHttpClient,
    private val preferences: CopyMangaPreferences,
    private val lineManager: CopyMangaLineManager,
    private val json: Json,
) {
    fun requiresCopyMangaAccountHost(path: String): Boolean =
        path == "/api/v3/login" ||
            path == "/api/v3/register" ||
            path == "/api/v3/logout" ||
            path.startsWith("/api/v3/member/")

    fun resolveCandidateHosts(path: String): List<String> {
        val activeHost = lineManager.getActiveApiHost()
        val allHosts = (listOf(activeHost) + lineManager.getAllCandidateHosts()).distinct()
        return if (requiresCopyMangaAccountHost(path)) {
            (allHosts + CopyMangaConstants.COPYMANGA_ACCOUNT_HOSTS)
                .distinct()
                .filterNot { CopyMangaConstants.isHotMangaMirrorHost(it) }
                .take(6)
        } else {
            allHosts.take(7)
        }
    }

    fun isNonRetryableClientError(code: Int, allowFailoverOn404: Boolean = false): Boolean {
        if (code == 401 || code == 400 || code == 403 || code == 422) return true
        if (code == 404 && !allowFailoverOn404) return true
        return false
    }

    fun isCooldownOrRiskControlError(e: CopyMangaApiException): Boolean {
        if (e.code != 210) return false
        val msg = e.message
        return msg.contains("正版") ||
            msg.contains("更新") ||
            msg.contains("APP", ignoreCase = true) ||
            msg.contains("破解") ||
            msg.contains("1小時") ||
            msg.contains("1小时") ||
            msg.contains("限制") ||
            msg.contains("频繁") ||
            msg.contains("頻繁") ||
            msg.contains("繁忙")
    }

    private fun persistHealthyHostIfNeeded(candidate: String, initialHost: String) {
        if (
            !candidate.equals(initialHost, ignoreCase = true) &&
            preferences.customApiHost().get().isBlank() &&
            !CopyMangaConstants.isHotMangaMirrorHost(candidate)
        ) {
            preferences.apiHost().set(candidate)
        }
    }

    suspend fun <T> get(
        path: String,
        query: Map<String, String> = emptyMap(),
        extraHeaders: Map<String, String> = emptyMap(),
        serializer: KSerializer<T>,
        failoverOnNotFound: Boolean = false,
    ): T = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        val host = lineManager.getActiveApiHost()
        val candidates = resolveCandidateHosts(path)

        for (candidate in candidates) {
            coroutineContext.ensureActive()
            val baseHttpUrl = "$candidate$path".toHttpUrlOrNull() ?: continue
            try {
                val urlBuilder = baseHttpUrl.newBuilder()
                query.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
                val reqBuilder = Request.Builder().url(urlBuilder.build()).get()
                extraHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
                val result = executeAndParse(reqBuilder.build(), serializer)
                persistHealthyHostIfNeeded(candidate, host)
                return@withContext result
            } catch (e: CopyMangaApiException) {
                if (e.code == 401) throw e
                if (e.code == 210) {
                    if (!isCooldownOrRiskControlError(e)) throw e
                    preferences.rotateDeviceFingerprint()
                    lastError = e
                    continue
                }
                if (isNonRetryableClientError(e.code, allowFailoverOn404 = failoverOnNotFound)) {
                    throw e
                }
                lastError = e
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: CopyMangaApiException(-1, "网络连接失败，请切换线路重试")
    }

    suspend fun <T> postForm(
        path: String,
        form: Map<String, String>,
        serializer: KSerializer<T>,
        retryOnIoError: Boolean = false,
    ): T = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        val host = lineManager.getActiveApiHost()
        val candidates = resolveCandidateHosts(path)

        for (candidate in candidates) {
            coroutineContext.ensureActive()
            val targetUrl = "$candidate$path".toHttpUrlOrNull() ?: continue
            try {
                val bodyBuilder = FormBody.Builder()
                form.forEach { (k, v) -> bodyBuilder.add(k, v) }
                val req = Request.Builder()
                    .url(targetUrl)
                    .post(bodyBuilder.build())
                    .build()
                val result = executeAndParse(req, serializer)
                persistHealthyHostIfNeeded(candidate, host)
                return@withContext result
            } catch (e: CopyMangaApiException) {
                if (e.code == 401) throw e
                if (e.code == 210) {
                    if (!isCooldownOrRiskControlError(e)) throw e
                    preferences.rotateDeviceFingerprint()
                    lastError = e
                    continue
                }
                if (isNonRetryableClientError(e.code)) throw e
                lastError = e
            } catch (e: IOException) {
                if (!retryOnIoError && !isPreSendConnectionFailure(e)) {
                    throw e
                }
                if (lastError !is CopyMangaApiException) {
                    lastError = e
                }
            }
        }
        throw lastError ?: CopyMangaApiException(-1, "网络连接失败，请切换线路重试")
    }

    suspend fun <T> executeAndParse(request: Request, serializer: KSerializer<T>): T {
        apiClient.newCall(request).awaitResponse().use { response ->
            val rawBody = response.body.string()
            return parseEnvelope(
                httpCode = response.code,
                isSuccessful = response.isSuccessful,
                rawBody = rawBody,
                serializer = serializer,
            )
        }
    }

    fun <T> parseEnvelope(
        httpCode: Int,
        isSuccessful: Boolean,
        rawBody: String,
        serializer: KSerializer<T>,
    ): T {
        if (httpCode == 401) {
            throw CopyMangaApiException(401, "请先登录拷贝漫画账号")
        }
        if (!isSuccessful && (rawBody.isBlank() || rawBody.trimStart().startsWith("<"))) {
            throw CopyMangaApiException(httpCode, "HTTP $httpCode")
        }
        val envelope = runCatching {
            json.decodeFromString(ApiResponse.serializer(serializer), rawBody)
        }.getOrElse { parseErr ->
            val errEnvelope = runCatching {
                json.decodeFromString(ApiResponse.serializer(JsonElement.serializer()), rawBody)
            }.getOrNull()
            if (errEnvelope != null && errEnvelope.code != 200) {
                throw CopyMangaApiException(errEnvelope.code, errEnvelope.message.ifBlank { "请求失败" })
            }
            throw CopyMangaApiException(httpCode, "数据解析失败: ${parseErr.message}")
        }

        if (envelope.code != 200) {
            throw CopyMangaApiException(envelope.code, envelope.message.ifBlank { "请求失败" })
        }
        return envelope.results
            ?: throw CopyMangaApiException(200, "接口返回空数据，请尝试切换线路或稍后重试")
    }
}
