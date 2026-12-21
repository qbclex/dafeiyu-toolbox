package io.legado.app.data

/** legado appDb 精简兼容层。 */
object appDb {
    val bookChapterDao = BookChapterDao()
    class BookChapterDao {
        fun upWordCount(bookUrl: String, chapterUrl: String, wordCount: String) {}
    }
}
