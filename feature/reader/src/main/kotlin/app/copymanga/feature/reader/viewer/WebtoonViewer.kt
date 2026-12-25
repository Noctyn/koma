package app.copymanga.feature.reader.viewer

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.WebtoonLayoutManager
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
 * Continuous vertical webtoon comic viewer backed by [WebtoonFrame] + [WebtoonRecyclerView]
 * + [WebtoonLayoutManager] + tiled [WebtoonSubsamplingImageView].
 */
class WebtoonViewer(
    private val context: Context,
    private val onPageChanged: (Int) -> Unit,
    private val onToggleMenu: () -> Unit,
    private val onNextChapter: () -> Unit,
    private val onPrevChapter: () -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loader: CopyMangaPageLoader? = null
    private var pages: List<ReaderPage> = emptyList()
    private var nextChapterName: String? = null
    private var cropBorders: Boolean = false
    private var tapZoneLayout: TapZoneLayout = TapZoneLayout.EDGE
    private var sidePaddingPercent: Int = 0
    private var currentReportedPage: Int = -1

    private val layoutManager: WebtoonLayoutManager = WebtoonLayoutManager(
        context = context,
        extraLayoutSpace = context.resources.displayMetrics.heightPixels,
    )

    private val adapter = WebtoonPageAdapter()

    val recyclerView: WebtoonRecyclerView = WebtoonRecyclerView(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        itemAnimator = null
        setHasFixedSize(false)
        this.layoutManager = this@WebtoonViewer.layoutManager
        this.adapter = this@WebtoonViewer.adapter
        tapListener = { ev ->
            val w = width.coerceAtLeast(1).toFloat()
            val h = height.coerceAtLeast(1).toFloat()
            val action = TapNavigation.resolve(tapZoneLayout, ev.x / w, ev.y / h)
            when (action) {
                TapAction.MENU -> onToggleMenu()
                TapAction.NEXT -> scrollByPage(forward = true)
                TapAction.PREV -> scrollByPage(forward = false)
            }
        }
        addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                    val lm = this@WebtoonViewer.layoutManager
                    val lastPos = lm.findLastEndVisibleItemPosition()
                        .takeIf { it != RecyclerView.NO_POSITION }
                        ?: lm.findFirstVisibleItemPosition()
                    if (lastPos in pages.indices && lastPos != currentReportedPage) {
                        currentReportedPage = lastPos
                        loader?.loadPage(lastPos, preloadFollowing = true)
                        onPageChanged(lastPos)
                    }
                }
            },
        )
    }

    val container: WebtoonFrame = WebtoonFrame(context).apply {
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        addView(recyclerView)
    }

    fun setChapter(
        pageLoader: CopyMangaPageLoader,
        initialPage: Int,
        nextChapterTitle: String?,
    ) {
        loader = pageLoader
        pages = pageLoader.pages
        nextChapterName = nextChapterTitle
        currentReportedPage = -1
        adapter.notifyDataSetChanged()

        val safePage = initialPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        if (pages.isNotEmpty()) {
            pageLoader.loadPage(safePage, preloadFollowing = true)
            layoutManager.scrollToPositionWithOffset(safePage, 0)
            currentReportedPage = safePage
            onPageChanged(safePage)
        }
    }

    fun updateConfig(
        cropBorders: Boolean,
        tapZoneLayout: TapZoneLayout,
        sidePaddingPercent: Int,
        backgroundColor: Int,
    ) {
        val cropChanged = this.cropBorders != cropBorders
        val paddingChanged = this.sidePaddingPercent != sidePaddingPercent
        this.cropBorders = cropBorders
        this.tapZoneLayout = tapZoneLayout
        this.sidePaddingPercent = sidePaddingPercent
        container.setBackgroundColor(backgroundColor)
        recyclerView.setBackgroundColor(backgroundColor)
        if (paddingChanged) {
            val sidePx = (context.resources.displayMetrics.widthPixels * (sidePaddingPercent.coerceIn(0, 25) / 100f)).toInt()
            recyclerView.setPadding(sidePx, 0, sidePx, 0)
            recyclerView.clipToPadding = false
        }
        if (cropChanged && pages.isNotEmpty()) {
            adapter.notifyDataSetChanged()
        }
    }

    fun moveToPage(index: Int) {
        if (index !in pages.indices) return
        loader?.loadPage(index, preloadFollowing = true)
        layoutManager.scrollToPositionWithOffset(index, 0)
        currentReportedPage = index
        onPageChanged(index)
    }

    fun scrollByPage(forward: Boolean) {
        val step = (recyclerView.height * 0.78f).toInt().coerceAtLeast(200)
        if (forward) {
            if (!recyclerView.canScrollVertically(1)) {
                onNextChapter()
            } else {
                recyclerView.smoothScrollBy(0, step)
            }
        } else {
            if (!recyclerView.canScrollVertically(-1)) {
                onPrevChapter()
            } else {
                recyclerView.smoothScrollBy(0, -step)
            }
        }
    }

    fun destroy() {
        scope.cancel()
        recyclerView.adapter = null
    }

    private inner class WebtoonPageAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemCount(): Int = if (pages.isEmpty()) 0 else pages.size + 1

        override fun getItemViewType(position: Int): Int =
            if (position < pages.size) VIEW_TYPE_PAGE else VIEW_TYPE_FOOTER

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return if (viewType == VIEW_TYPE_PAGE) {
                PageViewHolder(ReaderPageView(parent.context, isWebtoon = true))
            } else {
                FooterViewHolder(createFooterView(parent.context))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (holder) {
                is PageViewHolder -> holder.bind(pages[position])
                is FooterViewHolder -> holder.bind(nextChapterName)
            }
        }

        override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
            if (holder is PageViewHolder) {
                holder.unbind()
            }
        }
    }

    private inner class PageViewHolder(
        private val pageView: ReaderPageView,
    ) : RecyclerView.ViewHolder(pageView) {
        private var observeJob: Job? = null

        fun bind(page: ReaderPage) {
            observeJob?.cancel()
            pageView.onRetryClick = { loader?.retryPage(page.index) }
            loader?.loadPage(page.index, preloadFollowing = false)
            observeJob = scope.launch {
                page.status.collect { status ->
                    pageView.render(status, page.index + 1, cropBorders)
                }
            }
        }

        fun unbind() {
            observeJob?.cancel()
            observeJob = null
            pageView.recycle()
        }
    }

    private inner class FooterViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val titleView: TextView = view.findViewWithTag("footer_title")
        private val nextButton: Button = view.findViewWithTag("footer_next_btn")

        fun bind(nextTitle: String?) {
            if (!nextTitle.isNullOrBlank()) {
                titleView.text = "本话已读完"
                nextButton.text = "下一话：$nextTitle"
                nextButton.visibility = View.VISIBLE
                nextButton.setOnClickListener { onNextChapter() }
            } else {
                titleView.text = "已是最新话"
                nextButton.visibility = View.GONE
            }
        }
    }

    private fun createFooterView(ctx: Context): View {
        val dp = ctx.resources.displayMetrics.density
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            setPadding((24 * dp).toInt(), (48 * dp).toInt(), (24 * dp).toInt(), (88 * dp).toInt())

            val tv = TextView(ctx).apply {
                tag = "footer_title"
                setTextColor(Color.LTGRAY)
                textSize = 15f
                gravity = Gravity.CENTER
            }
            val btn = Button(ctx).apply {
                tag = "footer_next_btn"
            }
            addView(tv)
            addView(
                btn,
                LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                    topMargin = (14 * dp).toInt()
                },
            )
        }
    }

    companion object {
        private const val VIEW_TYPE_PAGE = 0
        private const val VIEW_TYPE_FOOTER = 1
    }
}
