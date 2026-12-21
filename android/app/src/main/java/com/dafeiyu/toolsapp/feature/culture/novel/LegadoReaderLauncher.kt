package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Context
import android.content.Intent
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.model.ReadBook
import io.legado.app.model.ReaderBridge
import io.legado.app.ui.book.read.ReadBookActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 把工具箱小说工具的数据桥接到 legado 原版阅读引擎，并启动工具箱内的阅读 Activity。
 * 阅读引擎依旧是工具箱的一个工具，不是独立 App。
 */
object LegadoReaderLauncher {

    suspend fun open(
        context: Context,
        hit: NovelKit.Hit,
        chapters: List<NovelKit.Chapter>,
        startIndex: Int,
        onProgress: (chapterIndex: Int) -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        val safe = startIndex.coerceIn(0, chapters.lastIndex.coerceAtLeast(0))

        val book = Book(
            bookUrl = hit.url,
            name = hit.title,
            author = hit.author,
            kind = hit.kind,
            coverUrl = hit.cover,
            intro = hit.desc,
            origin = hit.source,
            originName = hit.source,
            source = hit.sourceKey,
            latestChapterTitle = hit.lastChapter,
            durChapterIndex = safe,
            durChapterTitle = chapters.getOrNull(safe)?.title.orEmpty(),
        )
        val bookChapters = chapters.mapIndexed { i, c ->
            BookChapter(
                url = c.url,
                title = c.title,
                index = i,
                bookUrl = hit.url,
            )
        }

        ReadBook.book = book
        ReadBook.bookSource = BookSource(
            bookSourceUrl = hit.sourceKey,
            bookSourceName = hit.source,
        )
        ReadBook.durChapterIndex = safe
        ReadBook.durPageIndex = 0
        ReadBook.durChapterPos = 0

        ReaderBridge.source = object : ReaderBridge.Source {
            override fun book(): Book = book
            override fun chapters(): List<BookChapter> = bookChapters
            override fun content(index: Int): String =
                chapters.getOrNull(index)?.let { NovelKit.content(context, hit, it) }.orEmpty()
            override fun onChapterChanged(index: Int) {
                onProgress(index)
            }
        }

        withContext(Dispatchers.Main) {
            context.startActivity(Intent(context, ReadBookActivity::class.java))
        }
    }
}
