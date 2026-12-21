package io.legado.app.data.entities

/** legado BookChapter 精简兼容层。 */
data class BookChapter(
    var url: String = "",
    var title: String = "",
    var index: Int = 0,
    var bookUrl: String = "",
    var isVip: Boolean = false,
    var isPay: Boolean = false,
    var isVolume: Boolean = false,
    var wordCount: String? = null,
    var tag: String = "",
    var type: Int = 0,
    var layoutTitleLength: Int = 0,
    var isTransient: Boolean = false,
    var imgUrl: String? = null,
) {
    val durChapterTitle: String get() = title
}

/** 排版引擎用到的章节扩展属性（原版定义在 BookChapter 内）。 */
val BookChapter.isVolumeChapter: Boolean get() = isVolume
