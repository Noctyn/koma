package app.copymanga.feature.reader.viewer

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.viewpager.widget.DirectionalViewPager
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.TappingInvertMode
import app.copymanga.feature.reader.ChapterEndCommentsNativeView
import app.copymanga.feature.reader.model.EndCommentsPolicy
import app.copymanga.feature.reader.model.EndCommentsUiState
import app.copymanga.feature.reader.model.ReaderDisplayItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Komikku-parity paged comic viewer supporting:
 * - Left-to-Right, Right-to-Left, and Vertical paging
 * - Seamless multi-chapter transitions (swipe cleanly across chapters!)
 * - Pan-before-flip when zoomed in (`canPanLeft/Right/Up/Down` -> `pan*`)
 * - Landscape double-page auto-zoom on page turn (`onPageSelected`)
 * - Side-by-side double-page spreads (`ReaderDisplayItem.DoublePage`)
 * - Long-tap for Save / Share page
 */
class PagerViewer(
    context: Context,
    mode: ReadingMode,
    private val onDisplayItemVisible: (ReaderDisplayItem) -> Unit,
    private val onToggleMenu: () -> Unit,
    private val onHideMenu: () -> Unit,
    private val onJumpToChapter: (uuid: String, name: String) -> Unit,
    private val onWidePageDetected: (chapterUuid: String, pageIndex: Int) -> Unit,
    private val onPageLongTap: (chapterUuid: String, chapterName: String, pageIndex: Int, file: File) -> Unit,
    private val endCommentsFlow: StateFlow<Map<String, EndCommentsUiState>> = MutableStateFlow(emptyMap()),
    private val onOpenChapterComments: (chapterUuid: String, chapterName: String, autoFocus: Boolean) -> Unit = { _, _, _ -> },
    private val onRetryEndComments: (chapterUuid: String) -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val isRtl = mode == ReadingMode.RIGHT_TO_LEFT
    private val isVertical = mode == ReadingMode.VERTICAL

    private var items: List<ReaderDisplayItem> = emptyList()
    private var pageConfig: ReaderPageConfig = ReaderPageConfig(isRtl = isRtl)
    private var tapZoneLayout: TapZoneLayout = TapZoneLayout.EDGE
    private var tappingInvertMode: TappingInvertMode = TappingInvertMode.NONE
    private var navigateToPan: Boolean = true
    private val activeJobs = HashMap<View, List<Job>>()
    private val activeViews = HashMap<Int, View>()
    private var lastDisplayIndex: Int = -1

    private val adapter = ComicPagerAdapter()

    val pager: DirectionalViewPager = object : DirectionalViewPager(context, !isVertical) {
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            return try {
                super.onInterceptTouchEvent(ev)
            } catch (_: IllegalArgumentException) {
                false
            }
        }

        override fun onTouchEvent(ev: MotionEvent): Boolean {
            return try {
                super.onTouchEvent(ev)
            } catch (_: IllegalArgumentException) {
                false
            }
        }
    }.apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        offscreenPageLimit = 1
        this.adapter = this@PagerViewer.adapter
        addOnPageChangeListener(
            object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    val displayIndex = adapterToDisplayIndex(position)
                    val item = items.getOrNull(displayIndex) ?: return
                    val forward = lastDisplayIndex < 0 || displayIndex >= lastDisplayIndex
                    lastDisplayIndex = displayIndex

                    when (item) {
                        is ReaderDisplayItem.SinglePage -> {
                            item.session.loader.loadPage(item.page.index, preloadFollowing = true)
                            (activeViews[position] as? ReaderPageView)?.onPageSelected(forward)
                        }
                        is ReaderDisplayItem.DoublePage -> {
                            item.session.loader.loadPage(item.firstPage.index, preloadFollowing = true)
                            item.secondPage?.let { item.session.loader.loadPage(it.index, preloadFollowing = false) }
                        }
                        is ReaderDisplayItem.Transition -> Unit
                        is ReaderDisplayItem.EndComments -> Unit
                    }
                    onDisplayItemVisible(item)
                }
            },
        )
    }

    val container: FrameLayout = FrameLayout(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        addView(pager)
    }

    private fun displayToAdapterIndex(displayIndex: Int): Int {
        if (items.isEmpty()) return 0
        return if (isRtl) (items.lastIndex - displayIndex).coerceIn(0, items.lastIndex)
        else displayIndex.coerceIn(0, items.lastIndex)
    }

    private fun adapterToDisplayIndex(adapterIndex: Int): Int {
        if (items.isEmpty()) return 0
        return if (isRtl) (items.lastIndex - adapterIndex).coerceIn(0, items.lastIndex)
        else adapterIndex.coerceIn(0, items.lastIndex)
    }

    fun setItems(newItems: List<ReaderDisplayItem>, resetToPosition: Int? = null) {
        val currentItem = items.getOrNull(adapterToDisplayIndex(pager.currentItem))
        items = newItems
        if (resetToPosition != null) {
            adapter.forceAllPositionsChanged = true
            adapter.notifyDataSetChanged()
            adapter.forceAllPositionsChanged = false
        } else {
            adapter.notifyDataSetChanged()
        }
        if (newItems.isEmpty()) return

        val targetDisplayIndex = when {
            resetToPosition != null -> resetToPosition.coerceIn(0, newItems.lastIndex)
            currentItem != null -> {
                newItems.indexOfFirst { it.stableKey == currentItem.stableKey }.takeIf { it >= 0 }
                    ?: if (currentItem is ReaderDisplayItem.SinglePage) {
                        newItems.indexOfFirst {
                            it is ReaderDisplayItem.SinglePage &&
                                it.session.uuid == currentItem.session.uuid &&
                                it.page.index == currentItem.page.index
                        }.takeIf { it >= 0 } ?: adapterToDisplayIndex(pager.currentItem).coerceIn(0, newItems.lastIndex)
                    } else {
                        val nearestFallback = when (currentItem) {
                            is ReaderDisplayItem.EndComments -> {
                                newItems.indexOfLast {
                                    it is ReaderDisplayItem.SinglePage && it.session.uuid == currentItem.session.uuid
                                }.takeIf { it >= 0 } ?: newItems.indexOfLast {
                                    it is ReaderDisplayItem.DoublePage && it.session.uuid == currentItem.session.uuid
                                }.takeIf { it >= 0 } ?: -1
                            }
                            is ReaderDisplayItem.Transition -> {
                                val targetUuid = currentItem.toChapterUuid
                                if (targetUuid != null) {
                                    newItems.indexOfFirst {
                                        (it is ReaderDisplayItem.SinglePage && it.session.uuid == targetUuid) ||
                                            (it is ReaderDisplayItem.DoublePage && it.session.uuid == targetUuid)
                                    }
                                } else {
                                    -1
                                }
                            }
                            else -> -1
                        }
                        if (nearestFallback >= 0) {
                            nearestFallback
                        } else {
                            adapterToDisplayIndex(pager.currentItem).coerceIn(0, newItems.lastIndex)
                        }
                    }
            }
            else -> 0
        }
        val targetAdapterIndex = displayToAdapterIndex(targetDisplayIndex)
        pager.setCurrentItem(targetAdapterIndex, false)
        lastDisplayIndex = targetDisplayIndex
        val item = newItems[targetDisplayIndex]
        when (item) {
            is ReaderDisplayItem.SinglePage -> item.session.loader.loadPage(item.page.index, preloadFollowing = true)
            is ReaderDisplayItem.DoublePage -> {
                item.session.loader.loadPage(item.firstPage.index, preloadFollowing = true)
                item.secondPage?.let { item.session.loader.loadPage(it.index, preloadFollowing = false) }
            }
            is ReaderDisplayItem.Transition -> Unit
            is ReaderDisplayItem.EndComments -> Unit
        }
        onDisplayItemVisible(item)
    }

    fun updateConfig(
        pageConfig: ReaderPageConfig,
        tapZoneLayout: TapZoneLayout,
        tappingInvertMode: TappingInvertMode,
        navigateToPan: Boolean = true,
    ) {
        val resolved = pageConfig.copy(isRtl = isRtl)
        val changed = this.pageConfig != resolved
        this.pageConfig = resolved
        this.tapZoneLayout = tapZoneLayout
        this.tappingInvertMode = tappingInvertMode
        this.navigateToPan = navigateToPan
        container.setBackgroundColor(resolved.fallbackBgColor)
        pager.setBackgroundColor(resolved.fallbackBgColor)
        if (changed && items.isNotEmpty()) {
            val cur = adapterToDisplayIndex(pager.currentItem)
            adapter.notifyDataSetChanged()
            pager.setCurrentItem(displayToAdapterIndex(cur), false)
        }
    }

    fun moveToDisplayIndex(displayIndex: Int, smooth: Boolean = false) {
        if (displayIndex !in items.indices) return
        val item = items[displayIndex]
        if (item is ReaderDisplayItem.SinglePage) {
            item.session.loader.loadPage(item.page.index, preloadFollowing = true)
        }
        pager.setCurrentItem(displayToAdapterIndex(displayIndex), smooth)
    }

    /**
     * Komikku-style pan-before-flip: if the current page is zoomed in and can still pan in the
     * reading direction, pan first; otherwise advance/retreat to the adjacent page.
     */
    fun stepPage(forward: Boolean, allowPan: Boolean = navigateToPan) {
        if (items.isEmpty()) return
        val currentAdapterIdx = pager.currentItem
        val currentView = activeViews[currentAdapterIdx] as? ReaderPageView
        if (allowPan && currentView != null) {
            val panned = when {
                isVertical && forward && currentView.canPanDown() -> {
                    currentView.panDown()
                    true
                }
                isVertical && !forward && currentView.canPanUp() -> {
                    currentView.panUp()
                    true
                }
                !isVertical && !isRtl && forward && currentView.canPanRight() -> {
                    currentView.panRight()
                    true
                }
                !isVertical && !isRtl && !forward && currentView.canPanLeft() -> {
                    currentView.panLeft()
                    true
                }
                !isVertical && isRtl && forward && currentView.canPanLeft() -> {
                    currentView.panLeft()
                    true
                }
                !isVertical && isRtl && !forward && currentView.canPanRight() -> {
                    currentView.panRight()
                    true
                }
                else -> false
            }
            if (panned) return
        }

        val currentDisplay = adapterToDisplayIndex(currentAdapterIdx)
        val nextDisplay = if (forward) currentDisplay + 1 else currentDisplay - 1
        if (nextDisplay in items.indices) {
            moveToDisplayIndex(nextDisplay, smooth = true)
        }
    }

    fun destroy() {
        activeJobs.values.flatten().forEach { it.cancel() }
        activeJobs.clear()
        activeViews.clear()
        scope.cancel()
        pager.adapter = null
    }

    private fun handleTap(viewWidth: Int, viewHeight: Int, x: Float, y: Float) {
        val w = viewWidth.coerceAtLeast(1).toFloat()
        val h = viewHeight.coerceAtLeast(1).toFloat()
        val effectiveInvertH = if (isRtl) !tappingInvertMode.shouldInvertHorizontal else tappingInvertMode.shouldInvertHorizontal
        val action = TapNavigation.resolve(
            layout = tapZoneLayout,
            nx = x / w,
            ny = y / h,
            invertHorizontal = effectiveInvertH,
            invertVertical = tappingInvertMode.shouldInvertVertical,
        )
        when (action) {
            TapAction.MENU -> onToggleMenu()
            TapAction.NEXT -> stepPage(forward = true, allowPan = navigateToPan)
            TapAction.PREV -> stepPage(forward = false, allowPan = navigateToPan)
        }
    }

    private inner class ComicPagerAdapter : PagerAdapter() {

        override fun getCount(): Int = items.size

        override fun isViewFromObject(view: View, obj: Any): Boolean = view === obj

        var forceAllPositionsChanged: Boolean = false

        override fun getItemPosition(obj: Any): Int {
            if (forceAllPositionsChanged) return POSITION_NONE
            val view = obj as? View ?: return POSITION_NONE
            val tag = view.tag as? String ?: return POSITION_NONE
            val newDisplayIdx = items.indexOfFirst { itemSignature(it) == tag }
            if (newDisplayIdx < 0) return POSITION_NONE
            val newAdapterPos = displayToAdapterIndex(newDisplayIdx)
            val existingPos = activeViews.entries.firstOrNull { it.value === view }?.key
            if (existingPos == newAdapterPos) return POSITION_UNCHANGED
            if (existingPos != null) {
                activeViews.remove(existingPos)
                activeViews[newAdapterPos] = view
            }
            return newAdapterPos
        }

        private fun itemSignature(item: ReaderDisplayItem): String = when (item) {
            is ReaderDisplayItem.SinglePage -> "${item.stableKey}|${pageConfig.hashCode()}"
            is ReaderDisplayItem.DoublePage -> "${item.stableKey}|$isRtl|${pageConfig.hashCode()}"
            is ReaderDisplayItem.Transition -> "${item.stableKey}|${item.isLoaded}|${item.isPreloading}|${item.toChapterUuid}"
            is ReaderDisplayItem.EndComments -> "${item.stableKey}|end|${pageConfig.fallbackBgColor}"
        }

        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            val displayIndex = adapterToDisplayIndex(position)
            val item = items[displayIndex]
            val view: View = when (item) {
                is ReaderDisplayItem.SinglePage -> {
                    val pv = ReaderPageView(container.context, isWebtoon = false).apply {
                        onRetryClick = { item.session.loader.retryPage(item.page.index) }
                        onTap = { x, y -> handleTap(width, height, x, y) }
                        onUserZoom = { onHideMenu() }
                        onWideImageDetected = { onWidePageDetected(item.session.uuid, item.page.index) }
                        onLongTap = { file -> onPageLongTap(item.session.uuid, item.session.name, item.page.index, file) }
                    }
                    item.session.loader.loadPage(item.page.index, preloadFollowing = false)
                    val job = scope.launch {
                        item.page.status.collect { status ->
                            pv.render(status, item.page.index + 1, pageConfig, splitHalf = item.splitHalf)
                        }
                    }
                    activeJobs[pv] = listOf(job)
                    pv
                }
                is ReaderDisplayItem.DoublePage -> {
                    val spread = DoublePageSpreadView(container.context, isRtl = isRtl)
                    spread.setHasSecondPage(item.secondPage != null)
                    spread.firstView.onRetryClick = { item.session.loader.retryPage(item.firstPage.index) }
                    spread.firstView.onTap = { x, y ->
                        handleTap(spread.width, spread.height, spread.firstView.left + x, y)
                    }
                    spread.firstView.onUserZoom = { onHideMenu() }
                    spread.firstView.onWideImageDetected = { onWidePageDetected(item.session.uuid, item.firstPage.index) }
                    spread.firstView.onLongTap = { f -> onPageLongTap(item.session.uuid, item.session.name, item.firstPage.index, f) }
                    item.session.loader.loadPage(item.firstPage.index, preloadFollowing = false)

                    val jobs = mutableListOf<Job>()
                    jobs += scope.launch {
                        item.firstPage.status.collect { status ->
                            spread.firstView.render(status, item.firstPage.index + 1, pageConfig)
                        }
                    }
                    item.secondPage?.let { second ->
                        spread.secondView.onRetryClick = { item.session.loader.retryPage(second.index) }
                        spread.secondView.onTap = { x, y ->
                            handleTap(spread.width, spread.height, spread.secondView.left + x, y)
                        }
                        spread.secondView.onUserZoom = { onHideMenu() }
                        spread.secondView.onWideImageDetected = { onWidePageDetected(item.session.uuid, second.index) }
                        spread.secondView.onLongTap = { f -> onPageLongTap(item.session.uuid, item.session.name, second.index, f) }
                        item.session.loader.loadPage(second.index, preloadFollowing = false)
                        jobs += scope.launch {
                            second.status.collect { status ->
                                spread.secondView.render(status, second.index + 1, pageConfig)
                            }
                        }
                    }
                    activeJobs[spread] = jobs
                    spread
                }
                is ReaderDisplayItem.Transition -> {
                    createPagerTransitionView(container.context, item)
                }
                is ReaderDisplayItem.EndComments -> {
                    FrameLayout(container.context).apply {
                        setBackgroundColor(pageConfig.fallbackBgColor)
                        val card = ChapterEndCommentsNativeView(
                            context = container.context,
                            initialUuid = item.session.uuid,
                            initialName = item.session.name,
                            maxPreviewCount = EndCommentsPolicy.PREVIEW_LIMIT_PAGER,
                            endCommentsFlow = endCommentsFlow,
                            onOpenComments = onOpenChapterComments,
                            onRetry = onRetryEndComments,
                        )
                        addView(card, MATCH_PARENT, MATCH_PARENT)
                    }
                }
            }

            view.tag = itemSignature(item)
            container.addView(view, MATCH_PARENT, MATCH_PARENT)
            activeViews[position] = view
            return view
        }

        override fun destroyItem(container: ViewGroup, position: Int, obj: Any) {
            val view = obj as View
            if (activeViews[position] === view) {
                activeViews.remove(position)
            }
            activeJobs.remove(view)?.forEach { it.cancel() }
            when (view) {
                is ReaderPageView -> view.recycle()
                is DoublePageSpreadView -> view.recycle()
            }
            container.removeView(view)
        }
    }

    private fun createPagerTransitionView(ctx: Context, item: ReaderDisplayItem.Transition): View {
        val dp = ctx.resources.displayMetrics.density
        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#18212C"))
            cornerRadius = 20 * dp
            setStroke((1 * dp).toInt(), Color.parseColor("#24FFFFFF"))
        }
        val btnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#0A6CFF"))
            cornerRadius = 22 * dp
        }
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = cardBg
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            setPadding((26 * dp).toInt(), (30 * dp).toInt(), (26 * dp).toInt(), (30 * dp).toInt())

            addView(
                TextView(ctx).apply {
                    text = if (item.isNext) "已完成 · ${item.fromChapterName}" else "当前 · ${item.fromChapterName}"
                    setTextColor(Color.parseColor("#8FA3B8"))
                    textSize = 13f
                    gravity = Gravity.CENTER
                },
            )
            addView(
                TextView(ctx).apply {
                    text = when {
                        !item.isNext -> "上一话：${item.toChapterName ?: "无"}"
                        item.isLoaded -> "继续翻页进入：${item.toChapterName ?: "下一话"}"
                        item.isPreloading -> "正在预加载下一话：${item.toChapterName ?: ""}..."
                        !item.toChapterUuid.isNullOrBlank() -> "下一话：${item.toChapterName ?: ""}"
                        else -> "已经是最新一话了"
                    }
                    setTextColor(Color.parseColor("#F2F6FA"))
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, (12 * dp).toInt(), 0, (18 * dp).toInt())
                },
            )
            if (item.isPreloading) {
                addView(ProgressBar(ctx).apply { isIndeterminate = true })
            } else if (!item.isLoaded && !item.toChapterUuid.isNullOrBlank()) {
                addView(
                    Button(ctx).apply {
                        text = if (item.isNext) "加载下一话" else "切换到上一话"
                        background = btnBg
                        setTextColor(Color.WHITE)
                        textSize = 14f
                        typeface = Typeface.DEFAULT_BOLD
                        isAllCaps = false
                        stateListAnimator = null
                        minimumHeight = 0
                        minHeight = 0
                        setPadding((24 * dp).toInt(), (11 * dp).toInt(), (24 * dp).toInt(), (11 * dp).toInt())
                        setOnClickListener {
                            onJumpToChapter(item.toChapterUuid, item.toChapterName.orEmpty())
                        }
                    },
                )
            }
        }
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(pageConfig.fallbackBgColor)
            setPadding((24 * dp).toInt(), (28 * dp).toInt(), (24 * dp).toInt(), (28 * dp).toInt())
            setOnClickListener { onToggleMenu() }
            addView(card)
        }
    }
}
