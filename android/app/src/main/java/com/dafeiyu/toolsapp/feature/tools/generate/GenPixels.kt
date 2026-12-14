package com.dafeiyu.toolsapp.feature.tools.generate

import kotlin.math.roundToInt

/** 组 H 共用：像素画布、颜色运算与确定性随机。所有生成器输入种子即可复现。 */
object GenPixels {
    data class GenImage(val width: Int, val height: Int, val pixels: IntArray)

    fun argb(r: Int, g: Int, b: Int, a: Int = 255): Int =
        (a shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    fun red(c: Int): Int = (c ushr 16) and 0xFF
    fun green(c: Int): Int = (c ushr 8) and 0xFF
    fun blue(c: Int): Int = c and 0xFF
    fun alpha(c: Int): Int = (c ushr 24) and 0xFF

    fun mix(c1: Int, c2: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return argb(
            (red(c1) + (red(c2) - red(c1)) * k).roundToInt(),
            (green(c1) + (green(c2) - green(c1)) * k).roundToInt(),
            (blue(c1) + (blue(c2) - blue(c1)) * k).roundToInt(),
            (alpha(c1) + (alpha(c2) - alpha(c1)) * k).roundToInt(),
        )
    }

    /** 多色渐变取样，t 0..1。 */
    fun ramp(colors: List<Int>, t: Float): Int {
        if (colors.isEmpty()) return 0xFF000000.toInt()
        if (colors.size == 1) return colors[0]
        val pos = t.coerceIn(0f, 1f) * (colors.size - 1)
        val i = pos.toInt().coerceAtMost(colors.size - 2)
        return mix(colors[i], colors[i + 1], pos - i)
    }

    fun hsl(h: Float, s: Float, l: Float, a: Int = 255): Int {
        val hh = ((h % 360f) + 360f) % 360f
        val ss = s.coerceIn(0f, 1f)
        val ll = l.coerceIn(0f, 1f)
        val c = (1f - kotlin.math.abs(2f * ll - 1f)) * ss
        val x = c * (1f - kotlin.math.abs((hh / 60f) % 2f - 1f))
        val m = ll - c / 2f
        val (r, g, b) = when {
            hh < 60f -> Triple(c, x, 0f)
            hh < 120f -> Triple(x, c, 0f)
            hh < 180f -> Triple(0f, c, x)
            hh < 240f -> Triple(0f, x, c)
            hh < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return argb(((r + m) * 255f).roundToInt(), ((g + m) * 255f).roundToInt(), ((b + m) * 255f).roundToInt(), a)
    }

    fun hashSeed(text: String): Long {
        var h = -3750763034362895579L
        for (ch in text) {
            h = h xor ch.code.toLong()
            h *= 1099511628211L
        }
        return h
    }

    fun image(width: Int, height: Int, init: (x: Int, y: Int) -> Int): GenImage {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        return GenImage(w, h, IntArray(w * h) { i -> init(i % w, i / w) })
    }

    fun fill(width: Int, height: Int, color: Int): GenImage = GenImage(width, height, IntArray(width * height) { color })

    fun noise2(x: Int, y: Int, seed: Long): Float {
        var h = seed xor (x * 374761393L) xor (y * 668265263L)
        h = (h xor (h ushr 13)) * 1274126177L
        h = h xor (h ushr 16)
        return ((h and 0xFFFF).toFloat() / 65535f)
    }

    fun smoothNoise(x: Float, y: Float, seed: Long): Float {
        val x0 = kotlin.math.floor(x).toInt()
        val y0 = kotlin.math.floor(y).toInt()
        val fx = x - x0
        val fy = y - y0
        val sx = fx * fx * (3 - 2 * fx)
        val sy = fy * fy * (3 - 2 * fy)
        val n00 = noise2(x0, y0, seed)
        val n10 = noise2(x0 + 1, y0, seed)
        val n01 = noise2(x0, y0 + 1, seed)
        val n11 = noise2(x0 + 1, y0 + 1, seed)
        val top = n00 + (n10 - n00) * sx
        val bottom = n01 + (n11 - n01) * sx
        return top + (bottom - top) * sy
    }

    fun fbm(x: Float, y: Float, seed: Long, octaves: Int = 4): Float {
        var sum = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        repeat(octaves) {
            sum += smoothNoise(x * freq, y * freq, seed + it * 131L) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2f
        }
        return if (norm == 0f) 0f else sum / norm
    }
}
