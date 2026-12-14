package com.dafeiyu.toolsapp.feature.tools.color

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 图片颜色模型 —— 对齐 l50 / vod：
 * 用 6 个 Palette 目标分类（鲜艳/亮鲜艳/暗鲜艳/柔和/亮柔和/暗柔和）+ 主导色，
 * 每项携带命中像素数。图片取色则直接读取缩放后的位图像素。
 */
object ImageColorModel {

    data class Swatch(val label: String, val argb: Long, val population: Int)

    val labels: List<String> = listOf("鲜艳", "亮鲜艳", "暗鲜艳", "柔和", "亮柔和", "暗柔和")

    fun loadBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    fun scaled(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            max(1, (bitmap.width * ratio).roundToInt()),
            max(1, (bitmap.height * ratio).roundToInt()),
            true,
        )
    }

    /** 取样像素的 "#RRGGBB"。 */
    fun pixelHex(bitmap: Bitmap, x: Int, y: Int): String {
        val px = bitmap.getPixel(
            x.coerceIn(0, bitmap.width - 1),
            y.coerceIn(0, bitmap.height - 1),
        )
        return ColorCore.hexOf(ColorCore.rgbOf(px.toLong() and 0xFFFFFFFFL))
    }

    private const val SLOT_VIBRANT = 0
    private const val SLOT_LIGHT_VIBRANT = 1
    private const val SLOT_DARK_VIBRANT = 2
    private const val SLOT_MUTED = 3
    private const val SLOT_LIGHT_MUTED = 4
    private const val SLOT_DARK_MUTED = 5

    private fun slotOf(rgb: Rgb): Int {
        val hsv = ColorCore.rgbToHsv(rgb)
        val saturation = hsv.s / 100f
        val lightness = (max(rgb.r, max(rgb.g, rgb.b)) + min(rgb.r, min(rgb.g, rgb.b))) / 510f
        val vibrant = saturation >= 0.35f
        return when {
            vibrant && lightness >= 0.55f -> SLOT_LIGHT_VIBRANT
            vibrant && lightness < 0.45f -> SLOT_DARK_VIBRANT
            vibrant -> SLOT_VIBRANT
            lightness >= 0.55f -> SLOT_LIGHT_MUTED
            lightness < 0.45f -> SLOT_DARK_MUTED
            else -> SLOT_MUTED
        }
    }

    fun analyze(bitmap: Bitmap): List<Swatch> {
        val small = scaled(bitmap, 96)
        val width = small.width
        val height = small.height
        val pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)

        val counts = IntArray(labels.size)
        val sums = LongArray(labels.size)
        val sumR = LongArray(labels.size)
        val sumG = LongArray(labels.size)
        val sumB = LongArray(labels.size)
        var total = 0
        var dominantR = 0L
        var dominantG = 0L
        var dominantB = 0L

        for (px in pixels) {
            if ((px ushr 24) < 128) continue
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val slot = slotOf(Rgb(r, g, b))
            counts[slot]++
            sums[slot]++
            sumR[slot] += r
            sumG[slot] += g
            sumB[slot] += b
            total++
            dominantR += r
            dominantG += g
            dominantB += b
        }

        val result = ArrayList<Swatch>(labels.size + 1)
        for (i in labels.indices) {
            val count = counts[i]
            val argb = if (count > 0) {
                0xFF000000L or
                    ((sumR[i] / count) shl 16) or
                    ((sumG[i] / count) shl 8) or
                    (sumB[i] / count)
            } else {
                0xFF000000L
            }
            result.add(Swatch(labels[i], argb, count))
        }
        val dominant = if (total > 0) {
            0xFF000000L or
                ((dominantR / total) shl 16) or
                ((dominantG / total) shl 8) or
                (dominantB / total)
        } else {
            0xFF000000L
        }
        result.add(Swatch("主色调", dominant, total))
        return result
    }
}
