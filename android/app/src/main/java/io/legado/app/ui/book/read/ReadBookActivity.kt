package io.legado.app.ui.book.read

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookHighlight
import io.legado.app.data.entities.BookProgress
import io.legado.app.help.book.BookContent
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
 */
class ReadBookActivity : AppCompatActivity(),
    ReadView.CallBack,
    ContentTextView.CallBack {

    lateinit var readView: ReadView
        private set

    /** PageView 判断多窗口时隐藏状态栏占位。 */
    val isInMultiWindow: Boolean
        get() = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) isInMultiWindowMode else false

    override var isSelectingSearchResult: Boolean = false

    private var loading = false
    /** 当前居中章节的绝对索引（工具箱目录下标）。 */
    private var absoluteIndex = 0
    /** 当前窗口内各 TextChapter 对应的绝对索引，与 ReadBook.chapters 顺序一致。 */
    private val windowAbs = mutableListOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(com.dafeiyu.toolsapp.R.layout.view_read_root)
        readView = findViewById(com.dafeiyu.toolsapp.R.id.read_view)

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

        // 视图尺寸就绪后再排版（ChapterProvider 依赖 viewWidth/viewHeight）
        readView.post { loadCurrent(absoluteIndex, reset = true) }
    }

    /** 按当前绝对 index 构造 ±1 章 TextChapter，喂给引擎并刷新页面。 */
    private fun loadCurrent(index: Int, reset: Boolean) {
        val bridge = ReaderBridge.source ?: return
        val chapters = bridge.chapters()
        if (chapters.isEmpty()) return
        val safe = index.coerceIn(0, chapters.lastIndex)
        if (loading) return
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
                loading = false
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

    override fun onDestroy() {
        super.onDestroy()
        runCatching { readView.onDestroy() }
        ReadBook.onChapterChange = null
        ReaderBridge.source?.onClosed()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            finish()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    /** 设置变化后：刷新样式并重新排版当前窗口。 */
    private fun applySettings() {
        ChapterProvider.upStyle()
        ReadBook.book?.let { readView.upStyle() }
        loadCurrent(absoluteIndex, reset = false)
    }

    /** 目录面板：列出全部章节，点击跳转。 */
    private fun showChapterList() {
        val bridge = ReaderBridge.source ?: return
        val chapters = bridge.chapters()
        if (chapters.isEmpty()) return
        val names = chapters.mapIndexed { i, c -> "${if (i == absoluteIndex) "● " else ""}${c.title}" }
            .toTypedArray()
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("目录（${chapters.size}章）")
            .setItems(names) { _, which ->
                if (which != absoluteIndex) {
                    absoluteIndex = which
                    bridge.onChapterChanged(which)
                    loadCurrent(which, reset = true)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // ---- ReadView.CallBack ----
    override val isInitFinish: Boolean get() = true
    override fun showActionMenu() {
        ReaderSettingsPanel.show(this) { applySettings() }
    }
    override fun screenOffTimerStart() {}
    override fun showTextActionMenu() {}
    override fun autoPageStop() {}
    override fun openChapterList() { showChapterList() }
    override fun addBookmark() {}
    override fun toggleBookmark() {}
    override fun changeReplaceRuleState() {}
    override fun setReplacePreview(enabled: Boolean) {}
    override fun openSearchActivity(searchWord: String?) {}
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
