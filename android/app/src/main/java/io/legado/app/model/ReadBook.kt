package io.legado.app.model

import io.legado.app.constant.PageAnim
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.help.HighlightAnchor
import io.legado.app.help.HighlightGeometry
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.ui.book.read.page.entities.TextChapter

/**
 * legado ReadBook 精简兼容层：只保留排版引擎需要的状态与导航。
 * 工具箱通过 [setBook]/[setChapters] 喂入数据，通过 [onChapterChange] 回调加载新章节。
 */
object ReadBook {
    var book: Book? = null
    var bookSource: BookSource? = null

    /** 已排版的章节列表，由工具箱按当前章节 ±1 填充。 */
    private val chapters = mutableListOf<TextChapter>()
    fun setChapters(list: List<TextChapter>) {
        chapters.clear()
        chapters.addAll(list)
    }

    var durChapterIndex: Int = 0
    var durChapterPos: Int = 0
    var durPageIndex: Int = 0
    var msg: String? = null
    val isLayoutAvailable: Boolean get() = chapters.isNotEmpty()
    val isScroll: Boolean get() = pageAnim() == PageAnim.scrollPageAnim
    val simulatedChapterSize: Int get() = chapters.size

    /** 章节切换回调：参数为目标章节索引。工具箱在此加载并 setChapters。 */
    var onChapterChange: ((index: Int) -> Unit)? = null

    fun pageAnim(): Int = ReadBookConfig.pageAnim

    fun setPageIndex(index: Int) { durPageIndex = index }

    val curTextChapter: TextChapter?
        get() = chapters.getOrNull(durChapterIndex)
    val nextTextChapter: TextChapter?
        get() = chapters.getOrNull(durChapterIndex + 1)
    val prevTextChapter: TextChapter?
        get() = chapters.getOrNull(durChapterIndex - 1)

    fun textChapter(offset: Int): TextChapter? = chapters.getOrNull(durChapterIndex + offset)

    fun moveToNextPage() {
        val cur = curTextChapter ?: return
        if (durPageIndex < cur.pageSize - 1) durPageIndex++
        else return
    }

    fun moveToNextChapter(upContent: Boolean = true, toLast: Boolean = false) {
        val target = durChapterIndex + 1
        if (target in chapters.indices) {
            durChapterIndex = target
            durPageIndex = if (toLast) (curTextChapter?.pageSize ?: 1) - 1 else 0
            durChapterPos = 0
            onChapterChange?.invoke(target)
        } else if (toLast && chapters.isNotEmpty()) {
            durPageIndex = (curTextChapter?.pageSize ?: 1) - 1
        }
    }

    suspend fun moveToNextChapterAwait(upContent: Boolean = true): Boolean {
        val target = durChapterIndex + 1
        if (target in chapters.indices) {
            durChapterIndex = target
            durPageIndex = 0
            onChapterChange?.invoke(target)
            return true
        }
        return false
    }

    fun moveToPrevChapter(upContent: Boolean = true, upContentInPlace: Boolean = false, toLast: Boolean = false) {
        val target = durChapterIndex - 1
        if (target in chapters.indices) {
            durChapterIndex = target
            durPageIndex = if (upContentInPlace || toLast) (curTextChapter?.pageSize ?: 1) - 1 else 0
            durChapterPos = 0
            onChapterChange?.invoke(target)
        }
    }

    fun preserveCurrentPositionForRefresh() { /* 精简层无需实现 */ }

    fun readAloud(startPos: Int = 0, rewindToSentenceStart: Boolean = false) { /* 朗读不在移植范围 */ }

    fun syncProgress(
        onProgress: ((io.legado.app.data.entities.BookProgress) -> Unit)? = null,
        onError: (() -> Unit)? = null,
        onSuccess: (() -> Unit)? = null,
    ) {
        book?.let { onProgress?.invoke(io.legado.app.data.entities.BookProgress(it)) }
        onSuccess?.invoke()
    }

    // ---- 高亮 / 替换预览：精简层返回空 ----
    fun anchoredHighlightsOfChapter(
        chapter: TextChapter,
        layoutTitleLength: Int,
    ): List<Pair<io.legado.app.data.entities.BookHighlight, io.legado.app.help.HighlightAnchor.Anchor>> = emptyList()

    fun highlightRangesOfChapter(chapter: TextChapter): List<io.legado.app.help.HighlightMatcher.Range> = emptyList()

    fun upHighlightSpacing(
        chapter: TextChapter,
        ranges: List<io.legado.app.help.HighlightMatcher.Range>,
    ): Boolean = true

    fun ruleMatchesOfChapter(chapter: TextChapter): List<io.legado.app.help.HighlightRuleMatcher.RuleMatch> = emptyList()

    fun isCurrentReplacePreview(preview: ReplacePreview?): Boolean = false

    data class ReplacePreview(
        val sourceChapter: TextChapter,
        val previewChapter: TextChapter,
        val sourcePosition: Int,
        val sourceProgressPosition: Int,
        val chapterPosition: Int,
        val bookUrl: String,
        val chapterIndex: Int,
    )
}

internal fun TextChapter.isForBook(book: io.legado.app.data.entities.Book?): Boolean {
    return book != null && chapter.bookUrl == book.bookUrl
}
