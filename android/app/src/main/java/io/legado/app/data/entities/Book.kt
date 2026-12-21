package io.legado.app.data.entities

/** legado Book 精简兼容层：保留排版引擎访问的全部字段。 */
data class Book(
    var bookUrl: String = "",
    var origin: String = "",
    var name: String = "",
    var author: String = "",
    var kind: String = "",
    var coverUrl: String = "",
    var intro: String = "",
    var wordCount: Int = 0,
    var latestChapterTitle: String = "",
    var tocUrl: String = "",
    var originName: String = "",
    var source: String = "",
    var type: Int = 0,
    var customOrder: Int = 0,
    var durChapterIndex: Int = 0,
    var durChapterPos: Int = 0,
    var durChapterTitle: String = "",
    var durChapterTime: Long = 0,
    var readCount: Int = 0,
    var isCompleted: Boolean = false,
    var enabled: Boolean = true,
    var group: String = "",
    var ruleId: Int = 0,
    @JvmField var pageAnim: Int = 0,
) {
    @JvmName("getPageAnimValue")
    fun getPageAnim(): Int = pageAnim
    fun getImageStyle(): String = ""

    fun createBookMark(): Bookmark = Bookmark(
        bookName = name,
        bookAuthor = author,
    )

    companion object {
        const val imgStyleFull = "FULL"
        const val imgStyleText = "TEXT"
        const val imgStyleSingle = "SINGLE"
    }
}
