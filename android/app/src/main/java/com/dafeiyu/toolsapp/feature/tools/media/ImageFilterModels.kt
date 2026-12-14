package com.dafeiyu.toolsapp.feature.tools.media

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 滤镜与画质工具 —— 屏 `k62`/`t1`/`z34`（滤镜）、`vg5`/`tg5`（对比）。
 * 预设 id 来自 `o44`；对比模式来自 `p42`。像素运算保持纯 JVM，便于自测。
 */
object ImageFilterKit {
    data class Adjust(
        val exposure: Float = 0f,     // -1..1，对应 ±2 EV
        val contrast: Float = 0f,     // -1..1
        val saturation: Float = 0f,   // -1..1
        val temperature: Float = 0f,  // -1..1，正数偏暖
        val vignette: Float = 0f,     // 0..1
    )

    const val EXPOSURE = "曝光"
    const val CONTRAST = "对比度"
    const val SATURATION = "饱和度"
    const val TEMPERATURE = "色温"
    const val VIGNETTE = "暗角"
    const val PSNR_LABEL = "PSNR 信噪比"
    const val DIFF_LABEL = "差异热力图"
    const val RESET = "重置"
    const val PIXELATE_BLOCK = 8

    fun applyPreset(pixels: IntArray, width: Int, preset: FilterPreset): IntArray = when (preset) {
        FilterPreset.NONE -> pixels.copyOf()
        FilterPreset.INVERT -> IntArray(pixels.size) { i ->
            val c = pixels[i]
            argb((c ushr 24) and 0xFF, 255 - ((c ushr 16) and 0xFF), 255 - ((c ushr 8) and 0xFF), 255 - (c and 0xFF))
        }
        FilterPreset.BW_FILM -> map(pixels) { r, g, b ->
            val luma = (r * 0.299 + g * 0.587 + b * 0.114).roundToInt().coerceIn(0, 255)
            Triple(luma, luma, luma)
        }
        FilterPreset.SEPIA -> map(pixels) { r, g, b ->
            Triple(
                (r * 0.393 + g * 0.769 + b * 0.189).roundToInt().coerceIn(0, 255),
                (r * 0.349 + g * 0.686 + b * 0.168).roundToInt().coerceIn(0, 255),
                (r * 0.272 + g * 0.534 + b * 0.131).roundToInt().coerceIn(0, 255),
            )
        }
        FilterPreset.KODAK_WARM -> map(pixels) { r, g, b ->
            Triple((r * 1.08).roundToInt().coerceIn(0, 255), (g * 1.02).roundToInt().coerceIn(0, 255), (b * 0.9).roundToInt().coerceIn(0, 255))
        }
        FilterPreset.CYBERPUNK -> map(pixels) { r, g, b ->
            Triple((r * 1.1 + 20).roundToInt().coerceIn(0, 255), (g * 0.85).roundToInt().coerceIn(0, 255), (b * 1.25 + 30).roundToInt().coerceIn(0, 255))
        }
        FilterPreset.POLAROID -> map(pixels) { r, g, b ->
            Triple(
                (r * 0.9 + 25).roundToInt().coerceIn(0, 255),
                (g * 0.95 + 20).roundToInt().coerceIn(0, 255),
                (b * 0.8 + 30).roundToInt().coerceIn(0, 255),
            )
        }
        FilterPreset.ANAGLYPH_3D -> IntArray(pixels.size) { i ->
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val b = c and 0xFF
            argb(a, r, 0, b)
        }
        FilterPreset.POSTERIZE -> map(pixels) { r, g, b ->
            Triple(posterize(r), posterize(g), posterize(b))
        }
        FilterPreset.PIXELATE -> pixelate(pixels, width, PIXELATE_BLOCK)
    }

    fun adjust(pixels: IntArray, width: Int, height: Int, adjust: Adjust): IntArray {
        val exposure = 2.0.pow(adjust.exposure.toDouble())
        val contrast = 1.0 + adjust.contrast
        val saturation = 1.0 + adjust.saturation
        val temp = adjust.temperature * 40.0
        val out = IntArray(pixels.size)
        val cx = (width - 1) / 2.0
        val cy = (height - 1) / 2.0
        val maxDist = sqrt(cx * cx + cy * cy).coerceAtLeast(1.0)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            var r = ((c ushr 16) and 0xFF) * exposure
            var g = ((c ushr 8) and 0xFF) * exposure
            var b = (c and 0xFF) * exposure
            r = (r - 128) * contrast + 128 + temp
            g = (g - 128) * contrast + 128
            b = (b - 128) * contrast + 128 - temp
            val luma = r * 0.299 + g * 0.587 + b * 0.114
            r = luma + (r - luma) * saturation
            g = luma + (g - luma) * saturation
            b = luma + (b - luma) * saturation
            if (adjust.vignette > 0f) {
                val x = (i % width) - cx
                val y = (i / width) - cy
                val dist = sqrt(x * x + y * y) / maxDist
                val factor = 1.0 - adjust.vignette * dist * dist
                r *= factor
                g *= factor
                b *= factor
            }
            out[i] = argb(a, r.roundToInt().coerceIn(0, 255), g.roundToInt().coerceIn(0, 255), b.roundToInt().coerceIn(0, 255))
        }
        return out
    }

    fun psnr(a: IntArray, b: IntArray): Double {
        val n = minOf(a.size, b.size)
        if (n == 0) return Double.POSITIVE_INFINITY
        var mse = 0.0
        for (i in 0 until n) {
            val ca = a[i]
            val cb = b[i]
            for (shift in intArrayOf(16, 8, 0)) {
                val d = ((ca ushr shift) and 0xFF) - ((cb ushr shift) and 0xFF)
                mse += d.toDouble() * d
            }
        }
        mse /= n * 3.0
        if (mse == 0.0) return Double.POSITIVE_INFINITY
        return 10.0 * kotlin.math.log10(255.0 * 255.0 / mse)
    }

    fun psnrText(value: Double): String =
        if (value.isInfinite()) "∞ dB（完全一致）" else String.format("%.2f dB", value)

    fun diffHeat(a: IntArray, b: IntArray): IntArray {
        val n = minOf(a.size, b.size)
        return IntArray(n) { i ->
            val ca = a[i]
            val cb = b[i]
            var sum = 0
            for (shift in intArrayOf(16, 8, 0)) {
                sum += abs(((ca ushr shift) and 0xFF) - ((cb ushr shift) and 0xFF))
            }
            val v = (sum / 3).coerceIn(0, 255)
            when {
                v < 16 -> argb(255, 0, 0, 0)
                v < 64 -> argb(255, 0, v * 2, 255 - v)
                v < 128 -> argb(255, v * 2, 255, 0)
                else -> argb(255, 255, (255 - (v - 128) * 2).coerceAtLeast(0), 0)
            }
        }
    }

    fun slidersAtDefault(adjust: Adjust): Boolean = adjust == Adjust()

    private fun posterize(v: Int): Int = ((v / 64) * 64 + 32).coerceIn(0, 255)

    private fun pixelate(pixels: IntArray, width: Int, block: Int): IntArray {
        if (width <= 0) return pixels.copyOf()
        val out = pixels.copyOf()
        val height = pixels.size / width
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                var count = 0
                for (dy in 0 until block) {
                    for (dx in 0 until block) {
                        val px = x + dx
                        val py = y + dy
                        if (px >= width || py >= height) continue
                        val c = pixels[py * width + px]
                        a += (c ushr 24) and 0xFF
                        r += (c ushr 16) and 0xFF
                        g += (c ushr 8) and 0xFF
                        b += c and 0xFF
                        count++
                    }
                }
                if (count > 0) {
                    val color = argb(a / count, r / count, g / count, b / count)
                    for (dy in 0 until block) {
                        for (dx in 0 until block) {
                            val px = x + dx
                            val py = y + dy
                            if (px < width && py < height) out[py * width + px] = color
                        }
                    }
                }
                x += block
            }
            y += block
        }
        return out
    }

    private inline fun map(pixels: IntArray, transform: (Int, Int, Int) -> Triple<Int, Int, Int>): IntArray =
        IntArray(pixels.size) { i ->
            val c = pixels[i]
            val (r, g, b) = transform((c ushr 16) and 0xFF, (c ushr 8) and 0xFF, c and 0xFF)
            argb((c ushr 24) and 0xFF, r, g, b)
        }

    private fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a shl 24) or (r shl 16) or (g shl 8) or b
}
