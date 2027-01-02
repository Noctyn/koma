package app.copymanga.feature.reader

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.prefs.ColorFilterBlendMode
import app.copymanga.core.data.prefs.DoublePageMode
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.TappingInvertMode
import app.copymanga.core.data.prefs.ZoomStartPosition
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.design.CmAccentPalette
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmOptionPickerSheet
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSheetOption
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmTheme
import app.copymanga.core.design.CopyMangaColorScheme
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.rememberSystemAnimationsEnabled
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.feature.reader.decode.ImageProcessor
import app.copymanga.feature.reader.model.ReaderChapterItem
import app.copymanga.feature.reader.viewer.PagerViewer
import app.copymanga.feature.reader.viewer.ReaderPageConfig
import app.copymanga.feature.reader.viewer.WebtoonViewer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.koin.android.ext.android.get
import java.io.File

class ReaderActivity : ComponentActivity() {

    internal lateinit var viewModel: ReaderViewModel
    internal lateinit var readerPrefs: ReaderPreferences
    internal lateinit var copyPrefs: CopyMangaPreferences
    internal lateinit var chapterStorage: ChapterStorage

    internal var activeWebtoonViewer: WebtoonViewer? = null
    internal var activePagerViewer: PagerViewer? = null
    internal var activeReadingMode: ReadingMode = ReadingMode.WEBTOON
    internal var onToggleOverlayKey: (() -> Unit)? = null
    internal var onOpenChaptersKey: (() -> Unit)? = null
    internal var onOpenSettingsKey: (() -> Unit)? = null
    internal var onDismissActivePanelKey: (() -> Boolean)? = null
    internal var lastWheelStepMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        readerPrefs = get()
        copyPrefs = get()
        chapterStorage = get()

        if (copyPrefs.secureScreenEnabled().get()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        val comicPathWord = intent.getStringExtra(EXTRA_COMIC_PATH_WORD).orEmpty()
        val comicTitle = intent.getStringExtra(EXTRA_COMIC_TITLE).orEmpty()
        val comicCover = intent.getStringExtra(EXTRA_COMIC_COVER).orEmpty()
        val chapterUuid = intent.getStringExtra(EXTRA_CHAPTER_UUID).orEmpty()
        val chapterName = intent.getStringExtra(EXTRA_CHAPTER_NAME).orEmpty()
        val startPage = intent.getIntExtra(EXTRA_START_PAGE, 0)

        if (comicPathWord.isBlank() || chapterUuid.isBlank()) {
            Toast.makeText(this, "章节参数缺失", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        viewModel = ReaderViewModel(
            comicPathWord = comicPathWord,
            comicTitle = comicTitle,
            comicCover = comicCover,
            initialChapterUuid = chapterUuid,
            initialChapterName = chapterName,
            initialStartPage = startPage,
            apiService = get<CopyMangaApiService>(),
            baseClient = get<OkHttpClient>(),
            copyMangaPreferences = copyPrefs,
            readerPreferences = readerPrefs,
            storage = chapterStorage,
            bookshelfRepository = get<BookshelfRepository>(),
            historyRepository = get<HistoryRepository>(),
        )

        setContent {
            val reduceMotionPref by remember { copyPrefs.reduceMotion().changes() }
                .collectAsState(initial = copyPrefs.reduceMotion().get())
            val accentPaletteKey by remember { copyPrefs.accentPalette().changes() }
                .collectAsState(initial = copyPrefs.accentPalette().get())
            val dynamicColorEnabled by remember { copyPrefs.dynamicColor().changes() }
                .collectAsState(initial = copyPrefs.dynamicColor().get())
            val systemAnimationsEnabled by rememberSystemAnimationsEnabled()
            val context = LocalContext.current
            val palette = CmAccentPalette.fromKey(accentPaletteKey)
            val readerColorScheme = when {
                dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    dynamicDarkColorScheme(context)
                }
                else -> CopyMangaColorScheme.schemeFor(palette, darkTheme = true)
            }
            CmTheme(
                darkTheme = true,
                colorScheme = readerColorScheme,
                glassEnabled = false,
                reducedMotion = reduceMotionPref || !systemAnimationsEnabled,
                feedbackBottomInset = 76.dp,
            ) {
                ReaderScreenContent()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (readerPrefs.volumeKeysEnabled().get()) {
            val inverted = readerPrefs.volumeKeysInverted().get()
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    stepPage(forward = !inverted)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    stepPage(forward = inverted)
                    return true
                }
            }
        }
        val isRtl = activeReadingMode == ReadingMode.RIGHT_TO_LEFT
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                stepPage(forward = !isRtl)
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                stepPage(forward = isRtl)
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                stepPage(forward = true)
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                stepPage(forward = false)
                return true
            }
            KeyEvent.KEYCODE_SPACE -> {
                val shiftPressed = event?.isShiftPressed == true
                stepPage(forward = !shiftPressed)
                return true
            }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_M -> {
                onToggleOverlayKey?.invoke()
                return true
            }
            KeyEvent.KEYCODE_L -> {
                onOpenChaptersKey?.invoke()
                return true
            }
            KeyEvent.KEYCODE_S -> {
                onOpenSettingsKey?.invoke()
                return true
            }
            KeyEvent.KEYCODE_ESCAPE -> {
                if (onDismissActivePanelKey?.invoke() == true) {
                    return true
                }
                finish()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
        if (event != null &&
            event.action == MotionEvent.ACTION_SCROLL &&
            event.isFromSource(InputDevice.SOURCE_CLASS_POINTER) &&
            activePagerViewer != null
        ) {
            val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            val now = System.currentTimeMillis()
            if (vScroll != 0f && now - lastWheelStepMs > 180L) {
                lastWheelStepMs = now
                stepPage(forward = vScroll < 0f)
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    internal fun stepPage(forward: Boolean) {
        activeWebtoonViewer?.scrollByPage(forward)
        activePagerViewer?.stepPage(forward)
    }

    internal fun setImmersiveBars(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    internal fun applyOrientation(orientation: ReaderOrientation) {
        requestedOrientation = when (orientation) {
            ReaderOrientation.FREE -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ReaderOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ReaderOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    internal fun applyBrightness(enabled: Boolean, value: Int) {
        val lp = window.attributes
        lp.screenBrightness = if (!enabled) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else if (value <= 0) {
            0.01f
        } else {
            (value / 100f).coerceIn(0.01f, 1f)
        }
        window.attributes = lp
    }

    internal fun applyCutoutMode(shortEdges: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = if (shortEdges) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
            window.attributes = lp
        }
    }

    internal fun applyHardwareColorMatrix(view: View, grayscale: Boolean, inverted: Boolean) {
        val desiredState = (if (grayscale) 1 else 0) or (if (inverted) 2 else 0)
        if (view.tag == desiredState) return
        view.tag = desiredState
        if (!grayscale && !inverted) {
            view.setLayerType(View.LAYER_TYPE_NONE, null)
            return
        }
        val matrix = ColorMatrix()
        if (grayscale) {
            matrix.setSaturation(0f)
        }
        if (inverted) {
            val inv = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, 0f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            matrix.postConcat(inv)
        }
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        view.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
    }

    override fun onStop() {
        if (::viewModel.isInitialized) {
            viewModel.flushProgress()
        }
        super.onStop()
    }

    override fun onDestroy() {
        activeWebtoonViewer?.destroy()
        activePagerViewer?.destroy()
        activeWebtoonViewer = null
        activePagerViewer = null
        if (::viewModel.isInitialized) {
            viewModel.destroy()
        }
        super.onDestroy()
    }

    internal data class LongPressPageTarget(
        val chapterUuid: String,
        val chapterName: String,
        val pageIndex: Int,
        val file: File,
        val info: String,
    )

    companion object {
        private const val EXTRA_COMIC_PATH_WORD = "comic_path_word"
        private const val EXTRA_COMIC_TITLE = "comic_title"
        private const val EXTRA_COMIC_COVER = "comic_cover"
        private const val EXTRA_CHAPTER_UUID = "chapter_uuid"
        private const val EXTRA_CHAPTER_NAME = "chapter_name"
        private const val EXTRA_START_PAGE = "start_page"
        internal const val DRAWER_ALL_GROUPS = "__all_groups__"

        fun newIntent(context: Context, params: ReaderEntry.LaunchParams): Intent {
            return Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_COMIC_PATH_WORD, params.comicPathWord)
                putExtra(EXTRA_COMIC_TITLE, params.comicTitle)
                putExtra(EXTRA_COMIC_COVER, params.comicCover)
                putExtra(EXTRA_CHAPTER_UUID, params.chapterUuid)
                putExtra(EXTRA_CHAPTER_NAME, params.chapterName)
                putExtra(EXTRA_START_PAGE, params.startPage)
            }
        }
    }
}
