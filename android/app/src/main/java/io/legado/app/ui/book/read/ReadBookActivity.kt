package io.legado.app.ui.book.read

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.dafeiyu.toolsapp.feature.culture.novel.FontManager
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookHighlight
import io.legado.app.data.entities.BookProgress
import io.legado.app.help.book.BookContent
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.model.ReadBook
import io.legado.app.model.ReaderBridge
import io.legado.app.ui.book.read.page.ContentTextView
import io.legado.app.ui.book.read.page.ReadView
import io.legado.app.ui.book.read.page.delegate.PageDelegate
import io.legado.app.ui.book.read.page.entities.TextChapter
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import io.legado.app.ui.book.read.page.provider.TextPageFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * legado 原版阅读引擎在工具箱内的宿主 Activity。
 * 实现 ReadView.CallBack / ContentTextView.CallBack，把阅读页直接挂到 [readView] 上。
 * 数据由 [ReaderBridge] 提供：工具箱小说工具填好桥后启动本 Activity。
 * 阅读菜单、界面设置、目录、字体、亮度等 UI 由 [LegadoReaderUi] 以 Compose 覆盖层绘制。
 */
class ReadBookActivity : AppCompatActivity(),
    ReadView.CallBack,
    ContentTextView.CallBack {

    lateinit var readView: ReadView
        private set

    /** 阅读界面 UI 状态（菜单 / 面板 / 亮度 / 夜间 / 自动翻页）。 */
    val ui = ReaderUiState()
    private lateinit var overlayView: ComposeView
    private lateinit var rootView: FrameLayout
    private var statusBarInsetTop = 0

    /** PageView 判断多窗口时隐藏状态栏占位。 */
    val isInMultiWindow: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) isInMultiWindowMode else false

    override var isSelectingSearchResult: Boolean = false

    private var loading = false
    private var pendingReload = false
    private var pendingReset = false
    private var pendingIndex = 0
    /** 换章完成后需要定位到的页（书签跳转用）。 */
    private var pendingPageAfterLoad: Int? = null

    /** 当前居中章节的绝对索引（工具箱目录下标）。 */
    private var absoluteIndex = 0
    /** 当前窗口内各 TextChapter 对应的绝对索引，与 ReadBook.chapters 顺序一致。 */
    private val windowAbs = mutableListOf<Int>()

    private val applyHandler = Handler(Looper.getMainLooper())
    private val applyRunnable = Runnable { applyStyleNow() }
    private val uiPrefs by lazy { getSharedPreferences("legado_reader_ui", MODE_PRIVATE) }
    private val downloadingFonts = mutableSetOf<Int>()

    // 常亮 / 黑屏计时
    private val keepLightHandler = Handler(Looper.getMainLooper())
    private val clearKeepLightRunnable = Runnable {
        runCatching { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // 朗读
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsPendingStart = false
    private var ttsLastPageText = ""
    private var ttsTurning = false
    private val ttsHandler = Handler(Looper.getMainLooper())
    private val ttsPollRunnable = object : Runnable {
        private var attempts = 0
        override fun run() {
            if (!ui.ttsPlaying) return
            val text = pageTextForTts()
            if (text.isNotBlank() && text != ttsLastPageText) {
                speakPage(text)
            } else if (attempts < 16) {
                attempts++
                ttsHandler.postDelayed(this, 350L)
            } else {
                stopTts()
                toast("朗读已到末尾")
            }
        }

        fun startPolling() {
            attempts = 0
            ttsHandler.removeCallbacks(this)
            ttsHandler.postDelayed(this, 350L)
        }
    }

    // 全文搜索
    private var searchJob: Job? = null

    // 换源
    private var sourceJob: Job? = null

    /** 供 Compose 覆盖层读取的信息。 */
    val currentChapterIndex: Int get() = absoluteIndex
    val currentBookTitle: String
        get() = ReadBook.book?.name?.takeIf { it.isNotBlank() } ?: "阅读"
    val currentChapterTitle: String
        get() = ReadBook.curTextChapter?.title?.takeIf { it.isNotBlank() }
            ?: ReadBook.book?.durChapterTitle.orEmpty()
    val chapterCount: Int get() = ReaderBridge.source?.chapters()?.size ?: 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(com.dafeiyu.toolsapp.R.layout.view_read_root)
        readView = findViewById(com.dafeiyu.toolsapp.R.id.read_view)

        ui.isNight = AppConfig.isNightTheme
        // 夜间模式兜底：旧配置里正文/标题仍是深色时改为夜间浅色，避免深底黑字
        if (ui.isNight && !isLightColor(ReadBookConfig.textColor)) {
            ReadBookConfig.textColor = Color.parseColor("#A6A6A6")
            ReadBookConfig.titleTextColor = Color.parseColor("#CCCCCC")
            ReadBookConfig.titleNumberTextColor = Color.parseColor("#A6A6A6")
        }
        ui.brightness = uiPrefs.getFloat("brightness", 0.6f).coerceIn(0f, 1f)
        ui.autoBrightness = uiPrefs.getBoolean("auto_brightness", false)

        // Compose 覆盖层：菜单/设置/目录等，不在显示时设为 GONE 以免拦截引擎触摸
        val root = findViewById<FrameLayout>(com.dafeiyu.toolsapp.R.id.read_root)
        rootView = root
        // 自绘状态栏背景：窗口延伸到状态栏之下，内容用顶部 padding 让出状态栏，收起状态栏后内容全屏
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
                statusBarInsetTop = maxOf(bars.top, cutout.top)
                val top = if (ReadBookConfig.hideStatusBar) 0 else statusBarInsetTop
                if (v.paddingTop != top) v.setPadding(0, top, 0, 0)
                insets
            }
            ViewCompat.requestApplyInsets(root)
        }
        overlayView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { ReaderOverlay(this@ReadBookActivity, ui) }
            visibility = View.GONE
        }
        root.addView(
            overlayView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        lifecycleScope.launch {
            snapshotFlow { ui.menuVisible || ui.panel != null }.collect { show ->
                overlayView.visibility = if (show) View.VISIBLE else View.GONE
                updateSystemBarStyle(ui.menuVisible && ui.panel == null)
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (val panel = ui.panel) {
                    ReaderPanel.FONT, ReaderPanel.PADDING, ReaderPanel.CUSTOM_BG, ReaderPanel.REPLACE -> {
                        ui.panel = ReaderPanel.STYLE
                    }
                    ReaderPanel.SEARCH -> {
                        cancelSearch()
                        ui.panel = null
                    }
                    ReaderPanel.CLICK_ZONES, ReaderPanel.BOOKMARK, ReaderPanel.SOURCES, ReaderPanel.MORE -> {
                        ui.panel = ReaderPanel.SETTINGS
                    }
                    ReaderPanel.TTS -> {
                        stopTts()
                        ui.panel = null
                    }
                    null -> if (ui.menuVisible) {
                        ui.menuVisible = false
                    } else {
                        finish()
                    }
                    else -> ui.panel = null
                }
            }
        })

        val bridge = ReaderBridge.source
        if (bridge == null) {
            finish()
            return
        }

        ReadBook.book = bridge.book()
        absoluteIndex = ReadBook.durChapterIndex
        // 引擎翻章回调给出的是窗口内局部索引，映射回绝对索引后重建窗口
        ReadBook.onChapterChange = { localIndex ->
            val abs = windowAbs.getOrNull(localIndex)
            if (abs != null) {
                absoluteIndex = abs
                bridge.onChapterChanged(abs)
                loadCurrent(abs, reset = true)
            }
        }

        readView.upPageAnim()
        readView.upStyle()

        updateSystemBarStyle(false)
        applyCutoutMode()
        applyKeepLightFromPrefs()
        if (uiPrefs.contains("brightness") && !ui.autoBrightness) {
            applyWindowBrightness(ui.brightness)
        }
        readView.post {
            applySystemBars()
            loadCurrent(absoluteIndex, reset = true)
            screenOffTimerStart()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        runCatching {
            applyCutoutMode()
            applySystemBars()
            updateSystemBarStyle(ui.menuVisible && ui.panel == null)
            readView.post { scheduleApply(120) }
        }
    }

    // ------------------------------------------------------------ 排版与页面刷新

    /** 按当前绝对 index 构造 ±1 章 TextChapter，喂给引擎并刷新页面。 */
    private fun loadCurrent(index: Int, reset: Boolean) {
        val bridge = ReaderBridge.source ?: return
        val chapters = bridge.chapters()
        if (chapters.isEmpty()) return
        val safe = index.coerceIn(0, chapters.lastIndex)
        if (loading) {
            pendingReload = true
            pendingReset = pendingReset || reset
            pendingIndex = safe
            return
        }
        loading = true
        lifecycleScope.launch(Dispatchers.IO) {
            val built = mutableListOf<TextChapter>()
            val absList = mutableListOf<Int>()
            val offsets = listOf(-1, 0, 1)
            var currentPos = 0
            for (off in offsets) {
                val i = safe + off
                if (i !in chapters.indices) continue
                val chapter = chapters[i]
                val content = runCatching { bridge.content(i) }.getOrDefault("")
                val textChapter = buildTextChapter(chapter, i, chapters.size, content)
                if (i == safe) currentPos = built.size
                built.add(textChapter)
                absList.add(i)
            }
            val curChapter = built.getOrNull(currentPos)
            withContext(Dispatchers.Main) {
                windowAbs.clear()
                windowAbs.addAll(absList)
                ReadBook.setChapters(built)
                ReadBook.durChapterIndex = currentPos
                if (reset) {
                    ReadBook.durPageIndex = 0
                    ReadBook.durChapterPos = 0
                }
                ReadBook.book?.let {
                    it.durChapterIndex = safe
                    it.durChapterTitle = chapters.getOrNull(safe)?.title.orEmpty()
                }
                readView.upContent(resetPageOffset = reset)
            }
            // 原版引擎排版是异步的：消费 layoutChannel，首屏到达即刷新，之后逐页更新进度。
            if (curChapter != null) {
                var firstShown = false
                for (page in curChapter.layoutChannel) {
                    withContext(Dispatchers.Main) {
                        if (!firstShown) {
                            readView.upContent(resetPageOffset = reset)
                            firstShown = true
                        }
                        readView.onLayoutPageCompleted(page.index, page)
                    }
                }
                withContext(Dispatchers.Main) {
                    readView.upContent(resetPageOffset = false)
                    // 书签跳转等场景：排版完成后直接定位到目标页
                    pendingPageAfterLoad?.let { target ->
                        pendingPageAfterLoad = null
                        val cur = ReadBook.curTextChapter
                        if (cur != null && cur.pageSize > 0) {
                            val p = target.coerceIn(0, cur.pageSize - 1)
                            ReadBook.durPageIndex = p
                            runCatching { readView.upContent(resetPageOffset = false) }
                        }
                    }
                }
            }
            withContext(Dispatchers.Main) {
                loading = false
                syncPageState()
                upBookmarkIndicator()
                if (pendingReload) {
                    val nextIndex = pendingIndex
                    val nextReset = pendingReset
                    pendingReload = false
                    pendingReset = false
                    loadCurrent(nextIndex, nextReset)
                }
            }
        }
    }

    private fun buildTextChapter(
        chapter: BookChapter,
        index: Int,
        chapterSize: Int,
        content: String,
    ): TextChapter {
        val book = ReadBook.book!!
        val zhMode = ReaderContentTools.zhMode()
        val displayTitle = ReaderContentTools.convertZh(
            ReaderContentTools.applyReplace(chapter.title), zhMode
        ).ifBlank { chapter.title }
        val normTitle = normalizeTitleForDedup(displayTitle)
        val rawLines = content.replace("\r\n", "\n")
            .lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .toList()
        val bodyLines = mutableListOf<String>()
        var titleChecked = 0
        rawLines.forEach { line ->
            val cleaned = ReaderContentTools.convertZh(
                ReaderContentTools.applyReplace(line), zhMode
            )
            if (cleaned.isBlank()) return@forEach
            // 部分书源正文首行会重复章节标题，去掉避免和引擎标题叠字
            if (titleChecked < 2 && normalizeTitleForDedup(cleaned) == normTitle) {
                titleChecked++
                return@forEach
            }
            bodyLines.add(cleaned)
        }
        if (bodyLines.isEmpty()) bodyLines.add("（本章暂无正文）")
        val bookContent = BookContent(textList = bodyLines)
        return ChapterProvider.getTextChapterAsync(
            lifecycleScope, book, chapter, displayTitle, bookContent, chapterSize,
            saveChapterData = false,
        )
    }

    private fun normalizeTitleForDedup(title: String): String =
        title.replace(Regex("[\\s　]+"), "").trim()

    /** 配置变化后延迟合并刷新，避免拖动滑条时连续重排。 */
    fun scheduleApply(delayMs: Long = 50L) {
        applyHandler.removeCallbacks(applyRunnable)
        if (delayMs <= 0L) {
            applyStyleNow()
        } else {
            applyHandler.postDelayed(applyRunnable, delayMs)
        }
    }

    private fun applyStyleNow() {
        runCatching { ChapterProvider.upLayout() }
        runCatching { ChapterProvider.upStyle() }
        runCatching { readView.upStyle() }
        loadCurrent(absoluteIndex, reset = false)
    }

    /** 翻页动画切换：必须重建 PageDelegate，否则引擎仍在用旧的翻页实现。 */
    fun onPageAnimChanged() {
        applyHandler.removeCallbacks(applyRunnable)
        runCatching { readView.upPageAnim() }
        applyStyleNow()
    }

    // ------------------------------------------------------------ 目录 / 翻页 / 自动翻页

    fun jumpToChapter(index: Int) {
        val total = chapterCount
        if (total <= 0) return
        val target = index.coerceIn(0, total - 1)
        if (target == absoluteIndex) return
        absoluteIndex = target
        pendingPageAfterLoad = null
        ReaderBridge.source?.onChapterChanged(target)
        loadCurrent(target, reset = true)
    }

    private fun jumpToChapterWithPage(index: Int, page: Int) {
        val total = chapterCount
        if (total <= 0) return
        val target = index.coerceIn(0, total - 1)
        if (target != absoluteIndex) {
            pendingPageAfterLoad = page
            absoluteIndex = target
            ReaderBridge.source?.onChapterChanged(target)
            loadCurrent(target, reset = true)
        } else {
            jumpToPage(page)
        }
    }

    fun jumpToPage(page: Int) {
        val cur = ReadBook.curTextChapter ?: return
        val target = page.coerceIn(0, (cur.pageSize - 1).coerceAtLeast(0))
        ReadBook.durPageIndex = target
        runCatching { readView.upContent(resetPageOffset = true) }
        syncPageState()
    }

    fun toggleAutoPage() {
        val pager = readView.autoPager
        if (pager.isRunning) {
            pager.stop()
            ui.autoPage = false
        } else {
            pager.start()
            ui.autoPage = true
            ui.menuVisible = false
            ui.panel = null
        }
    }

    private fun syncPageState() {
        val chapter = ReadBook.curTextChapter
        val count = (chapter?.pageSize ?: 1).coerceAtLeast(1)
        ui.pageCount = count
        ui.currentPage = ReadBook.durPageIndex.coerceIn(0, count - 1)
        ui.pageTick++
    }

    // ------------------------------------------------------------ 亮度 / 夜间 / 配色

    fun setBrightness(value: Float) {
        val v = value.coerceIn(0f, 1f)
        ui.brightness = v
        uiPrefs.edit().putFloat("brightness", v).apply()
        if (!ui.autoBrightness) applyWindowBrightness(v)
    }

    private fun applyWindowBrightness(v: Float) {
        runCatching {
            window.attributes = window.attributes.apply {
                screenBrightness = v.coerceIn(0.01f, 1f)
            }
        }
    }

    fun setAutoBrightness(auto: Boolean) {
        ui.autoBrightness = auto
        uiPrefs.edit().putBoolean("auto_brightness", auto).apply()
        if (auto) {
            runCatching {
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        } else {
            applyWindowBrightness(ui.brightness)
        }
    }

    fun toggleNightMode() {
        if (AppConfig.isNightTheme) {
            val bg = uiPrefs.getInt("day_bg", Color.parseColor("#FFF6E8"))
            val text = uiPrefs.getInt("day_text", Color.parseColor("#333333"))
            val title = uiPrefs.getInt("day_title", Color.parseColor("#222222"))
            applyReaderColors(bg, text, title, false)
        } else {
            uiPrefs.edit()
                .putInt("day_bg", ReadBookConfig.bgMeanColor)
                .putInt("day_text", ReadBookConfig.textColor)
                .putInt("day_title", ReadBookConfig.titleTextColor)
                .apply()
            applyReaderColors(
                Color.parseColor("#121212"),
                Color.parseColor("#A6A6A6"),
                Color.parseColor("#CCCCCC"),
                true,
            )
        }
    }

    /** 应用一套背景/文字颜色（legado-E 的预设与自定义背景共用）。 */
    fun applyReaderColors(bg: Int, text: Int, title: Int, night: Boolean) {
        ReadBookConfig.bgMeanColor = bg
        ReadBookConfig.bgStyle = String.format("#%06X", 0xFFFFFF and bg)
        ReadBookConfig.textColor = text
        ReadBookConfig.titleTextColor = title
        ReadBookConfig.titleNumberTextColor = text
        AppConfig.isNightTheme = night
        ReadBookConfig.upBg(0, 0)
        ReadBookConfig.upBgAlpha()
        runCatching {
            readView.upBg()
            readView.upStyle()
        }
        ui.isNight = night
        updateSystemBarStyle(ui.menuVisible && ui.panel == null)
        scheduleApply(20)
    }

    fun applyTextColors(bg: Int, text: Int, night: Boolean) {
        applyReaderColors(bg, text, text, night)
    }

    // ------------------------------------------------------------ 字体

    fun isFontDownloading(index: Int): Boolean = downloadingFonts.contains(index)

    fun downloadFont(entry: FontManager.FontEntry) {
        if (entry.index in downloadingFonts) return
        downloadingFonts.add(entry.index)
        ui.fontVersion++
        lifecycleScope.launch {
            val result = FontManager.download(applicationContext, entry)
            downloadingFonts.remove(entry.index)
            ui.fontVersion++
            if (result.isSuccess) {
                selectFont(entry)
                toast("字体已下载并应用")
            } else {
                val msg = result.exceptionOrNull()?.message ?: "网络异常"
                toast("字体下载失败：$msg")
            }
        }
    }

    /** entry 为 null 表示恢复系统默认字体。 */
    fun selectFont(entry: FontManager.FontEntry?) {
        val path = if (entry == null) "" else FontManager.localFile(this, entry).absolutePath
        ReadBookConfig.textFont = path
        ReadBookConfig.resolvedTitleFont = path
        scheduleApply(0)
    }

    // ------------------------------------------------------------ 简繁转换与替换净化

    fun zhModeLabel(): String = ZhMode.label(ReaderContentTools.zhMode())

    fun cycleZhMode() {
        val next = (ReaderContentTools.zhMode() + 1) % 3
        ReaderContentTools.setZhMode(next)
        ui.zhTick++
        scheduleApply(0)
    }

    fun applyContentFilterChanged() {
        ui.replaceTick++
        scheduleApply(0)
    }

    // ------------------------------------------------------------ 全文搜索

    fun searchBook(query: String) {
        ui.searchQuery = query
        searchJob?.cancel()
        val q = query.trim()
        if (q.isEmpty()) {
            ui.searching = false
            ui.searchProgress = ""
            ui.searchResults = emptyList()
            return
        }
        val bridge = ReaderBridge.source ?: return
        val chapters = bridge.chapters()
        val total = chapters.size
        if (total == 0) {
            ui.searching = false
            ui.searchResults = emptyList()
            ui.searchProgress = "目录为空，无法搜索"
            return
        }
        ui.searching = true
        ui.searchResults = emptyList()
        ui.searchProgress = "正在搜索 0/$total…"
        searchJob = lifecycleScope.launch(Dispatchers.IO) {
            val results = ArrayList<ReaderSearchHit>()
            var scanned = 0
            var lastUi = 0L
            for (i in 0 until total) {
                if (!isActive) break
                val content = runCatching { bridge.content(i) }.getOrDefault("")
                if (content.isNotEmpty()) {
                    var from = 0
                    var matchedCount = 0
                    while (matchedCount < 3) {
                        val at = content.indexOf(q, from, ignoreCase = true)
                        if (at < 0) break
                        if (matchedCount == 0) {
                            val start = (at - 24).coerceAtLeast(0)
                            val end = (at + q.length + 36).coerceAtMost(content.length)
                            val snippet = content.substring(start, end).replace('\n', ' ').trim()
                            results.add(
                                ReaderSearchHit(
                                    chapterIndex = i,
                                    chapterTitle = chapters[i].title.ifBlank { "第${i + 1}章" },
                                    snippet = snippet,
                                )
                            )
                        }
                        matchedCount++
                        from = at + q.length
                    }
                }
                scanned++
                val now = System.currentTimeMillis()
                if (now - lastUi > 250L || scanned == total) {
                    lastUi = now
                    val snapshot = results.toList()
                    withContext(Dispatchers.Main) {
                        if (ui.searchQuery == query) {
                            ui.searchResults = snapshot
                            ui.searchProgress = "已搜 $scanned/$total 章 · 找到 ${snapshot.size} 处"
                        }
                    }
                }
            }
            withContext(Dispatchers.Main) {
                if (ui.searchQuery == query) {
                    ui.searching = false
                    ui.searchProgress = if (scanned >= total) {
                        "已搜完 $total 章 · 找到 ${results.size} 处"
                    } else {
                        "已停止 · 已搜 $scanned/$total 章 · 找到 ${results.size} 处"
                    }
                }
            }
        }
    }

    fun cancelSearch() {
        searchJob?.cancel()
        ui.searching = false
    }

    fun clearSearch() {
        cancelSearch()
        ui.searchQuery = ""
        ui.searchResults = emptyList()
        ui.searchProgress = ""
    }

    fun jumpToSearchResult(hit: ReaderSearchHit) {
        ui.panel = null
        cancelSearch()
        jumpToChapter(hit.chapterIndex)
        toast("已跳到：${hit.chapterTitle}")
    }

    // ------------------------------------------------------------ 换源

    fun loadSourceOptions(force: Boolean = false) {
        if (ui.sourcesLoading) return
        sourceJob?.cancel()
        ui.sourcesLoading = true
        sourceJob = lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching { ReaderBridge.source?.sourceOptions(force) }.getOrNull().orEmpty()
            }
            ui.sourceOptions = list
            ui.sourcesLoading = false
        }
    }

    fun refreshSourceOptions() {
        ui.sourceOptions = emptyList()
        loadSourceOptions(force = true)
    }

    fun switchSource(option: ReaderBridge.SourceOption) {
        if (ui.sourcesLoading) return
        sourceJob?.cancel()
        ui.sourcesLoading = true
        sourceJob = lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { ReaderBridge.source?.switchSource(option.id) == true }.getOrDefault(false)
            }
            ui.sourcesLoading = false
            if (ok) {
                val bridge = ReaderBridge.source
                if (bridge != null) {
                    ReadBook.book = bridge.book()
                    absoluteIndex = 0
                    ReadBook.durChapterIndex = 0
                    ReadBook.durPageIndex = 0
                    ReadBook.durChapterPos = 0
                    pendingPageAfterLoad = null
                    loadCurrent(0, reset = true)
                    ui.panel = null
                    toast("已切换到书源：${option.name}")
                }
            } else {
                toast("切换失败：该来源目录为空或加载失败")
            }
        }
    }

    // ------------------------------------------------------------ 朗读（TTS）

    private fun ensureTts(): Boolean {
        if (tts != null) return ttsReady
        ttsReady = false
        ui.ttsReady = false
        ui.ttsUnavailable = false
        runCatching {
            tts = TextToSpeech(this) { status ->
                val ok = status == TextToSpeech.SUCCESS
                ttsReady = ok
                ui.ttsReady = ok
                ui.ttsUnavailable = !ok
                if (ok) {
                    val engine = tts
                    runCatching {
                        val lang = Locale.CHINA
                        val res = engine?.setLanguage(lang)
                        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine?.setLanguage(Locale.getDefault())
                        }
                        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                runOnUiThread { ui.ttsSpeaking = true }
                            }

                            override fun onDone(utteranceId: String?) {
                                if (utteranceId != TTS_UTTERANCE) return
                                runOnUiThread {
                                    ui.ttsSpeaking = false
                                    if (!ui.ttsPlaying) return@runOnUiThread
                                    if (ui.ttsAutoNext) {
                                        advanceTtsPage()
                                    } else {
                                        ui.ttsPlaying = false
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                runOnUiThread {
                                    ui.ttsSpeaking = false
                                    ui.ttsPlaying = false
                                    toast("朗读出错，请检查系统语音引擎")
                                }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                runOnUiThread {
                                    ui.ttsSpeaking = false
                                    ui.ttsPlaying = false
                                    toast("朗读出错，请检查系统语音引擎")
                                }
                            }
                        })
                    }
                    if (ttsPendingStart) {
                        ttsPendingStart = false
                        startTtsSpeaking()
                    }
                } else {
                    tts = null
                    ui.ttsPlaying = false
                    toast("当前设备没有可用的语音引擎")
                }
            }
        }
        if (tts == null) {
            ttsPendingStart = false
            ui.ttsPlaying = false
            ui.ttsUnavailable = true
            return false
        }
        return true
    }

    private fun pageTextForTts(): String {
        val page = runCatching { readView.curPage.textPage }.getOrNull() ?: return ""
        val raw = page.text
        if (raw.isBlank() || page.lines.isEmpty()) return ""
        return raw.replace(Regex("[ \\t]+"), " ").trim()
    }

    fun ttsToggle() {
        if (ui.ttsPlaying) stopTts() else startTts()
    }

    fun startTts() {
        ui.ttsPlaying = true
        ensureTts()
        if (ttsReady) {
            startTtsSpeaking()
        } else if (tts != null) {
            ttsPendingStart = true
        } else {
            ui.ttsPlaying = false
        }
    }

    private fun startTtsSpeaking() {
        val text = pageTextForTts()
        if (text.isBlank()) {
            toast("当前页没有可朗读的正文")
            ui.ttsPlaying = false
            return
        }
        speakPage(text)
    }

    private fun speakPage(text: String) {
        val engine = tts ?: return
        ttsLastPageText = text
        ttsTurning = false
        val max = runCatching { TextToSpeech.getMaxSpeechInputLength() }.getOrDefault(3800)
        runCatching {
            engine.setSpeechRate(ui.ttsRate.coerceIn(0.5f, 2.0f))
            if (text.length <= max) {
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, TTS_UTTERANCE)
            } else {
                var start = 0
                var first = true
                while (start < text.length) {
                    val end = (start + max).coerceAtMost(text.length)
                    val piece = text.substring(start, end)
                    val mode = if (first) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    engine.speak(piece, mode, null, if (first) TTS_UTTERANCE else "tts_cont_$start")
                    first = false
                    start = end
                }
            }
        }.onFailure {
            ui.ttsPlaying = false
            toast("朗读启动失败：${it.message ?: "未知错误"}")
        }
    }

    private fun advanceTtsPage() {
        if (ttsTurning) return
        ttsTurning = true
        readView.pageDelegate?.nextPageByAnim(0)
        ttsHandler.post { ttsPollRunnable.startPolling() }
    }

    fun stopTts() {
        ttsPendingStart = false
        ttsHandler.removeCallbacks(ttsPollRunnable)
        runCatching { tts?.stop() }
        ui.ttsPlaying = false
        ui.ttsSpeaking = false
        ttsTurning = false
    }

    fun ttsSetRate(rate: Float) {
        ui.ttsRate = rate.coerceIn(0.5f, 2.0f)
        runCatching { tts?.setSpeechRate(ui.ttsRate) }
        if (ui.ttsPlaying && ui.ttsSpeaking) {
            val text = pageTextForTts()
            if (text.isNotBlank()) speakPage(text)
        }
    }

    fun ttsToggleAutoNext() {
        ui.ttsAutoNext = !ui.ttsAutoNext
    }

    fun ttsRateLabel(): String = when {
        ui.ttsRate <= 0.8f -> "0.8x"
        ui.ttsRate <= 1.05f -> "1.0x"
        ui.ttsRate <= 1.3f -> "1.2x"
        else -> "1.5x"
    }

    fun cycleTtsRate() {
        val rates = listOf(0.8f, 1.0f, 1.2f, 1.5f)
        val idx = rates.indexOfFirst { kotlin.math.abs(it - ui.ttsRate) < 0.06f }
        ttsSetRate(rates[(idx + 1) % rates.size])
    }

    // ------------------------------------------------------------ 书签

    fun bookmarks(): List<ReaderBookmark> {
        @Suppress("UNUSED_EXPRESSION")
        ui.bookmarkTick
        val url = ReadBook.book?.bookUrl ?: return emptyList()
        val mode = ReaderContentTools.zhMode()
        return ReaderContentTools.bookmarksOf(url).map {
            it.copy(chapterTitle = ReaderContentTools.convertZh(it.chapterTitle, mode))
        }
    }

    override fun toggleBookmark() {
        val book = ReadBook.book ?: return
        val abs = absoluteIndex
        val pageIdx = ReadBook.durPageIndex
        if (ReaderContentTools.isBookmarked(book.bookUrl, abs, pageIdx)) {
            ReaderContentTools.removeBookmark(book.bookUrl, abs, pageIdx)
            toast("已移除书签")
        } else {
            val page = runCatching { readView.curPage.textPage }.getOrNull()
            val title = ReadBook.curTextChapter?.title?.ifBlank { currentChapterTitle } ?: currentChapterTitle
            val preview = page?.text?.trim()?.take(80).orEmpty()
            ReaderContentTools.addBookmark(
                ReaderBookmark(
                    bookUrl = book.bookUrl,
                    chapterIndex = abs,
                    pageIndex = pageIdx,
                    chapterTitle = title,
                    preview = preview,
                    createdAt = System.currentTimeMillis(),
                )
            )
            toast("已添加书签")
        }
        ui.bookmarkTick++
        upBookmarkIndicator()
    }

    fun removeBookmark(bookmark: ReaderBookmark) {
        ReaderContentTools.removeBookmark(bookmark.bookUrl, bookmark.chapterIndex, bookmark.pageIndex)
        ui.bookmarkTick++
        upBookmarkIndicator()
    }

    fun jumpToBookmark(bookmark: ReaderBookmark) {
        ui.panel = null
        jumpToChapterWithPage(bookmark.chapterIndex, bookmark.pageIndex)
    }

    // ------------------------------------------------------------ 屏幕常亮 / 系统栏

    fun orientationLabel(): String = listOf("跟随系统", "竖屏", "横屏")
        .getOrElse(uiPrefs.getInt("orientation", 0)) { "跟随系统" }

    fun cycleOrientation() {
        val next = (uiPrefs.getInt("orientation", 0) + 1) % 3
        uiPrefs.edit().putInt("orientation", next).apply()
        requestedOrientation = when (next) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            2 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun keepLightLabel(): String = listOf("默认", "5分钟", "10分钟", "30分钟", "常亮")
        .getOrElse(uiPrefs.getInt("keep_light", 0)) { "默认" }

    fun cycleKeepLight() {
        val next = (uiPrefs.getInt("keep_light", 0) + 1) % 5
        uiPrefs.edit().putInt("keep_light", next).apply()
        applyKeepLight(next)
    }

    private fun applyKeepLightFromPrefs() {
        applyKeepLight(uiPrefs.getInt("keep_light", 0))
    }

    /** 重置黑屏倒计时：阅读交互时保持屏幕点亮。 */
    private fun restartKeepLightTimer() {
        val level = uiPrefs.getInt("keep_light", 0)
        keepLightHandler.removeCallbacks(clearKeepLightRunnable)
        if (level == 0) {
            runCatching { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            return
        }
        runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        if (level in 1..3) {
            val minutes = when (level) {
                1 -> 5L
                2 -> 10L
                else -> 30L
            }
            keepLightHandler.postDelayed(clearKeepLightRunnable, minutes * 60_000L)
        }
    }

    private fun applyKeepLight(level: Int) {
        restartKeepLightTimer()
    }

    fun applySystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (ReadBookConfig.hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
        if (ReadBookConfig.hideNavigationBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
        if (::rootView.isInitialized) {
            val top = if (ReadBookConfig.hideStatusBar) 0 else statusBarInsetTop
            if (rootView.paddingTop != top) rootView.setPadding(0, top, 0, 0)
        }
        // 系统栏显隐改变阅读区域大小，重新排版
        readView.post { scheduleApply(80) }
    }

    fun applyCutoutMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                window.attributes = window.attributes.apply {
                    // 必须允许延伸进刘海/状态栏区域，否则窗口帧仍被顶下去，状态栏会露出系统黑底；
                    // 内容是否让出刘海由 root 的顶部 padding 控制（隐藏状态栏时 padding=0）。
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (::rootView.isInitialized) ViewCompat.requestApplyInsets(rootView)
            }
        }
    }

    fun applyTextSelectAble() {
        runCatching { readView.curPage.upSelectAble(AppConfig.textSelectAble) }
    }

    fun resetClickZones() {
        AppConfig.clickActionTL = 2
        AppConfig.clickActionTC = 2
        AppConfig.clickActionTR = 1
        AppConfig.clickActionML = 2
        AppConfig.clickActionMC = 0
        AppConfig.clickActionMR = 1
        AppConfig.clickActionBL = 2
        AppConfig.clickActionBC = 1
        AppConfig.clickActionBR = 1
    }

    fun showReaderInfo() {
        val chapter = ReadBook.curTextChapter
        val pageCount = (chapter?.pageSize ?: 1).coerceAtLeast(1)
        val page = (ReadBook.durPageIndex + 1).coerceIn(1, pageCount)
        val anim = listOf("覆盖", "平移", "仿真", "滚动", "无动画")
            .getOrElse(ReadBookConfig.pageAnim) { "覆盖" }
        val fontName = ReadBookConfig.textFont.substringAfterLast('/').ifBlank { "系统默认" }
        val message = buildString {
            appendLine("书名：$currentBookTitle")
            appendLine("章节：$currentChapterTitle")
            appendLine("页码：$page/$pageCount")
            appendLine("字号：${ReadBookConfig.textSize}  ·  字距：${String.format(Locale.US, "%.2f", ReadBookConfig.letterSpacing)}")
            appendLine("行距：${ReadBookConfig.lineSpacingExtra / 10f}  ·  段距：${ReadBookConfig.paragraphSpacing / 10f}")
            appendLine("翻页：$anim")
            appendLine("背景：#%06X".format(0xFFFFFF and ReadBookConfig.bgMeanColor))
            appendLine("简繁：${ZhMode.label(ReaderContentTools.zhMode())}")
            appendLine("替换规则：${ReaderContentTools.enabledReplaceRuleCount()}/${ReaderContentTools.replaceRuleCount()} 条启用")
            append("字体：$fontName")
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("阅读信息")
            .setMessage(message)
            .setPositiveButton("确定", null)
            .show()
    }

    private fun updateSystemBarStyle(menuOpen: Boolean) {
        val bg = if (menuOpen) 0xFF795548.toInt() else ReadBookConfig.bgMeanColor
        runCatching {
            if (::rootView.isInitialized) rootView.setBackgroundColor(bg)
            // 窗口延伸到状态栏下方后状态栏区透明，显示 rootView 的阅读背景色
            window.statusBarColor = Color.TRANSPARENT
            val panelOpen = ui.menuVisible || ui.panel != null
            val navBg = when {
                menuOpen -> 0xFF795548.toInt()
                panelOpen -> if (isLightColor(ReadBookConfig.bgMeanColor)) 0xFFF2F2F2.toInt() else 0xFF2A2A2A.toInt()
                else -> bg
            }
            window.navigationBarColor = Color.TRANSPARENT
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = !menuOpen && isLightColor(bg)
            controller.isAppearanceLightNavigationBars = isLightColor(navBg)
        }
    }

    fun toast(message: String) {
        if (message.isNotBlank()) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { applyHandler.removeCallbacksAndMessages(null) }
        runCatching { keepLightHandler.removeCallbacksAndMessages(null) }
        runCatching { searchJob?.cancel() }
        runCatching { sourceJob?.cancel() }
        stopTts()
        runCatching { tts?.shutdown() }
        tts = null
        runCatching { readView.autoPager.stop() }
        runCatching { readView.onDestroy() }
        ReadBook.onChapterChange = null
        ReaderBridge.source?.onClosed()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (AppConfig.volumeKeyPage) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    readView.pageDelegate?.prevPageByAnim(readView.defaultAnimationSpeed)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    readView.pageDelegate?.nextPageByAnim(readView.defaultAnimationSpeed)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (AppConfig.volumeKeyPage &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    /** 目录面板：列出全部章节，点击跳转。 */
    private fun showChapterList() {
        ui.menuVisible = false
        ui.panel = ReaderPanel.CHAPTERS
    }

    // ---- ReadView.CallBack ----
    override val isInitFinish: Boolean get() = true

    override fun showActionMenu() {
        ui.panel = null
        ui.autoPage = readView.autoPager.isRunning
        ui.menuVisible = !ui.menuVisible
    }

    override fun screenOffTimerStart() {
        restartKeepLightTimer()
        syncPageState()
        upBookmarkIndicator()
    }

    override fun showTextActionMenu() {}
    override fun autoPageStop() {
        ui.autoPage = false
    }

    override fun openChapterList() {
        showChapterList()
    }

    override fun addBookmark() {
        toggleBookmark()
    }

    override fun changeReplaceRuleState() {
        ui.menuVisible = false
        ui.panel = ReaderPanel.REPLACE
    }

    override fun setReplacePreview(enabled: Boolean) {}

    override fun toggleReadAloud() {
        if (ui.ttsPlaying) {
            stopTts()
        } else {
            ui.menuVisible = false
            ui.panel = ReaderPanel.TTS
            startTts()
        }
    }

    override fun openSearchActivity(searchWord: String?) {
        ui.menuVisible = false
        ui.panel = ReaderPanel.SEARCH
        if (!searchWord.isNullOrBlank()) {
            searchBook(searchWord)
        }
    }

    override fun upSystemUiVisibility() {}

    override fun sureNewProgress(progress: BookProgress) {}

    // ---- ContentTextView.CallBack ----
    override val headerHeight: Int get() = readView.curPage.headerHeight
    override val imgBgPaddingStart: Int get() = readView.curPage.imgBgPaddingStart
    override val pageFactory: TextPageFactory get() = readView.pageFactory
    override val pageDelegate: PageDelegate? get() = readView.pageDelegate
    override val isScroll: Boolean get() = readView.isScroll
    override fun onReadScroll(offset: Int) {
        // 滚动偏移已经由 ScrollPageDelegate -> ContentTextView.scroll 处理；
        // 这里只把可见位置同步进阅读进度，不能再调用 curPage.scroll()，
        // 否则一次滑动会被递归放大成连续翻页（上下翻页瞬间跳过整章、极不顺畅）。
        runCatching { readView.updateScrollReadPosition() }
    }
    override fun upSelectedStart(x: Float, y: Float, top: Float) {
        readView.curPage.selectStartMove(x, y)
    }

    override fun upSelectedEnd(x: Float, y: Float) { readView.curPage.selectEndMove(x, y) }
    override fun onImageLongPress(x: Float, y: Float, src: String) {}
    override fun onCancelSelect() { readView.cancelSelect() }
    override fun onLongScreenshotTouchEvent(event: MotionEvent): Boolean = false
    override fun oldClickImg(src: String): Boolean = false
    override fun clickImg(click: String, src: String) {}
    override fun onReviewClick(paragraphNum: Int, count: Int, chapterIndex: Int) {}
    override fun onHighlightClick(highlight: BookHighlight, x: Float, y: Float) {}
    override fun onHighlightRuleClick(ruleId: Long, x: Float, y: Float) {}

    /** PageView 书签指示器刷新。 */
    fun upBookmarkIndicator() {
        runCatching {
            val pageView = readView.curPage
            val bookUrl = ReadBook.book?.bookUrl ?: return@runCatching
            val hasBookmark = ReaderContentTools.isBookmarked(bookUrl, absoluteIndex, ReadBook.durPageIndex)
            val show = AppConfig.pullToToggleBookmark && !readView.isScroll && hasBookmark
            pageView.showBookmarkIndicator(show)
        }
    }

    companion object {
        private const val TTS_UTTERANCE = "reader_page"
    }
}
