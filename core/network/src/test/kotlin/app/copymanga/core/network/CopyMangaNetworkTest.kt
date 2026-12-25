package app.copymanga.core.network

import app.copymanga.core.network.core.CopyMangaCrypto
import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.dto.ApiResponse
import app.copymanga.core.network.dto.BookSummaryDto
import app.copymanga.core.network.dto.BookVolumeDto
import app.copymanga.core.network.dto.CartoonPlayResultsDto
import app.copymanga.core.network.dto.ChapterContentResultsDto
import app.copymanga.core.network.dto.ComicCloudQueryResultsDto
import app.copymanga.core.network.dto.ComicDetailResultsDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.FilterTagsResultsDto
import app.copymanga.core.network.dto.GoodsResultsDto
import app.copymanga.core.network.dto.MannequinRewardDto
import app.copymanga.core.network.dto.PagedResults
import app.copymanga.core.network.dto.PortraitSummaryDto
import app.copymanga.core.network.dto.RankItemDto
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldHaveLength
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class CopyMangaNetworkTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Test
    fun `signTimestamp produces deterministic 64-char hex HMAC-SHA256`() {
        val sig = CopyMangaCrypto.signTimestamp("1767081150")
        sig shouldHaveLength 64
        sig shouldBe CopyMangaCrypto.signTimestamp("1767081150")
    }

    @Test
    fun `encodePassword produces Base64 of password-salt`() {
        val encoded = CopyMangaCrypto.encodePassword("pass123", 4567)
        encoded shouldBe "cGFzczEyMy00NTY3"
    }

    @Test
    fun `aesEncryptCbc and aesDecryptCbc round-trip cleanly`() {
        val plain = "CopyManga-V2-payload".toByteArray()
        val encrypted = CopyMangaCrypto.aesEncryptCbc(plain)
        val decrypted = CopyMangaCrypto.aesDecryptCbc(encrypted)
        decrypted.decodeToString() shouldBe "CopyManga-V2-payload"
    }

    @Test
    fun `reorderByWords restores scrambled chapter image order`() {
        val pages = listOf("p2", "p0", "p3", "p1")
        val words = listOf(2, 0, 3, 1)
        CopyMangaCrypto.reorderByWords(pages, words) shouldBe listOf("p0", "p1", "p2", "p3")
    }

    @Test
    fun `rewriteImageUrl updates quality, webp format, and custom CDN host`() {
        val url = "https://hi77-overseas.mangafuna.xyz/comic/abc/1.jpg.c1200x.jpg"
        CopyMangaCrypto.rewriteImageUrl(url, quality = "1500", useWebp = true) shouldBe
            "https://hi77-overseas.mangafuna.xyz/comic/abc/1.jpg.c1500x.webp"

        CopyMangaCrypto.rewriteImageUrl(url, quality = "raw", useWebp = false, customImageHost = "cdn.example.com") shouldBe
            "https://cdn.example.com/comic/abc/1.jpg.c1500x.jpg"

        CopyMangaCrypto.rewriteImageUrl(
            url = "https://sx.mangafunb.fun/x/demo/page.jpg.h1500x.webp",
            quality = "1200",
            useWebp = true,
        ) shouldBe "https://sx.mangafunb.fun/x/demo/page.jpg.h1200x.webp"
    }

    @Test
    fun `DTO serializers parse CopyManga v3 payloads and tolerate JSON null, empty array maps, and boolean collect`() {
        val comicPayload = """
            {
              "code": 200,
              "message": "ok",
              "results": {
                "collect": true,
                "comic": {
                  "uuid": "9b6ad812-775b-11ea-8cf4-00163e0ca5bd",
                  "name": "青之驅魔師",
                  "path_word": "lansechumoshi",
                  "cover": "https://s3.mangafunb.fun/cover.jpg",
                  "author": null,
                  "theme": "",
                  "status": {"value": 0, "display": null}
                },
                "groups": {
                  "default": {"path_word": "default", "count": 187, "name": "默認"}
                }
              }
            }
        """.trimIndent()
        val parsedComic = json.decodeFromString(
            ApiResponse.serializer(ComicDetailResultsDto.serializer()),
            comicPayload,
        )
        parsedComic.results!!.collect shouldBe 1
        parsedComic.results.comic.author shouldBe emptyList()
        parsedComic.results.comic.theme shouldBe emptyList()
        parsedComic.results.comic.status?.display shouldBe ""

        val chapterPayload = """
            {"code":200,"message":"ok","results":{"chapter":{"uuid":"ch-1","name":"第1話","contents":[{"url":"https://cdn/2.jpg"},{"url":"https://cdn/1.jpg"}],"words":[1,0]}}}
        """.trimIndent()
        val parsedChapter = json.decodeFromString(
            ApiResponse.serializer(ChapterContentResultsDto.serializer()),
            chapterPayload,
        )
        CopyMangaCrypto.reorderByWords(
            parsedChapter.results!!.chapter.contents,
            parsedChapter.results.chapter.words,
        ).map { it.url } shouldBe listOf("https://cdn/1.jpg", "https://cdn/2.jpg")

        val emptyLines = json.decodeFromString(
            ApiResponse.serializer(CartoonPlayResultsDto.serializer()),
            """{"code":200,"message":"ok","results":{"lines":[],"video":"https://cdn/v.m3u8"}}""",
        )
        emptyLines.results!!.resolveStreamUrl() shouldBe "https://cdn/v.m3u8"

        val emptyGoods = json.decodeFromString(
            ApiResponse.serializer(GoodsResultsDto.serializer()),
            """{"code":200,"message":"ok","results":{"goods":[]}}""",
        )
        emptyGoods.results!!.allGoods() shouldBe emptyList()

        val bookList = json.decodeFromString(
            ApiResponse.serializer(PagedResults.serializer(BookSummaryDto.serializer())),
            """{"code":200,"message":"ok","results":{"list":[{"name":"都市系列","path_word":"dushixilie","status":1}],"total":1}}""",
        )
        bookList.results!!.list.first().status?.value shouldBe 1

        val portraitList = json.decodeFromString(
            ApiResponse.serializer(PagedResults.serializer(PortraitSummaryDto.serializer())),
            """{"code":200,"message":"ok","results":{"list":[{"uuid":"1","name":"写真","name_en":null,"cover":"https://a/b.jpg"}],"total":1}}""",
        )
        portraitList.results!!.list.first().nameEn shouldBe ""

        val volumes = json.decodeFromString(
            ApiResponse.serializer(PagedResults.serializer(BookVolumeDto.serializer())),
            """{"code":200,"message":"ok","results":{"list":[{"index":0,"id":"15786","name":"第一卷"}],"total":1}}""",
        )
        volumes.results!!.list.first().name shouldBe "第一卷"

        val topicContents = json.decodeFromString(
            ApiResponse.serializer(PagedResults.serializer(ComicSummaryDto.serializer())),
            """{"code":200,"message":"ok","results":{"list":[{"name":"SBR","path_word":"sbr","author":" ","author_alias":"荒木飞吕彦"}],"total":1}}""",
        )
        topicContents.results!!.list.first().displayAuthor() shouldBe "荒木飞吕彦"

        val filterTags = json.decodeFromString(
            ApiResponse.serializer(FilterTagsResultsDto.serializer()),
            """{"code":200,"message":"ok","results":{"theme":[{"name":"愛情","path_word":"aiqing","count":10}],"top":[{"name":"日漫","path_word":"japan"}]}}""",
        )
        filterTags.results!!.top.first().pathWord shouldBe "japan"

        val cloud = json.decodeFromString(
            ApiResponse.serializer(ComicCloudQueryResultsDto.serializer()),
            """{"code":200,"message":"ok","results":{"collect":1,"is_login":true}}""",
        )
        cloud.results!!.collect shouldBe 1

        val ranks = json.decodeFromString(
            ApiResponse.serializer(PagedResults.serializer(RankItemDto.serializer())),
            """{"code":200,"message":"ok","results":{"list":[{"sort":1,"popular":100,"book":{"name":"Light","path_word":"light"}}],"total":1}}""",
        )
        ranks.results!!.list.first().book?.pathWord shouldBe "light"

        val rewards = json.decodeFromString(
            ApiResponse.serializer(PagedResults.serializer(MannequinRewardDto.serializer())),
            """{"code":200,"message":"ok","results":{"list":[{"user_name":"u1","ticket":"10.00"}],"total":1}}""",
        )
        rewards.results!!.list.first().ticket shouldBe "10.00"

        CopyMangaLineManager.isValidHostInput("api.copy202602.com") shouldBe true
        CopyMangaLineManager.isValidHostInput("not a valid host !!!") shouldBe false
    }
}
