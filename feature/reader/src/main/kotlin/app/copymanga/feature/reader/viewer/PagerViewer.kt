package app.copymanga.feature.reader.viewer

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.viewpager.widget.DirectionalViewPager
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.feature.reader.loader.CopyMangaPageLoader
import app.copymanga.feature.reader.model.ReaderPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Paged comic viewer supporting Left-to-Right, Right-to-Left, and Vertical paging via
 * [DirectionalViewPager] + [ReaderPageView].
 */
class PagerViewer(
    context: Context,
    private val mode: ReadingMode,
    private val onPageChanged: (Int) -> Unit,
    private val onToggleMenu: () -> Unit,
    private val onNextChapter: () -> Unit,
    private val onPrevChapter: () -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val isRtl = mode == ReadingMode.RIGHT_TO_LEFT
    private val isVertical = mode == ReadingMode.VERTICAL

    private var loader: CopyMangaPageLoader? = null
    private var pages: List<ReaderPage> = emptyList()
    private var cropBorders: Boolean = false
    private var tapZoneLayout: TapZoneLayout = TapZoneLayout.EDGE
    private val activeJobs = HashMap<View, Job>()

    private val adapter = ComicPagerAdapter()

    val pager: DirectionalViewPager = DirectionalViewPager(context, !isVertical).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        offscreenPageLimit = 1
        this.adapter = this@PagerViewer.adapter
        addOnPageChangeListener(
            object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    val pageIndex = adapterToPageIndex(position)
                    if (pageIndex in pages.indices) {
                        loader?.loadPage(pageIndex, preloadFollowing = true)
                        onPageChanged(pageIndex)
                    }
                }
            },
        )
    }

    val container: FrameLayout = FrameLayout(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        addView(pager)
    }

    private fun pageToAdapterIndex(pageIndex: Int): Int {
        if (pages.isEmpty()) return 0
        return if (isRtl) (pages.lastIndex - pageIndex).coerceIn(0, pages.lastIndex) else pageIndex.coerceIn(0, pages.lastIndex)
    }

    private fun adapterToPageIndex(adapterIndex: Int): Int {
        if (pages.isEmpty()) return 0
        return if (isRtl) (pages.lastIndex - adapterIndex).coerceIn(0, pages.lastIndex) else adapterIndex.coerceIn(0, pages.lastIndex)
    }

    fun setChapter(pageLoader: CopyMangaPageLoader, initialPage: Int) {
        loader = pageLoader
        pages = pageLoader.pages
        adapter.notifyDataSetChanged()
        if (pages.isNotEmpty()) {
            val safePage = initialPage.coerceIn(0, pages.lastIndex)
            pageLoader.loadPage(safePage, preloadFollowing = true)
            pager.setCurrentItem(pageToAdapterIndex(safePage), false)
            onPageChanged(safePage)
        }
    }

    fun updateConfig(
        cropBorders: Boolean,
        tapZoneLayout: TapZoneLayout,
        backgroundColor: Int,
    ) {
        val cropChanged = this.cropBorders != cropBorders
        this.cropBorders = cropBorders
        this.tapZoneLayout = tapZoneLayout
        container.setBackgroundColor(backgroundColor)
        pager.setBackgroundColor(backgroundColor)
        if (cropChanged && pages.isNotEmpty()) {
            val cur = adapterToPageIndex(pager.currentItem)
            adapter.notifyDataSetChanged()
            pager.setCurrentItem(pageToAdapterIndex(cur), false)
        }
    }

    fun moveToPage(pageIndex: Int, smooth: Boolean = false) {
        if (pageIndex !in pages.indices) return
        loader?.loadPage(pageIndex, preloadFollowing = true)
        pager.setCurrentItem(pageToAdapterIndex(pageIndex), smooth)
    }

    fun stepPage(forward: Boolean) {
        if (pages.isEmpty()) return
        val currentPage = adapterToPageIndex(pager.currentItem)
        if (forward) {
            if (currentPage < pages.lastIndex) {
                moveToPage(currentPage + 1, smooth = true)
            } else {
                onNextChapter()
            }
        } else {
            if (currentPage > 0) {
                moveToPage(currentPage - 1, smooth = true)
            } else {
                onPrevChapter()
            }
        }
    }

    fun destroy() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.cancel()
        pager.adapter = null
    }

    private inner class ComicPagerAdapter : PagerAdapter() {

        override fun getCount(): Int = pages.size

        override fun isViewFromObject(view: View, obj: Any): Boolean = view === obj

        override fun getItemPosition(obj: Any): Int = POSITION_NONE

        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            val pageIndex = adapterToPageIndex(position)
            val page = pages[pageIndex]
            val pageView = ReaderPageView(container.context, isWebtoon = false).apply {
                onRetryClick = { loader?.retryPage(page.index) }
                onTap = { x, y ->
                    val w = width.coerceAtLeast(1).toFloat()
                    val h = height.coerceAtLeast(1).toFloat()
                    val action = TapNavigation.resolve(
                        layout = tapZoneLayout,
                        nx = x / w,
                        ny = y / h,
                        invertHorizontal = isRtl,
                    )
                    when (action) {
                        TapAction.MENU -> onToggleMenu()
                        TapAction.NEXT -> stepPage(forward = true)
                        TapAction.PREV -> stepPage(forward = false)
                    }
                }
            }
            container.addView(pageView, MATCH_PARENT, MATCH_PARENT)
            loader?.loadPage(page.index, preloadFollowing = false)
            val job = scope.launch {
                page.status.collect { status ->
                    pageView.render(status, page.index + 1, cropBorders)
                }
            }
            activeJobs[pageView] = job
            return pageView
        }

        override fun destroyItem(container: ViewGroup, position: Int, obj: Any) {
            val view = obj as ReaderPageView
            activeJobs.remove(view)?.cancel()
            view.recycle()
            container.removeView(view)
        }
    }
}
