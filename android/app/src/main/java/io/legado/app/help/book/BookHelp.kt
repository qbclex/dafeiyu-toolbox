package io.legado.app.help.book

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter

/** legado BookHelp 精简兼容层。 */
object BookHelp {
    fun saveImages(bookSource: Any?, book: Book, chapter: BookChapter, content: String) {
        // 精简层：图片保存交由上层处理
    }

    fun getContent(book: Book, chapter: BookChapter): String? = null
}
