package io.legado.app.help.book

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter

/** legado BookContent 精简兼容层。 */
data class BookContent(
    val textList: List<String> = emptyList(),
    val sameTitleRemoved: Boolean = false,
    val effectiveReplaceRules: List<io.legado.app.data.entities.ReplaceRule>? = null,
) {
    override fun toString(): String = textList.joinToString("\n")
    val title: String get() = textList.firstOrNull() ?: ""
}

val Book.isImage: Boolean get() = type == 1
val Book.isOnLineTxt: Boolean get() = !isLocal && !isImage
val Book.isPdf: Boolean get() = type == 2
val Book.isLocal: Boolean get() = bookUrl.startsWith("file:") || bookUrl.startsWith("/")
fun Book.getImageStyle(): String = ""
fun Book.getBookSource(): Nothing? = null

fun BookChapter.isForBook(book: Book): Boolean =
    bookUrl.isEmpty() || bookUrl == book.bookUrl
