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
        search: NovelKit.SearchResult? = null,
        onProgress: (chapterIndex: Int) -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        val safe = startIndex.coerceIn(0, chapters.lastIndex.coerceAtLeast(0))
        val appContext = context.applicationContext

        fun buildBook(h: NovelKit.Hit, list: List<NovelKit.Chapter>, index: Int): Book = Book(
            bookUrl = h.url,
            name = h.title,
            author = h.author,
            kind = h.kind,
            coverUrl = h.cover,
            intro = h.desc,
            origin = h.source,
            originName = h.source,
            source = h.sourceKey,
            latestChapterTitle = h.lastChapter,
            durChapterIndex = index,
            durChapterTitle = list.getOrNull(index)?.title.orEmpty(),
        )

        fun buildChapters(h: NovelKit.Hit, list: List<NovelKit.Chapter>): List<BookChapter> =
            list.mapIndexed { i, c ->
                BookChapter(
                    url = c.url,
                    title = c.title,
                    index = i,
                    bookUrl = h.url,
                )
            }

        // 非小说类搜索结果（图片/视频/百科等）不作为换源候选
        val junkSource = Regex("图片|视频|漫画|音乐|百科|知道|贴吧|文库|下载|游戏|微博|豆瓣|知乎")
        val initialVariants = ((search?.outcomes.orEmpty().flatMap { it.hits }) + search?.hits.orEmpty())
            .filter {
                NovelKit.sameBook(it, hit) &&
                    !junkSource.containsMatchIn(it.source) &&
                    (it.url != hit.url || it.sourceKey != hit.sourceKey)
            }
            .distinctBy { it.sourceKey + "\u0000" + it.url }
            .take(40)

        var currentHit = hit
        var currentChapters = chapters
        var currentBook = buildBook(hit, chapters, safe)
        var currentBookChapters = buildChapters(hit, chapters)
        var extraVariants: List<NovelKit.Hit> = emptyList()
        var fallbackSearched = false

        ReadBook.book = currentBook
        ReadBook.bookSource = BookSource(
            bookSourceUrl = hit.sourceKey,
            bookSourceName = hit.source,
        )
        ReadBook.durChapterIndex = safe
        ReadBook.durPageIndex = 0
        ReadBook.durChapterPos = 0

        ReaderBridge.source = object : ReaderBridge.Source {
            override fun book(): Book = currentBook
            override fun chapters(): List<BookChapter> = currentBookChapters
            override fun content(index: Int): String =
                currentChapters.getOrNull(index)?.let { NovelKit.content(appContext, currentHit, it) }.orEmpty()
            override fun onChapterChanged(index: Int) {
                onProgress(index)
            }

            override suspend fun sourceOptions(force: Boolean): List<ReaderBridge.SourceOption> {
                val poolIsEmpty = initialVariants.isEmpty() && extraVariants.isEmpty()
                if (poolIsEmpty || force) {
                    if (force) fallbackSearched = false
                    if (!fallbackSearched) {
                        fallbackSearched = true
                        val raw = NovelKit.searchHitsTimed(currentHit.title, appContext, 12_000L)
                        if (raw.isNotEmpty()) {
                            extraVariants = raw
                                .filter {
                                    NovelKit.sameBook(it, currentHit) &&
                                        !junkSource.containsMatchIn(it.source) &&
                                        (it.url != currentHit.url || it.sourceKey != currentHit.sourceKey)
                                }
                                .distinctBy { it.sourceKey + "\u0000" + it.url }
                                .take(40)
                        }
                    }
                }
                return (listOf(hit) + initialVariants + extraVariants)
                    .filter {
                        !junkSource.containsMatchIn(it.source) &&
                            (it.url != currentHit.url || it.sourceKey != currentHit.sourceKey)
                    }
                    .distinctBy { it.sourceKey + "\u0000" + it.url }
                    .map { h ->
                        ReaderBridge.SourceOption(
                            id = h.sourceKey + "\u0000" + h.url,
                            name = h.source,
                            note = h.author.ifBlank { h.lastChapter },
                        )
                    }
            }

            override suspend fun switchSource(id: String): Boolean {
                val target = (listOf(hit) + initialVariants + extraVariants)
                    .firstOrNull { it.sourceKey + "\u0000" + it.url == id }
                    ?: return false
                val newChapters = withContext(Dispatchers.IO) {
                    runCatching { NovelKit.chapters(target, appContext) }.getOrDefault(emptyList())
                }
                if (newChapters.isEmpty()) return false
                currentHit = target
                currentChapters = newChapters
                currentBook = buildBook(target, newChapters, 0)
                currentBookChapters = buildChapters(target, newChapters)
                return true
            }
        }

        withContext(Dispatchers.Main) {
            context.startActivity(Intent(context, ReadBookActivity::class.java))
        }
    }
}
