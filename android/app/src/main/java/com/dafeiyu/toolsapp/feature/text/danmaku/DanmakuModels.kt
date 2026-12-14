package com.dafeiyu.toolsapp.feature.text.danmaku

/** 滚动弹幕 —— `rr2`：颜色板与默认参数还原。 */
data class DanmakuConfig(
    val text: String = "",
    val speedDpPerSec: Float = 160f,
    val fontSizeSp: Float = 22f,
    val textColor: Long = DanmakuDefaults.COLORS[0],
    val background: Long = 0xFF000000,
    val rightToLeft: Boolean = true,
    val bold: Boolean = false,
)

object DanmakuDefaults {
    /** rr2.a 的调色板（ARGB -> 无符号 Long）。 */
    val COLORS: LongArray = longArrayOf(
        0xFFFFFFFF, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
        0xFFFF00FF, 0xFFFFA500, 0xFF8866AA, 0xFF000000,
    )

    const val MIN_SPEED = 40f
    const val MAX_SPEED = 400f
    const val MIN_FONT = 12f
    const val MAX_FONT = 72f
    const val PLACEHOLDER = "滚动跑马灯"

    /** 多行内容显示时按 4 个空格连接为连续滚动文本（rr2.a: "\n" -> "    "）。 */
    fun marqueeText(text: String): String =
        text.replace("\n", "    ").ifEmpty { PLACEHOLDER }

    fun sanitize(config: DanmakuConfig): DanmakuConfig = config.copy(
        speedDpPerSec = config.speedDpPerSec.coerceIn(MIN_SPEED, MAX_SPEED),
        fontSizeSp = config.fontSizeSp.coerceIn(MIN_FONT, MAX_FONT),
    )
}
