package com.dafeiyu.toolsapp.feature.tools.generate.sticker

/** 原创贴纸 —— `bl6`/`bk2`：文字描边贴纸，最长边锁定 512px 透明 PNG。 */
object StickerKit {
    const val TITLE = "原创贴纸"
    const val TEXT = "贴纸文字"
    const val OUTLINE = "描边宽度"
    const val PILL = "圆角底板"
    const val NOTE = "规格：最长边锁定 512px PNG 贴纸"
    const val EMPTY = "输入文字后显示预览"
    const val EXPORT = "导出透明 PNG"

    val colors: List<Pair<String, Int>> = listOf(
        "奶白" to 0xFFFFF6E8.toInt(),
        "珊瑚" to 0xFFFF6B6B.toInt(),
        "柠檬" to 0xFFFFD93D.toInt(),
        "薄荷" to 0xFF4ECDC4.toInt(),
        "天蓝" to 0xFF5AA9E6.toInt(),
        "藤紫" to 0xFF9B7EDE.toInt(),
    )

    fun clampOutline(value: Float): Float = value.coerceIn(0f, 16f)

    fun fitTextSize(text: String, measure: (Float) -> Float, maxWidth: Float, start: Float = 150f): Float {
        if (text.isBlank()) return start
        var size = start
        while (size > 24f && measure(size) > maxWidth) size -= 4f
        return size
    }
}
