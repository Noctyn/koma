package app.copymanga.core.data.prefs

import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.MediaType
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReaderPreferencesEnumTest {

    @Test
    fun `reading mode maps known values and falls back to WEBTOON`() {
        ReadingMode.fromValue(0) shouldBe ReadingMode.WEBTOON
        ReadingMode.fromValue(1) shouldBe ReadingMode.LEFT_TO_RIGHT
        ReadingMode.fromValue(2) shouldBe ReadingMode.RIGHT_TO_LEFT
        ReadingMode.fromValue(3) shouldBe ReadingMode.VERTICAL
        ReadingMode.fromValue(-1) shouldBe ReadingMode.WEBTOON
        ReadingMode.fromValue(999) shouldBe ReadingMode.WEBTOON
    }

    @Test
    fun `double page mode evaluates effective state across orientations`() {
        DoublePageMode.OFF.isEffective(isTabletLandscape = false) shouldBe false
        DoublePageMode.OFF.isEffective(isTabletLandscape = true) shouldBe false

        DoublePageMode.ON.isEffective(isTabletLandscape = false) shouldBe true
        DoublePageMode.ON.isEffective(isTabletLandscape = true) shouldBe true

        DoublePageMode.AUTO_LANDSCAPE.isEffective(isTabletLandscape = false) shouldBe false
        DoublePageMode.AUTO_LANDSCAPE.isEffective(isTabletLandscape = true) shouldBe true

        DoublePageMode.fromValue(99) shouldBe DoublePageMode.AUTO_LANDSCAPE
    }

    @Test
    fun `tapping invert mode exposes correct axis flags`() {
        TappingInvertMode.NONE.shouldInvertHorizontal shouldBe false
        TappingInvertMode.NONE.shouldInvertVertical shouldBe false

        TappingInvertMode.HORIZONTAL.shouldInvertHorizontal shouldBe true
        TappingInvertMode.HORIZONTAL.shouldInvertVertical shouldBe false

        TappingInvertMode.VERTICAL.shouldInvertHorizontal shouldBe false
        TappingInvertMode.VERTICAL.shouldInvertVertical shouldBe true

        TappingInvertMode.BOTH.shouldInvertHorizontal shouldBe true
        TappingInvertMode.BOTH.shouldInvertVertical shouldBe true
    }

    @Test
    fun `media type and download status fall back safely on unknown values`() {
        MediaType.fromValue("NOVEL") shouldBe MediaType.NOVEL
        MediaType.fromValue("cartoon") shouldBe MediaType.CARTOON
        MediaType.fromValue("unknown") shouldBe MediaType.COMIC

        DownloadStatus.fromValue(2) shouldBe DownloadStatus.DONE
        DownloadStatus.fromValue(-5) shouldBe DownloadStatus.QUEUED
    }
}
