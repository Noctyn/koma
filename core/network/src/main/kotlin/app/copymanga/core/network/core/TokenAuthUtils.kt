package app.copymanga.core.network.core

import java.net.URLDecoder

/**
 * Pure JVM helpers for CopyManga Token login input normalization and validation.
 *
 * Supports tokens pasted directly, with `Token ` / `Bearer ` / `Authorization:` prefixes,
 * inside JSON (`{"token":"..."}`) or URL/cookie query strings (`?token=...`, `token=...;`).
 */
object TokenAuthUtils {

    private val JSON_TOKEN_REGEX = Regex(
        """["'](?:access_token|token)["']\s*:\s*["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val QUERY_TOKEN_REGEX = Regex(
        """(?:[?&;\s]|^)(?:access_token|token)=([^;&#\s"']+)""",
        RegexOption.IGNORE_CASE,
    )
    private val AUTH_HEADER_PREFIX_REGEX = Regex("""^authorization\s*:\s*""", RegexOption.IGNORE_CASE)
    private val SCHEME_PREFIX_REGEX = Regex("""^(?:token|bearer)(?:\s*:\s*|\s+)""", RegexOption.IGNORE_CASE)

    fun normalizeTokenInput(raw: String): String {
        var working = trimOuterQuotesAndSpaces(raw)

        JSON_TOKEN_REGEX.find(working)?.groupValues?.getOrNull(1)?.let { matched ->
            return trimOuterQuotesAndSpaces(matched)
        }

        QUERY_TOKEN_REGEX.find(working)?.groupValues?.getOrNull(1)?.let { matched ->
            val decoded = if ('%' in matched) {
                runCatching { URLDecoder.decode(matched, "UTF-8") }.getOrDefault(matched)
            } else {
                matched
            }
            return trimOuterQuotesAndSpaces(decoded)
        }

        working = working.replaceFirst(AUTH_HEADER_PREFIX_REGEX, "")
        working = trimOuterQuotesAndSpaces(working)
        working = working.replaceFirst(SCHEME_PREFIX_REGEX, "")
        return trimOuterQuotesAndSpaces(working)
    }

    /**
     * @return error message when token format is invalid; null when format is acceptable.
     */
    fun validateToken(token: String): String? = when {
        token.isBlank() -> "请输入 Token"
        token.length < 16 -> "Token 长度过短（少于 16 位），请确认已完整复制"
        token.length > 512 -> "Token 格式异常（长度超过 512 位）"
        token.any { it.isWhitespace() } -> "Token 内不能包含空格或换行，请检查是否粘贴完整"
        else -> null
    }

    fun mapTokenLoginError(code: Int?, rawMessage: String?): String {
        if (code == 401 || code == 403) {
            return "Token 无效或已过期，请重新获取后再试"
        }
        val raw = rawMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        val isNetworkIssue = lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") ||
            lower.contains("timeout") ||
            lower.contains("timed out") ||
            lower.contains("network is unreachable") ||
            lower.contains("networkerror") ||
            lower.contains("connection reset") ||
            lower.contains("连接") && (lower.contains("超时") || lower.contains("失败"))
        return when {
            isNetworkIssue -> "网络连接异常，请切换 API 线路后重试"
            raw.isNotBlank() && !raw.startsWith("HTTP ") -> "验证失败：$raw"
            raw.startsWith("HTTP ") -> "服务器返回异常（$raw），请切换线路后重试"
            else -> "Token 验证失败，请稍后重试"
        }
    }

    private fun trimOuterQuotesAndSpaces(input: String): String {
        var result = input.trim()
        repeat(3) {
            if (result.length >= 2) {
                val first = result.first()
                val last = result.last()
                if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                    result = result.substring(1, result.lastIndex).trim()
                }
            }
        }
        return result
    }
}
