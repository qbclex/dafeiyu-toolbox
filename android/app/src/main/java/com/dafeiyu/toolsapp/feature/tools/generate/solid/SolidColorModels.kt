package com.dafeiyu.toolsapp.feature.tools.generate.solid

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage

/** 纯色图制作 —— `r6b`：14 个命名色，尺寸 1~8192。 */
object SolidColorKit {
    data class Named(val label: String, val color: Int)

    const val TITLE = "纯色图制作"
    const val WIDTH = "宽度"
    const val HEIGHT = "高度"
    const val RANGE = "尺寸必须在 1~8192 之间"
    const val EXPORT = "导出 PNG"

    val colors: List<Named> = listOf(
        Named("白色", 0xFFFFFFFF.toInt()),
        Named("黑色", 0xFF000000.toInt()),
        Named("红色", 0xFFF44336.toInt()),
        Named("橙色", 0xFFFF9800.toInt()),
        Named("黄色", 0xFFFFEB3B.toInt()),
        Named("绿色", 0xFF4CAF50.toInt()),
        Named("蓝色", 0xFF2196F3.toInt()),
        Named("靛蓝", 0xFF3F51B5.toInt()),
        Named("紫色", 0xFF9C27B0.toInt()),
        Named("粉色", 0xFFF48FB1.toInt()),
        Named("青色", 0xFF00BCD4.toInt()),
        Named("棕色", 0xFF795548.toInt()),
        Named("蓝灰", 0xFF607D8B.toInt()),
        Named("灰色", 0xFF9E9E9E.toInt()),
    )

    fun render(color: Int, width: Int, height: Int): GenImage? {
        if (width !in 1..8192 || height !in 1..8192) return null
        return GenPixels.fill(width, height, color)
    }

    fun hex(color: Int): String = String.format("#%06X", color and 0xFFFFFF)

    fun parseSize(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..8192 }
}
