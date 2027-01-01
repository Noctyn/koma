package app.copymanga.core.network.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TokenAuthUtilsTest {

    private val rawToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.abcdef1234567890-xyz"

    @Test
    fun `bare token is preserved`() {
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput(rawToken))
    }

    @Test
    fun `token and bearer scheme prefixes are stripped case insensitively`() {
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("Token $rawToken"))
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("bearer   $rawToken  "))
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("TOKEN: $rawToken"))
    }

    @Test
    fun `authorization header line is stripped`() {
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("Authorization: Token $rawToken"))
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("authorization: bearer $rawToken"))
    }

    @Test
    fun `json payloads yield token value`() {
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("""{"token":"$rawToken"}"""))
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("""{"results": {"access_token": "$rawToken"}}"""))
    }

    @Test
    fun `url query and cookie strings yield decoded token value`() {
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("https://www.mangacopy.com/home?token=$rawToken&source=web"))
        assertEquals("abc+def1234567890", TokenAuthUtils.normalizeTokenInput("Cookie: user=1; token=abc%2Bdef1234567890; path=/"))
    }

    @Test
    fun `outer quotes and surrounding whitespace are cleaned`() {
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("  \n \"$rawToken\" \r\n "))
        assertEquals(rawToken, TokenAuthUtils.normalizeTokenInput("'Token $rawToken'"))
    }

    @Test
    fun `validateToken rejects empty short whitespace and oversized inputs`() {
        assertNotNull(TokenAuthUtils.validateToken(""))
        assertNotNull(TokenAuthUtils.validateToken("   \n  "))
        assertNotNull(TokenAuthUtils.validateToken("a".repeat(15)))
        assertNotNull(TokenAuthUtils.validateToken("abcdefghijklmno pqrstuvwxyz"))
        assertNotNull(TokenAuthUtils.validateToken("abcdefghijklmno\npqrstuvwxyz"))
        assertNotNull(TokenAuthUtils.validateToken("a".repeat(513)))
        assertNull(TokenAuthUtils.validateToken("a".repeat(16)))
        assertNull(TokenAuthUtils.validateToken(rawToken))
        assertTrue(TokenAuthUtils.validateToken("").orEmpty().contains("请输入"))
    }

    @Test
    fun `error mapper prioritizes auth and network messages`() {
        assertTrue(TokenAuthUtils.mapTokenLoginError(401, "Unauthorized").contains("Token 无效"))
        assertTrue(TokenAuthUtils.mapTokenLoginError(403, null).contains("Token 无效"))
        assertEquals("网络连接异常，请切换 API 线路后重试", TokenAuthUtils.mapTokenLoginError(null, "Unable to resolve host \"api.copymanga.com\""))
        assertEquals("Token 验证失败，请稍后重试", TokenAuthUtils.mapTokenLoginError(-1, null))
    }
}
