package io.legado.app.model

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter

/**
 * 工具箱小说工具 → legado 原版阅读引擎的数据桥。
 *
 * 工具箱在启动 [io.legado.app.ui.book.read.ReadBookActivity] 前设置 [source]；
 * 引擎通过它按章节索引取正文、在翻章时得到通知。这样原版排版引擎无需了解工具箱的书源系统。
 */
object ReaderBridge {
    /** 可切换的其他书源。 */
    data class SourceOption(val id: String, val name: String, val note: String = "")

    interface Source {
        /** 当前阅读的书（引擎 Book 实体）。 */
        fun book(): Book
        /** 全量章节目录。 */
        fun chapters(): List<BookChapter>
        /** 取指定章节正文（同步，工具箱内部已有缓存）。 */
        fun content(index: Int): String
        /** 引擎翻章回调，工具箱可在此保存阅读进度。 */
        fun onChapterChanged(index: Int) {}
        /** 阅读页退出回调。 */
        fun onClosed() {}
        /** 同一本书的其他书源（默认无）；force 为 true 时忽略缓存重新搜索。 */
        suspend fun sourceOptions(force: Boolean = false): List<SourceOption> = emptyList()
        /** 切换到指定书源并重新拉取目录，成功返回 true。 */
        suspend fun switchSource(id: String): Boolean = false
    }

    @Volatile
    var source: Source? = null

    /** 正文按 url 归一后的章节列表，供引擎按 index 访问。 */
    val chapterList: List<BookChapter>
        get() = source?.chapters().orEmpty()
}
