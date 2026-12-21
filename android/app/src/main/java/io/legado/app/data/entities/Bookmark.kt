package io.legado.app.data.entities

/** legado Bookmark 精简兼容层：去掉 Room / Parcelize 注解，保留数据字段。 */
data class Bookmark(
    val time: Long = System.currentTimeMillis(),
    val bookName: String = "",
    val bookAuthor: String = "",
    var chapterIndex: Int = 0,
    var chapterPos: Int = 0,
    var chapterName: String = "",
    var bookText: String = "",
    var content: String = ""
)
