package com.dafeiyu.toolsapp.feature.life.ruler

object RulerKit {
    const val TITLE = "屏幕直尺"
    const val HINT = "用银行卡或已知长度的直尺比对刻度，拖动校准倍数让刻度更接近真实尺寸。"
    const val CALIBRATION = "校准倍数"
    const val CM = "厘米"
    const val INCH = "英寸"
    const val RESET = "恢复默认"
    const val MEASURE_HINT = "把物体贴在屏幕上，对照刻度读取长度。"

    val SCALES = listOf(CM, INCH)

    fun pixelsPerUnit(densityDpi: Int, scale: Float, inches: Boolean): Float {
        val perCm = densityDpi / 2.54f * scale
        return if (inches) perCm * 2.54f else perCm
    }

    fun label(cm: Int, inches: Boolean): String =
        if (inches) "%.2f\"".format(cm / 2.54f) else "$cm"

    fun totalUnits(widthPx: Float, perUnitPx: Float): Int =
        if (perUnitPx <= 0f) 0 else (widthPx / perUnitPx).toInt().coerceAtLeast(0)

    fun calibrateText(scale: Float): String = "%d%%".format((scale * 100).toInt())
}
