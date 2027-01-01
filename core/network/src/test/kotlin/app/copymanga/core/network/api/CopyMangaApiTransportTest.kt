package app.copymanga.core.network.api

import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.core.CopyMangaPreferences
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test

class CopyMangaApiTransportTest {

    private fun createTransport(): CopyMangaApiTransport {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            explicitNulls = false
            isLenient = true
        }
        return CopyMangaApiTransport(
            apiClient = OkHttpClient(),
            preferences = mockk<CopyMangaPreferences>(relaxed = true),
            lineManager = mockk<CopyMangaLineManager>(relaxed = true),
            json = json,
        )
    }

    @Test
    fun `parseEnvelope decodes valid 200 response`() {
        val transport = createTransport()
        val res = transport.parseEnvelope(
            httpCode = 200,
            isSuccessful = true,
            rawBody = """{"code":200,"message":"ok","results":"hello"}""",
            serializer = String.serializer(),
        )
        res shouldBe "hello"
    }

    @Test
    fun `parseEnvelope maps 401 and HTML gateway errors to CopyMangaApiException`() {
        val transport = createTransport()
        val unauth = shouldThrow<CopyMangaApiException> {
            transport.parseEnvelope(401, false, "", String.serializer())
        }
        unauth.code shouldBe 401

        val htmlErr = shouldThrow<CopyMangaApiException> {
            transport.parseEnvelope(502, false, "<html><body>Bad Gateway</body></html>", String.serializer())
        }
        htmlErr.code shouldBe 502
    }

    @Test
    fun `parseEnvelope extracts business error code even when results type mismatches`() {
        val transport = createTransport()
        val err = shouldThrow<CopyMangaApiException> {
            transport.parseEnvelope(
                httpCode = 200,
                isSuccessful = true,
                rawBody = """{"code":210,"message":"请求过于频繁，请稍后再试","results":[]}""",
                serializer = String.serializer(),
            )
        }
        err.code shouldBe 210
        transport.isCooldownOrRiskControlError(err).shouldBeTrue()
    }

    @Test
    fun `parseEnvelope throws when 200 response has null results`() {
        val transport = createTransport()
        val err = shouldThrow<CopyMangaApiException> {
            transport.parseEnvelope(
                httpCode = 200,
                isSuccessful = true,
                rawBody = """{"code":200,"message":"ok","results":null}""",
                serializer = String.serializer(),
            )
        }
        err.code shouldBe 200
    }

    @Test
    fun `account host routing and retryable error classification behave as expected`() {
        val transport = createTransport()
        transport.requiresCopyMangaAccountHost("/api/v3/login").shouldBeTrue()
        transport.requiresCopyMangaAccountHost("/api/v3/member/info").shouldBeTrue()
        transport.requiresCopyMangaAccountHost("/api/v3/comics").shouldBeFalse()

        transport.isNonRetryableClientError(401).shouldBeTrue()
        transport.isNonRetryableClientError(404, allowFailoverOn404 = false).shouldBeTrue()
        transport.isNonRetryableClientError(404, allowFailoverOn404 = true).shouldBeFalse()
        transport.isNonRetryableClientError(500).shouldBeFalse()
    }
}
