package app.copymanga.core.network.core

object CopyMangaConstants {
    /** Fixed built-in source ID for CopyManga (used by AndroidSourceManager and Library/Reader). */
    const val SOURCE_ID: Long = 7352194836104215L

    const val SOURCE_NAME = "拷贝漫画"
    const val SOURCE_LANG = "zh"

    const val APP_VERSION = "3.1.2"
    const val APP_PLATFORM = "3"
    const val APP_SOURCE = "copyApp"
    const val UM_STRING = "b4c89ca4104ea9a97750314d791520ac"

    /** Base64-encoded HMAC-SHA256 signing key for X-Auth-Signature. */
    const val AUTH_SECRET_B64 = "M2FmMDg1OTAzMTEwMzJlZmUwNjYwNTUwYTA1NjNhNTM="

    /** Extracted from copymanga 3.1.1 assets/flutter_assets/.env */
    const val ENV_BUILD_TIME = "2025.05.22"
    const val ENV_AES_KEY = "ggmxzqkjjrwmbptastlslb2025.05.22"
    const val ENV_AES_IV = "bbrngggzbbrngggz"

    const val REQUEST_ID_URL = "https://marketing.aiacgn.com/api/v2/adopr/query3/?format=json&ident=200100001"

    val DEFAULT_API_HOSTS = listOf(
        "https://api.copy202602.com",
        "https://api.copy202601.com",
        "https://api.mangacopy.com",
        "https://mapi.copy20.com",
        "https://api.copy2000.online",
        "https://api.manga2026.xyz",
        "https://mapi.hotmangasg.com",
    )

    /** CopyManga-only API hosts (excludes HotManga mirrors that use a separate user account database). */
    val COPYMANGA_ACCOUNT_HOSTS = listOf(
        "https://api.copy202602.com",
        "https://api.copy202601.com",
        "https://api.mangacopy.com",
        "https://mapi.copy20.com",
        "https://api.copy2000.online",
    )

    const val WEB_AUTH_HOST = "https://www.mangacopy.com"

    fun isHotMangaMirrorHost(host: String): Boolean {
        val lower = host.lowercase()
        return lower.contains("manga2026.xyz") || lower.contains("hotmangasg.com") || lower.contains("hotmanga")
    }

    const val SHARE_BASE_URL = "https://www.copy7000.com"

    /** Image quality options matching CopyManga CDN sizing tokens. */
    val IMAGE_QUALITIES = listOf("800", "1200", "1500", "raw")
}
