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
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.WebtoonLayoutManager
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.TappingInvertMode
import app.copymanga.feature.reader.ChapterEndCommentsNativeView
import app.copymanga.feature.reader.model.EndCommentsPolicy
import app.copymanga.feature.reader.model.EndCommentsUiState
import app.copymanga.feature.reader.model.ReaderDisplayItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Seamless multi-chapter continuous webtoon viewer with:
 * - Multi-chapter transitions (auto-preloaded next chapter flows seamlessly without stopping)
 * - Optional page gaps, side padding, zoom-out lock, pinch & double-tap zoom
 * - Smooth configurable auto-scroll (auto-pauses on touch or overlay open)
 * - Long-tap on any page for Save / Share action sheet
 */
class WebtoonViewer(
    private val context: Context,
    private val onDisplayItemVisible: (ReaderDisplayItem) -> Unit,
    private val onToggleMenu: () -> Unit,
    private val onHideMenu: () -> Unit,
    private val onJumpToChapter: (uuid: String, name: String) -> Unit,
    private val onPageLongTap: (chapterUuid: String, chapterName: String, pageIndex: Int, file: File) -> Unit,
    private val endCommentsFlow: StateFlow<Map<String, EndCommentsUiState>> = MutableStateFlow(emptyMap()),
    private val onOpenChapterComments: (chapterUuid: String, chapterName: String, autoFocus: Boolean) -> Unit = { _, _, _ -> },
    private val onRetryEndComments: (chapterUuid: String) -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var items: List<ReaderDisplayItem> = emptyList()
    private var pageConfig: ReaderPageConfig = ReaderPageConfig()
    private var tapZoneLayout: TapZoneLayout = TapZoneLayout.EDGE
    private var tappingInvertMode: TappingInvertMode = TappingInvertMode.NONE
    private var sidePaddingPercent: Int = 0
    private var lastAppliedContainerWidth: Int = -1
    private var webtoonGaps: Boolean = false
    private var lastReportedKey: String = ""
    private var autoScrollJob: Job? = null
    private var autoScrollSpeed: Int = 0
    private var isTouching: Boolean = false
    private var isOverlayPaused: Boolean = false

    private val layoutManager: WebtoonLayoutManager = WebtoonLayoutManager(
        context = context,
        extraLayoutSpace = context.resources.displayMetrics.heightPixels,
    )

    private val adapter = WebtoonItemAdapter()

    val recyclerView: WebtoonRecyclerView = WebtoonRecyclerView(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        itemAnimator = null
        setHasFixedSize(false)
        this.layoutManager = this@WebtoonViewer.layoutManager
        this.adapter = this@WebtoonViewer.adapter
        tapListener = { ev ->
            val w = width.coerceAtLeast(1).toFloat()
            val h = height.coerceAtLeast(1).toFloat()
            val action = TapNavigation.resolve(
                layout = tapZoneLayout,
                nx = ev.x / w,
                ny = ev.y / h,
                invertHorizontal = tappingInvertMode.shouldInvertHorizontal,
                invertVertical = tappingInvertMode.shouldInvertVertical,
            )
            when (action) {
                TapAction.MENU -> onToggleMenu()
                TapAction.NEXT -> scrollByPage(forward = true)
                TapAction.PREV -> scrollByPage(forward = false)
            }
        }
        longTapListener = { ev ->
            val child = findChildViewUnder(ev.x, ev.y)
            val pos = child?.let { getChildAdapterPosition(it) } ?: RecyclerView.NO_POSITION
            val item = items.getOrNull(pos)
            if (item is ReaderDisplayItem.SinglePage) {
                val file = (child as? ReaderPageView)?.getCurrentFile()
                if (file != null) {
                    onPageLongTap(item.session.uuid, item.session.name, item.page.index, file)
                    true
                } else {
                    false
                }
            } else {
                false
            }
        }
        setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> isTouching = true
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> isTouching = false
            }
            false
        }
        addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            val newW = right - left
            val oldW = oldRight - oldLeft
            if (newW > 0 && (newW != oldW || lastAppliedContainerWidth != newW)) {
                applyResponsiveSidePadding(newW)
            }
        }
        addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                    val lm = this@WebtoonViewer.layoutManager
                    val pos = lm.findLastEndVisibleItemPosition()
                        .takeIf { it != RecyclerView.NO_POSITION }
                        ?: lm.findFirstVisibleItemPosition()
                    val item = items.getOrNull(pos) ?: return
                    if (item.stableKey != lastReportedKey) {
                        lastReportedKey = item.stableKey
                        if (item is ReaderDisplayItem.SinglePage) {
                            item.session.loader.loadPage(item.page.index, preloadFollowing = true)
                        }
                        onDisplayItemVisible(item)
                    }
                }
            },
        )
    }

    val container: WebtoonFrame = WebtoonFrame(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        onUserZoom = { onHideMenu() }
        onHorizontalSwipe = { forward ->
            scrollByPage(forward = if (tappingInvertMode.shouldInvertHorizontal) !forward else forward)
        }
        addView(recyclerView)
    }

    fun setItems(newItems: List<ReaderDisplayItem>, resetToPosition: Int? = null) {
        val oldItems = items
        val oldSize = oldItems.size
        val isPureAppend = resetToPosition == null &&
            oldSize > 0 &&
            newItems.size > oldSize &&
            oldItems.take(oldSize - 1).map { it.stableKey } == newItems.take(oldSize - 1).map { it.stableKey }

        // Detect pure prepend of previous chapter (or trimming) by matching first visible item's key
        val firstVisPos = layoutManager.findFirstVisibleItemPosition()
        val anchorKey = oldItems.getOrNull(firstVisPos)?.stableKey
        val anchorTop = layoutManager.findViewByPosition(firstVisPos)?.top ?: 0

        items = newItems
        if (isPureAppend) {
            adapter.notifyItemChanged(oldSize - 1)
            adapter.notifyItemRangeInserted(oldSize, newItems.size - oldSize)
        } else {
            lastReportedKey = ""
            adapter.notifyDataSetChanged()
            if (resetToPosition == null && anchorKey != null) {
                val newAnchorIdx = newItems.indexOfFirst { it.stableKey == anchorKey }
                if (newAnchorIdx >= 0) {
                    layoutManager.scrollToPositionWithOffset(newAnchorIdx, anchorTop)
                } else {
                    val removedItem = oldItems.getOrNull(firstVisPos)
                    if (removedItem is ReaderDisplayItem.EndComments) {
                        val lastPageIdx = newItems.indexOfLast {
                            (it is ReaderDisplayItem.SinglePage && it.session.uuid == removedItem.session.uuid) ||
                                (it is ReaderDisplayItem.DoublePage && it.session.uuid == removedItem.session.uuid)
                        }
                        if (lastPageIdx >= 0) {
                            layoutManager.scrollToPositionWithOffset(lastPageIdx, 0)
                        }
                    }
                }
            }
        }

        if (resetToPosition != null && newItems.isNotEmpty()) {
            val safePos = resetToPosition.coerceIn(0, newItems.lastIndex)
            val targetItem = newItems[safePos]
            if (targetItem is ReaderDisplayItem.SinglePage) {
                targetItem.session.loader.loadPage(targetItem.page.index, preloadFollowing = true)
            }
            layoutManager.scrollToPositionWithOffset(safePos, 0)
            lastReportedKey = targetItem.stableKey
            onDisplayItemVisible(targetItem)
        }
    }

    fun updateConfig(
        pageConfig: ReaderPageConfig,
        tapZoneLayout: TapZoneLayout,
        tappingInvertMode: TappingInvertMode,
        sidePaddingPercent: Int,
        webtoonGaps: Boolean,
        disableZoomOut: Boolean,
        doubleTapZoom: Boolean,
        autoScrollSpeed: Int,
        overlayVisible: Boolean,
    ) {
        val pageConfigChanged = this.pageConfig != pageConfig
        val gapsChanged = this.webtoonGaps != webtoonGaps
        val paddingChanged = this.sidePaddingPercent != sidePaddingPercent

        this.pageConfig = pageConfig
        this.tapZoneLayout = tapZoneLayout
        this.tappingInvertMode = tappingInvertMode
        this.sidePaddingPercent = sidePaddingPercent
        this.webtoonGaps = webtoonGaps
        this.isOverlayPaused = overlayVisible

        container.zoomOutDisabled = disableZoomOut
        container.doubleTapZoom = doubleTapZoom
        container.setBackgroundColor(pageConfig.fallbackBgColor)
        recyclerView.setBackgroundColor(pageConfig.fallbackBgColor)

        if (paddingChanged || lastAppliedContainerWidth != recyclerView.width) {
            applyResponsiveSidePadding(recyclerView.width)
        }
        if ((pageConfigChanged || gapsChanged) && items.isNotEmpty()) {
            adapter.notifyDataSetChanged()
        }

        if (this.autoScrollSpeed != autoScrollSpeed) {
            this.autoScrollSpeed = autoScrollSpeed
            restartAutoScroll()
        }
    }

    /**
     * Multi-window & tablet-safe horizontal padding:
     * Uses the actual container width (never DisplayMetrics) so split-screen & freeform windows
     * calculate padding accurately. On wide tablet windows (> 760dp) with default 0% padding,
     * softly caps webtoon strip width to 740dp to avoid over-stretching vertical comics.
     */
    private fun applyResponsiveSidePadding(containerWidthPx: Int) {
        if (containerWidthPx <= 0) return
        lastAppliedContainerWidth = containerWidthPx
        val density = context.resources.displayMetrics.density
        val pct = sidePaddingPercent.coerceIn(0, 25)
        val sidePx = if (pct > 0) {
            (containerWidthPx * (pct / 100f)).toInt()
        } else {
            val widthDp = containerWidthPx / density
            if (widthDp > 760f) {
                val maxContentPx = (740f * density).toInt()
                ((containerWidthPx - maxContentPx) / 2).coerceAtLeast(0)
            } else {
                0
            }
        }
        if (recyclerView.paddingLeft != sidePx || recyclerView.paddingRight != sidePx) {
            recyclerView.setPadding(sidePx, 0, sidePx, 0)
            recyclerView.clipToPadding = false
        }
    }

    private fun restartAutoScroll() {
        autoScrollJob?.cancel()
        autoScrollJob = null
        val speed = autoScrollSpeed
        if (speed <= 0) return
        val pxPerTick = (speed * 1.4f * context.resources.displayMetrics.density / 2.5f).toInt().coerceAtLeast(1)
        autoScrollJob = scope.launch {
            while (isActive) {
                delay(16L)
                if (!isTouching && !isOverlayPaused && recyclerView.canScrollVertically(1)) {
                    recyclerView.scrollBy(0, pxPerTick)
                }
            }
        }
    }

    fun moveToDisplayIndex(index: Int) {
        if (index !in items.indices) return
        val item = items[index]
        if (item is ReaderDisplayItem.SinglePage) {
            item.session.loader.loadPage(item.page.index, preloadFollowing = true)
        }
        layoutManager.scrollToPositionWithOffset(index, 0)
        lastReportedKey = item.stableKey
        onDisplayItemVisible(item)
    }

    fun scrollByPage(forward: Boolean) {
        val step = (recyclerView.height * 0.78f).toInt().coerceAtLeast(200)
        recyclerView.smoothScrollBy(0, if (forward) step else -step)
    }

    fun destroy() {
        autoScrollJob?.cancel()
        scope.cancel()
        recyclerView.adapter = null
    }

    private inner class WebtoonItemAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemCount(): Int = items.size

        override fun getItemViewType(position: Int): Int = when (items[position]) {
            is ReaderDisplayItem.Transition -> VIEW_TYPE_TRANSITION
            is ReaderDisplayItem.EndComments -> VIEW_TYPE_END_COMMENTS
            else -> VIEW_TYPE_PAGE
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return when (viewType) {
                VIEW_TYPE_PAGE -> PageViewHolder(ReaderPageView(parent.context, isWebtoon = true))
                VIEW_TYPE_END_COMMENTS -> {
                    EndCommentsViewHolder(
                        ChapterEndCommentsNativeView(
                            context = parent.context,
                            initialUuid = "",
                            initialName = "",
                            maxPreviewCount = EndCommentsPolicy.PREVIEW_LIMIT_WEBTOON,
                            endCommentsFlow = endCommentsFlow,
                            onOpenComments = onOpenChapterComments,
                            onRetry = onRetryEndComments,
                        ),
                    )
                }
                else -> TransitionViewHolder(createTransitionView(parent.context))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = items[position]
            when (holder) {
                is PageViewHolder -> if (item is ReaderDisplayItem.SinglePage) holder.bind(item)
                is TransitionViewHolder -> if (item is ReaderDisplayItem.Transition) holder.bind(item)
                is EndCommentsViewHolder -> if (item is ReaderDisplayItem.EndComments) holder.bind(item)
            }
        }

        override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
            if (holder is PageViewHolder) holder.unbind()
        }
    }

    private inner class PageViewHolder(
        private val pageView: ReaderPageView,
    ) : RecyclerView.ViewHolder(pageView) {
        private var observeJob: Job? = null

        fun bind(item: ReaderDisplayItem.SinglePage) {
            observeJob?.cancel()
            val dp = pageView.resources.displayMetrics.density
            val lp = (pageView.layoutParams as? RecyclerView.LayoutParams)
                ?: RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            lp.bottomMargin = if (webtoonGaps) (14 * dp).toInt() else 0
            pageView.layoutParams = lp

            pageView.onRetryClick = { item.session.loader.retryPage(item.page.index) }
            item.session.loader.loadPage(item.page.index, preloadFollowing = false)
            observeJob = scope.launch {
                item.page.status.collect { status ->
                    pageView.render(status, item.page.index + 1, pageConfig)
                }
            }
        }

        fun unbind() {
            observeJob?.cancel()
            observeJob = null
            pageView.recycle()
        }
    }

    private inner class EndCommentsViewHolder(
        private val cardView: ChapterEndCommentsNativeView,
    ) : RecyclerView.ViewHolder(cardView) {
        fun bind(item: ReaderDisplayItem.EndComments) {
            val dp = cardView.resources.displayMetrics.density
            val lp = (cardView.layoutParams as? RecyclerView.LayoutParams)
                ?: RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            lp.width = MATCH_PARENT
            lp.height = WRAP_CONTENT
            lp.topMargin = (8 * dp).toInt()
            lp.bottomMargin = (16 * dp).toInt()
            lp.leftMargin = (12 * dp).toInt()
            lp.rightMargin = (12 * dp).toInt()
            cardView.layoutParams = lp
            cardView.bind(item.session.uuid, item.session.name)
        }
    }

    private inner class TransitionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val topLabel: TextView = view.findViewWithTag("tr_top")
        private val mainLabel: TextView = view.findViewWithTag("tr_main")
        private val progress: ProgressBar = view.findViewWithTag("tr_progress")
        private val actionBtn: Button = view.findViewWithTag("tr_btn")

        fun bind(item: ReaderDisplayItem.Transition) {
            if (!item.isNext) {
                topLabel.text = "当前：${item.fromChapterName}"
                mainLabel.text = "上一话：${item.toChapterName ?: "无"}"
                progress.isVisible = false
                if (!item.toChapterUuid.isNullOrBlank()) {
                    actionBtn.isVisible = true
                    actionBtn.text = "切换到上一话"
                    actionBtn.setOnClickListener {
                        onJumpToChapter(item.toChapterUuid, item.toChapterName.orEmpty())
                    }
                } else {
                    actionBtn.isVisible = false
                }
            } else if (item.isLoaded) {
                topLabel.text = "已完成：${item.fromChapterName}"
                mainLabel.text = "▼ 继续下拉进入：${item.toChapterName ?: "下一话"}"
                progress.isVisible = false
                actionBtn.isVisible = false
            } else if (item.isPreloading) {
                topLabel.text = "已完成：${item.fromChapterName}"
                mainLabel.text = "正在预加载下一话：${item.toChapterName ?: ""}..."
                progress.isVisible = true
                actionBtn.isVisible = false
            } else if (!item.toChapterUuid.isNullOrBlank()) {
                topLabel.text = "已完成：${item.fromChapterName}"
                mainLabel.text = "下一话：${item.toChapterName ?: ""}"
                progress.isVisible = false
                actionBtn.isVisible = true
                actionBtn.text = "加载下一话"
                actionBtn.setOnClickListener {
                    onJumpToChapter(item.toChapterUuid, item.toChapterName.orEmpty())
                }
            } else {
                topLabel.text = "已完成：${item.fromChapterName}"
                mainLabel.text = "已经是最新一话了"
                progress.isVisible = false
                actionBtn.isVisible = false
            }
        }
    }

    private fun createTransitionView(ctx: Context): View {
        val dp = ctx.resources.displayMetrics.density
        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#18212C"))
            cornerRadius = 18 * dp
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
            setPadding((22 * dp).toInt(), (24 * dp).toInt(), (22 * dp).toInt(), (24 * dp).toInt())

            addView(
                TextView(ctx).apply {
                    tag = "tr_top"
                    setTextColor(Color.parseColor("#8FA3B8"))
                    textSize = 12.5f
                    gravity = Gravity.CENTER
                },
            )
            addView(
                TextView(ctx).apply {
                    tag = "tr_main"
                    setTextColor(Color.parseColor("#F2F6FA"))
                    textSize = 15.5f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, (8 * dp).toInt(), 0, (14 * dp).toInt())
                },
            )
            addView(
                ProgressBar(ctx).apply {
                    tag = "tr_progress"
                    isIndeterminate = true
                    isVisible = false
                },
            )
            addView(
                Button(ctx).apply {
                    tag = "tr_btn"
                    background = btnBg
                    setTextColor(Color.WHITE)
                    textSize = 13.5f
                    typeface = Typeface.DEFAULT_BOLD
                    isAllCaps = false
                    stateListAnimator = null
                    minimumHeight = 0
                    minHeight = 0
                    setPadding((22 * dp).toInt(), (10 * dp).toInt(), (22 * dp).toInt(), (10 * dp).toInt())
                    isVisible = false
                },
            )
        }
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            setPadding((20 * dp).toInt(), (32 * dp).toInt(), (20 * dp).toInt(), (32 * dp).toInt())
            addView(card)
        }
    }

    companion object {
        private const val VIEW_TYPE_PAGE = 0
        private const val VIEW_TYPE_TRANSITION = 1
        private const val VIEW_TYPE_END_COMMENTS = 2
    }
}
