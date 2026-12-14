package com.dafeiyu.toolsapp.feature.tools.media

import kotlin.math.roundToInt

/**
 * 图像直方图 —— `hx9` 屏；相机级 5 通道波形、溢出斑马纹、主色卡。
 * 通道与溢出定义按功能描述实现：R/G/B/亮度/Alpha；亮度 ≥250 记高光溢出、≤5 记暗部溢出。
 */
object HistogramKit {
    enum class Channel(val label: String) { RED("R"), GREEN("G"), BLUE("B"), LUMA("亮度"), ALPHA("A") }

    data class Histogram(
        val red: IntArray,
        val green: IntArray,
        val blue: IntArray,
        val luma: IntArray,
        val alpha: IntArray,
        val highlightClipped: Int,
        val shadowClipped: Int,
        val dominant: List<DominantColor>,
    )

    data class DominantColor(val color: Int, val ratio: Float)

    const val TITLE = "图像直方图"
    const val HIGHLIGHT = "高光溢出"
    const val SHADOW = "暗部溢出"
    const val DOMINANT = "主色卡"
    const val EMPTY = "请选择一张图片"
    const val PIXEL_COUNT = "像素"
    const val OVERFLOW_NOTE = "亮度 ≥ 250 的像素记为高光溢出，≤ 5 记为暗部溢出。"

    fun compute(pixels: IntArray): Histogram {
        val red = IntArray(256)
        val green = IntArray(256)
        val blue = IntArray(256)
        val luma = IntArray(256)
        val alpha = IntArray(256)
        var highlight = 0
        var shadow = 0
        val buckets = HashMap<Int, Int>()
        for (c in pixels) {
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            red[r]++
            green[g]++
            blue[b]++
            alpha[a]++
            val y = (r * 0.299 + g * 0.587 + b * 0.114).roundToInt().coerceIn(0, 255)
            luma[y]++
            if (y >= 250) highlight++
            if (y <= 5) shadow++
            val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
            buckets[key] = (buckets[key] ?: 0) + 1
        }
        val total = pixels.size.coerceAtLeast(1)
        val dominant = buckets.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { (key, count) ->
                val r = ((key shr 8) and 0xF) * 17
                val g = ((key shr 4) and 0xF) * 17
                val b = (key and 0xF) * 17
                DominantColor((0xFF shl 24) or (r shl 16) or (g shl 8) or b, count.toFloat() / total)
            }
        return Histogram(red, green, blue, luma, alpha, highlight, shadow, dominant)
    }

    fun channel(histogram: Histogram, channel: Channel): IntArray = when (channel) {
        Channel.RED -> histogram.red
        Channel.GREEN -> histogram.green
        Channel.BLUE -> histogram.blue
        Channel.LUMA -> histogram.luma
        Channel.ALPHA -> histogram.alpha
    }

    fun peak(values: IntArray): Int = values.maxOrNull() ?: 0

    fun overflowRatio(count: Int, total: Int): Float = if (total <= 0) 0f else count.toFloat() / total

    fun ratioText(ratio: Float): String = String.format("%.2f%%", ratio * 100)
}
