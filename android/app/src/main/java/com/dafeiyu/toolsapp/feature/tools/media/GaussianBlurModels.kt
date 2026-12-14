package com.dafeiyu.toolsapp.feature.tools.media

/**
 * 高斯模糊 —— `rv9` 屏；算法在 `gj1`（共享 holder）。
 * 用三次盒式模糊近似高斯核（可分离、O(n)），半径即 UI 滑块值（推断实现，效果等价）。
 */
object GaussianBlurKit {
    const val TITLE = "高斯模糊"
    const val RADIUS = "模糊半径"
    const val EMPTY = "请选择一张图片"
    const val APPLY = "应用"
    const val NOTE = "半径越大越模糊；三次盒式模糊近似高斯分布，边缘保留原像素。"
    const val MAX_RADIUS = 25

    fun blur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        if (width <= 0 || height <= 0 || radius <= 0) return pixels.copyOf()
        val r = radius.coerceIn(1, MAX_RADIUS)
        var current = pixels.copyOf()
        repeat(3) {
            current = boxBlur(current, width, height, r)
        }
        return current
    }

    private fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val horizontal = IntArray(pixels.size)
        val window = radius * 2 + 1
        for (y in 0 until height) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (dx in -radius..radius) {
                val x = dx.coerceIn(0, width - 1)
                val c = pixels[y * width + x]
                a += (c ushr 24) and 0xFF
                r += (c ushr 16) and 0xFF
                g += (c ushr 8) and 0xFF
                b += c and 0xFF
            }
            for (x in 0 until width) {
                horizontal[y * width + x] = ((a / window) shl 24) or ((r / window) shl 16) or
                    ((g / window) shl 8) or (b / window)
                val outX = (x - radius).coerceIn(0, width - 1)
                val inX = (x + radius + 1).coerceIn(0, width - 1)
                val out = pixels[y * width + outX]
                val inc = pixels[y * width + inX]
                a += ((inc ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
                r += ((inc ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
                g += ((inc ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
                b += (inc and 0xFF) - (out and 0xFF)
            }
        }
        val vertical = IntArray(pixels.size)
        for (x in 0 until width) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (dy in -radius..radius) {
                val y = dy.coerceIn(0, height - 1)
                val c = horizontal[y * width + x]
                a += (c ushr 24) and 0xFF
                r += (c ushr 16) and 0xFF
                g += (c ushr 8) and 0xFF
                b += c and 0xFF
            }
            for (y in 0 until height) {
                vertical[y * width + x] = ((a / window) shl 24) or ((r / window) shl 16) or
                    ((g / window) shl 8) or (b / window)
                val outY = (y - radius).coerceIn(0, height - 1)
                val inY = (y + radius + 1).coerceIn(0, height - 1)
                val out = horizontal[outY * width + x]
                val inc = horizontal[inY * width + x]
                a += ((inc ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
                r += ((inc ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
                g += ((inc ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
                b += (inc and 0xFF) - (out and 0xFF)
            }
        }
        return vertical
    }
}
