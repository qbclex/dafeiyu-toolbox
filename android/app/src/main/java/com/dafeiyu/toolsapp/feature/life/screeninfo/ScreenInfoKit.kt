package com.dafeiyu.toolsapp.feature.life.screeninfo

import kotlin.math.sqrt

/** 屏幕信息：字段名逐字取自 `dy5`。 */
object ScreenInfoKit {
    const val TITLE = "屏幕信息"
    const val SIZE_RES = "尺寸和分辨率"
    const val PHYSICAL_RES = "物理分辨率"
    const val LOGICAL_RES = "逻辑分辨率"
    const val MIN_WIDTH = "最小宽度"
    const val SCREEN_SIZE = "屏幕尺寸"
    const val PHYSICAL_SIZE = "物理尺寸"
    const val ASPECT = "长宽比"
    const val REFRESH = "刷新率"
    const val TOUCH_RATE = "触控采样率"
    const val BRIGHTNESS = "亮度"
    const val GAMUT = "色域"
    const val DENSITY = "密度和缩放"
    const val ORIENTATION = "方向和形状"
    const val HORIZONTAL = "横向"
    const val VERTICAL = "纵向"
    const val FLAT = "直屏"
    const val UNKNOWN = "未知"
    const val UNSUPPORTED = "不支持"

    fun diagonalInches(widthPx: Int, heightPx: Int, dpi: Int): Double {
        if (dpi <= 0) return 0.0
        return sqrt(widthPx.toDouble() * widthPx + heightPx.toDouble() * heightPx) / dpi
    }

    fun formatInches(v: Double): String = String.format("%.2f 英寸", v)

    fun physicalSize(widthPx: Int, heightPx: Int, dpi: Int): String {
        if (dpi <= 0) return UNKNOWN
        return String.format("%.2f × %.2f 英寸", widthPx / dpi.toDouble(), heightPx / dpi.toDouble())
    }

    fun aspectRatio(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return UNKNOWN
        var a = width
        var b = height
        while (b != 0) {
            val t = b
            b = a % b
            a = t
        }
        return "${width / a}:${height / a}"
    }

    fun densityBucket(dpi: Int): String = when {
        dpi >= 560 -> "xxxhdpi"
        dpi >= 400 -> "xxhdpi"
        dpi >= 280 -> "xhdpi"
        dpi >= 200 -> "hdpi"
        dpi >= 140 -> "mdpi"
        dpi > 0 -> "ldpi"
        else -> UNKNOWN
    }
}
