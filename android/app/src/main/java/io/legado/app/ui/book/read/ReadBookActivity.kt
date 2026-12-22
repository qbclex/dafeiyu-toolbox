package io.legado.app.ui.book.read

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.dafeiyu.toolsapp.feature.culture.novel.FontManager
import io.legado.app.constant.PageAnim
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    /** PageView 判断多窗口时隐藏状态栏占位。 */
    val isInMultiWindow: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) isInMultiWindowMode else false

    override var isSelectingSearchResult: Boolean = false

    private var loading = false
    private var pendingReload = false
    private var pendingReset = false
    private var pendingIndex = 0

    /** 当前居中章节的绝对索引（工具箱目录下标）。 */
    private var absoluteIndex = 0
    /** 当前窗口内各 TextChapter 对应的绝对索引，与 ReadBook.chapters 顺序一致。 */
    private val windowAbs = mutableListOf<Int>()

    private val applyHandler = Handler(Looper.getMainLooper())
    private val applyRunnable = Runnable { applyStyleNow() }
    private val uiPrefs by lazy { getSharedPreferences("legado_reader_ui", MODE_PRIVATE) }
    private val downloadingFonts = mutableSetOf<Int>()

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
                when {
                    ui.panel != null -> ui.panel = null
                    ui.menuVisible -> ui.menuVisible = false
                    else -> finish()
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
                }
            }
            withContext(Dispatchers.Main) {
                loading = false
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
        val lines = content.lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .toList()
        val textList = buildList {
            add(chapter.title)
            if (lines.isEmpty()) add("（本章暂无正文）") else addAll(lines)
        }
        val bookContent = BookContent(textList = textList)
        return ChapterProvider.getTextChapterAsync(
            lifecycleScope, book, chapter, chapter.title, bookContent, chapterSize,
            saveChapterData = false,
        )
    }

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
        ReaderBridge.source?.onChapterChanged(target)
        loadCurrent(target, reset = true)
    }

    fun jumpToPage(page: Int) {
        val cur = ReadBook.curTextChapter ?: return
        val target = page.coerceIn(0, (cur.pageSize - 1).coerceAtLeast(0))
        ReadBook.durPageIndex = target
        readView.upContent(resetPageOffset = true)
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
        }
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
                toast("字体下载失败：${result.exceptionOrNull()?.message ?: "网络异常"}")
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

    // ------------------------------------------------------------ 设置面板项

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

    private fun applyKeepLight(level: Int) {
        if (level == 4) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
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
        // 系统栏显隐改变阅读区域大小，重新排版
        readView.post { scheduleApply(80) }
    }

    fun applyCutoutMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = if (AppConfig.extendCutout) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                    }
                }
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
            appendLine("字号：${ReadBookConfig.textSize}  ·  字距：${ReadBookConfig.letterSpacing}")
            appendLine("行距：${ReadBookConfig.lineSpacingExtra / 10f}  ·  段距：${ReadBookConfig.paragraphSpacing / 10f}")
            appendLine("翻页：$anim")
            appendLine("背景：#%06X".format(0xFFFFFF and ReadBookConfig.bgMeanColor))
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
            window.statusBarColor = bg
            val panelOpen = ui.menuVisible || ui.panel != null
            val navBg = when {
                menuOpen -> 0xFF795548.toInt()
                panelOpen -> if (isLightColor(ReadBookConfig.bgMeanColor)) 0xFFF2F2F2.toInt() else 0xFF2A2A2A.toInt()
                else -> bg
            }
            window.navigationBarColor = navBg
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

    /** 目录面板：列出全部章节，点击跳转。 */
    private fun showChapterList() {
        ui.menuVisible = false
        ui.panel = ReaderPanel.CHAPTERS
    }

    // ---- ReadView.CallBack ----
    override val isInitFinish: Boolean get() = true
    override fun showActionMenu() {
        ui.panel = null
        ui.menuVisible = !ui.menuVisible
    }
    override fun screenOffTimerStart() {}
    override fun showTextActionMenu() {}
    override fun autoPageStop() {}
    override fun openChapterList() { showChapterList() }
    override fun addBookmark() { toast("书签功能暂未开放") }
    override fun toggleBookmark() { toast("书签功能暂未开放") }
    override fun changeReplaceRuleState() {}
    override fun setReplacePreview(enabled: Boolean) {}
    override fun openSearchActivity(searchWord: String?) { toast("全文搜索暂未开放") }
    override fun upSystemUiVisibility() {}
    override fun sureNewProgress(progress: BookProgress) {}

    // ---- ContentTextView.CallBack ----
    override val headerHeight: Int get() = readView.curPage.headerHeight
    override val imgBgPaddingStart: Int get() = readView.curPage.imgBgPaddingStart
    override val pageFactory: TextPageFactory get() = readView.pageFactory
    override val pageDelegate: PageDelegate? get() = readView.pageDelegate
    override val isScroll: Boolean get() = readView.isScroll
    override fun onReadScroll(offset: Int) { readView.curPage.scroll(offset) }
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

    /** PageView 书签指示器位置刷新（精简层无需实现）。 */
    fun upBookmarkIndicator() {}
}
