package io.legado.app.model

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter

fun BookChapter.isForBook(book: Book): Boolean =
    bookUrl.isEmpty() || bookUrl == book.bookUrl
