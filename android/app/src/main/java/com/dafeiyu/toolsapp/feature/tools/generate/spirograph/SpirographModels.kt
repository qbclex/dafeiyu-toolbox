package com.dafeiyu.toolsapp.feature.tools.generate.spirograph

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.cos
import kotlin.math.sin

/**
 * 万花尺 —— `jm2`：内轮沿外轮内侧滚动的闭合内旋轮线。
 * 笔位超过 100% 会伸出内轮；最多 12,000 个采样点。成品名「大肥鱼万花尺」。
 */
object SpirographKit {
    data class Style(val name: String, val colors: List<Int>)

    const val TITLE = "万花尺"
    const val RATIO = "外轮 : 内轮"
    const val PEN = "笔位（内轮半径）"
    const val THICKNESS = "线条粗细"
    const val STYLE = "线条配色"
    const val CANVAS = "画布"
    const val DARK = "深色"
    const val LIGHT = "浅色"
    const val EXPORT = "导出 PNG（大肥鱼万花尺）"
    const val NOTE = "内轮沿外轮内侧滚动，笔尖描出闭合内旋轮线。笔位超过 100% 时会伸出内轮；种子改变转角和配色起点。最多 12,000 个采样点。"
    const val MAX_SAMPLES = 12000

    val styles: List<Style> = listOf(
        Style("潮汐", listOf(0xFF2EE6D6.toInt(), 0xFF4C8DFF.toInt(), 0xFF9D6BFF.toInt())),
        Style("焰火", listOf(0xFFFFD23F.toInt(), 0xFFFF7A45.toInt(), 0xFFFF3D6E.toInt())),
        Style("紫藤", listOf(0xFFE3C6FF.toInt(), 0xFFA874E8.toInt(), 0xFF6E3FBF.toInt())),
    )

    fun render(
        outer: Int,
        inner: Int,
        pen: Float,
        thickness: Float,
        style: Style,
        dark: Boolean,
        size: Int = 768,
    ): GenImage {
        val dim = size.coerceIn(256, 1536)
        val bg = if (dark) 0xFF0B0B12.toInt() else 0xFFF6F1E7.toInt()
        val pixels = IntArray(dim * dim) { bg }
        val big = outer.coerceIn(3, 16)
        val small = inner.coerceIn(1, 12).coerceAtMost(big - 1).coerceAtLeast(1)
        val g = gcd(big, small)
        val turns = small / g
        val radius = dim * 0.30f
        val r = radius * small / big
        val d = r * pen.coerceIn(0.2f, 1.4f)
        val cx = dim / 2f
        val cy = dim / 2f
        val total = MAX_SAMPLES.coerceAtMost(600 + turns * 900)
        val width = thickness.coerceIn(1f, 6f)
        var prevX = Float.NaN
        var prevY = Float.NaN
        for (i in 0..total) {
            val t = (i.toFloat() / total) * turns * 2 * Math.PI.toFloat()
            val x = cx + (radius - r) * cos(t) + d * cos((radius - r) / r * t)
            val y = cy + (radius - r) * sin(t) - d * sin((radius - r) / r * t)
            val color = GenPixels.ramp(style.colors, i.toFloat() / total)
            if (!prevX.isNaN()) drawSegment(pixels, dim, prevX, prevY, x, y, color, width)
            prevX = x
            prevY = y
        }
        return GenImage(dim, dim, pixels)
    }

    private fun drawSegment(pixels: IntArray, dim: Int, x0: Float, y0: Float, x1: Float, y1: Float, color: Int, width: Float) {
        val steps = (kotlin.math.abs(x1 - x0) + kotlin.math.abs(y1 - y0)).toInt().coerceAtLeast(1)
        val half = width / 2f
        val r = kotlin.math.ceil(half).toInt()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val px = (x0 + (x1 - x0) * t).toInt()
            val py = (y0 + (y1 - y0) * t).toInt()
            for (dy in -r..r) {
                for (dx in -r..r) {
                    if (dx * dx + dy * dy > half * half) continue
                    val x = px + dx
                    val y = py + dy
                    if (x in 0 until dim && y in 0 until dim) pixels[y * dim + x] = color
                }
            }
        }
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = a
        var y = b
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x.coerceAtLeast(1)
    }
}
