package app.copymanga.core.network.core

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random

object CopyMangaCrypto {
    private const val HMAC_SHA256 = "HmacSHA256"
    private const val AES_CBC_PKCS5 = "AES/CBC/PKCS5Padding"
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private val QUALITY_REGEX = Regex("\\.([ch])\\d+x\\.(jpg|jpeg|png|webp)(?=[?#]|$)", RegexOption.IGNORE_CASE)
    private val HOST_PREFIX_REGEX = Regex("^https?://[^/]+")

    private val decodedAuthSecret: ByteArray by lazy {
        Base64.getDecoder().decode(CopyMangaConstants.AUTH_SECRET_B64)
    }

    private val defaultSecretKeySpec: SecretKeySpec by lazy {
        SecretKeySpec(decodedAuthSecret, HMAC_SHA256)
    }

    private val defaultMac: ThreadLocal<Mac> = ThreadLocal.withInitial {
        Mac.getInstance(HMAC_SHA256).apply { init(defaultSecretKeySpec) }
    }

    /**
     * Computes CopyManga 3.x `X-Auth-Signature` header value:
     * HMAC-SHA256(key = Base64.decode(AUTH_SECRET_B64), message = timestampSec) as lowercase hex.
     */
    fun signTimestamp(timestampSec: String, secretBytes: ByteArray = decodedAuthSecret): String {
        val mac = if (secretBytes === decodedAuthSecret) {
            defaultMac.get()!!
        } else {
            Mac.getInstance(HMAC_SHA256).apply { init(SecretKeySpec(secretBytes, HMAC_SHA256)) }
        }
        val digest = mac.doFinal(timestampSec.toByteArray(StandardCharsets.UTF_8))
        val chars = CharArray(digest.size * 2)
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[v ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(chars)
    }

    /**
     * Encodes login/register password per CopyManga v3 spec:
     * Base64("$password-$salt")
     */
    fun encodePassword(password: String, salt: Int): String {
        val raw = "$password-$salt".toByteArray(StandardCharsets.UTF_8)
        return Base64.getEncoder().encodeToString(raw)
    }

    fun generateSalt(): Int = Random.nextInt(1000, 10000)

    /**
     * AES-256-CBC decryption using CopyManga .env key/IV (or caller-supplied values).
     */
    fun aesDecryptCbc(
        cipherBytes: ByteArray,
        key: String = CopyMangaConstants.ENV_AES_KEY,
        iv: String = CopyMangaConstants.ENV_AES_IV,
    ): ByteArray {
        val cipher = Cipher.getInstance(AES_CBC_PKCS5)
        val keySpec = SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), "AES")
        val ivSpec = IvParameterSpec(iv.toByteArray(StandardCharsets.UTF_8))
        cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)
        return cipher.doFinal(cipherBytes)
    }

    fun aesEncryptCbc(
        plainBytes: ByteArray,
        key: String = CopyMangaConstants.ENV_AES_KEY,
        iv: String = CopyMangaConstants.ENV_AES_IV,
    ): ByteArray {
        val cipher = Cipher.getInstance(AES_CBC_PKCS5)
        val keySpec = SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), "AES")
        val ivSpec = IvParameterSpec(iv.toByteArray(StandardCharsets.UTF_8))
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec)
        return cipher.doFinal(plainBytes)
    }

    /**
     * Restores scrambled CopyManga chapter image order using the `words` index array.
     * Each entry `words[i]` specifies the true page position of `contents[i]`.
     */
    fun <T> reorderByWords(contents: List<T>, words: List<Int>): List<T> {
        if (contents.isEmpty() || words.size != contents.size) return contents
        val indexed = contents.indices.map { idx -> words[idx] to contents[idx] }
        return indexed.sortedBy { it.first }.map { it.second }
    }

    /**
     * Rewrites CopyManga CDN image URLs to match preferred quality ("800", "1200", "1500", "raw")
     * and format (`.webp` vs `.jpg`), plus optional custom CDN host override.
     */
    fun rewriteImageUrl(
        url: String,
        quality: String,
        useWebp: Boolean,
        customImageHost: String = "",
    ): String {
        if (url.isBlank()) return url
        var result = url.trim()

        // Rewrite quality token (.c800x., .c1200x., .c1500x., .h1500x.)
        // Note: CopyManga's CDN never serves bare `.jpg` or `.jpg.webp` (returns 404);
        // the highest/raw CDN tier is `.{prefix}1500x.jpg`.
        val match = QUALITY_REGEX.find(result)
        if (match != null) {
            val prefix = match.groupValues[1].lowercase()
            result = if (quality == "raw") {
                result.replaceRange(match.range, ".${prefix}1500x.jpg")
            } else {
                val ext = if (useWebp) "webp" else "jpg"
                result.replaceRange(match.range, ".${prefix}${quality}x.$ext")
            }
        } else if (useWebp && result.endsWith(".jpg", ignoreCase = true)) {
            result = result.dropLast(4) + ".webp"
        } else if (!useWebp && result.endsWith(".webp", ignoreCase = true)) {
            result = result.dropLast(5) + ".jpg"
        }

        // Optional custom CDN host replacement (validated, preserves explicit http://)
        if (customImageHost.isNotBlank()) {
            val trimmedHost = customImageHost.trim().trimEnd('/')
            val normalizedHost = if (trimmedHost.startsWith("http://") || trimmedHost.startsWith("https://")) {
                trimmedHost
            } else {
                "https://$trimmedHost"
            }
            val rewritten = result.replaceFirst(HOST_PREFIX_REGEX, normalizedHost)
            if (rewritten.toHttpUrlOrNull() != null) {
                result = rewritten
            }
        }
        return result
    }

    private val REALISTIC_DEVICE_MODELS = listOf(
        "Pixel 7-33",
        "Pixel 8-34",
        "Pixel 8 Pro-34",
        "M2012K11AC-33",
        "2211133C-34",
        "2304FPN6DC-34",
        "SM-S918B-34",
        "SM-S9280-34",
        "V2227A-34",
        "CPH2449-33",
    )

    fun generateDeviceInfo(): String = REALISTIC_DEVICE_MODELS.random()

    fun generateDevice(): String {
        fun upper() = ('A'..'Z').random()
        fun digit() = ('0'..'9').random()
        return "${upper()}${upper()}${digit()}${upper()}.${List(6) { digit() }.joinToString("")}.${List(3) { digit() }.joinToString("")}"
    }

    fun generatePseudoId(): String {
        val pool = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return (1..16).map { pool.random() }.joinToString("")
    }
}
