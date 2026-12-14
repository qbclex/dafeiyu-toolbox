package com.dafeiyu.toolsapp.feature.tools.generate.stereogram

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.sqrt

/**
 * 隐藏立体图 —— `bl6`/`hv`/`u88`：平行视法随机点立体图，内置几何深度模板。
 * 不从照片推断深度；深度图预览越亮越靠前。
 */
object StereogramKit {
    enum class Shape(val label: String) {
        HEART("爱心"),
        SPHERE("球面"),
        STEPS("同心台阶"),
    }

    const val TITLE = "隐藏立体图"
    const val SHAPE = "隐藏形状"
    const val SPACING = "重复间距"
    const val PARALLAX = "视差强度"
    const val CHECK_DEPTH = "检查深度图"
    const val DEPTH_NOTE = "深度图检查：越亮的位置越靠前。当前导出也将是深度图。"
    const val GUIDE = "让视线轻轻越过图片，尝试融合重复纹理。建议导出后按原尺寸查看；并非每个人都能看见。眼睛不适或疲劳时立即停止，休息后再试。"
    const val NOTE = "平行视法随机点立体图 · "
    const val NO_PATTERN = " · 没有叠加可见图案"
    const val EXPORT = "导出 PNG"

    fun render(width: Int, height: Int, shape: Shape, spacing: Int, parallax: Float, seed: Long, showDepth: Boolean): GenImage {
        val w = width.coerceIn(320, 1600)
        val h = height.coerceIn(240, 1200)
        val depth = depthMap(w, h, shape)
        if (showDepth) {
            val pixels = IntArray(w * h) { i ->
                val v = (depth[i] * 255f).toInt().coerceIn(0, 255)
                GenPixels.argb(v, v, v)
            }
            return GenImage(w, h, pixels)
        }
        return stereogram(w, h, depth, spacing, parallax, seed)
    }

    fun depthMap(width: Int, height: Int, shape: Shape): FloatArray {
        val out = FloatArray(width * height)
        val cx = (width - 1) / 2f
        val cy = (height - 1) / 2f
        val scale = minOf(width, height) * 0.42f
        for (y in 0 until height) {
            for (x in 0 until width) {
                val nx = (x - cx) / scale
                val ny = (cy - y) / scale
                val v = when (shape) {
                    Shape.SPHERE -> {
                        val r2 = nx * nx + ny * ny
                        if (r2 <= 0.72f * 0.72f) sqrt(1f - r2 / 0.72f).coerceIn(0f, 1f) else 0f
                    }
                    Shape.STEPS -> {
                        val r = sqrt(nx * nx + ny * ny)
                        if (r > 0.78f) 0f else {
                            val band = (r / 0.78f * 4f).toInt()
                            (1f - band / 4f) * 0.9f
                        }
                    }
                    Shape.HEART -> {
                        val a = nx / 0.9f
                        val b = ny / 0.9f
                        val heart = (a * a + b * b - 0.62f)
                        val inside = heart * heart * heart - a * a * b * b * b <= 0f
                        if (inside) 0.35f + 0.6f * (1f - (a * a + b * b).coerceIn(0f, 1f)) else 0f
                    }
                }
                out[y * width + x] = v
            }
        }
        return out
    }

    private fun stereogram(width: Int, height: Int, depth: FloatArray, spacing: Int, parallax: Float, seed: Long): GenImage {
        val gap = spacing.coerceIn(32, 160)
        val strength = (parallax.coerceIn(0.1f, 1f) * gap * 0.5f)
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val rowBase = y * width
            for (x in 0 until width) {
                val color = if (x < gap) dot(x, y, seed)
                else {
                    val shift = (depth[rowBase + x] * strength).toInt()
                    val src = x - gap + shift
                    if (src < 0) dot(x, y, seed) else pixels[rowBase + src]
                }
                pixels[rowBase + x] = color
            }
        }
        return GenImage(width, height, pixels)
    }

    private fun dot(x: Int, y: Int, seed: Long): Int {
        val n = GenPixels.noise2(x, y, seed)
        return GenPixels.hsl(190f + n * 80f, 0.45f, 0.42f + GenPixels.noise2(x, y, seed + 11) * 0.25f)
    }
}
