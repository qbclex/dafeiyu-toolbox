package com.dafeiyu.toolsapp.feature.life.metal

import kotlin.math.sqrt

object MetalKit {
    const val TITLE = "金属探测器"
    const val NO_SENSOR =
        "您的设备未配备地磁传感器（磁力计），无法使用金属探测器功能。\n\n" +
            "金属探测器依赖设备的磁力计来感应周围磁场的变化，从而检测金属物体。"
    const val FUNC_TITLE = "功能介绍"
    const val FUNC_TEXT =
        "保持设备平稳，先让读数稳定作为基准，再把设备靠近待测物；磁场强度明显升高通常意味着附近有金属。"
    const val THRESHOLD = "告警阈值"
    const val BASELINE = "基准"
    const val CURRENT = "当前"
    const val ALERT = "磁场异常增强"
    const val NORMAL = "平稳"
    const val UNIT = " μT"

    fun magnitude(x: Float, y: Float, z: Float): Float =
        sqrt((x * x + y * y + z * z).toDouble()).toFloat()

    fun delta(magnitude: Float, baseline: Float): Float = (magnitude - baseline).coerceAtLeast(0f)

    fun isAlert(magnitude: Float, baseline: Float, threshold: Float): Boolean =
        delta(magnitude, baseline) >= threshold

    fun format(value: Float): String = "%.1f".format(value)

    fun progress(magnitude: Float, baseline: Float, threshold: Float): Float =
        if (threshold <= 0f) 0f else (delta(magnitude, baseline) / threshold).coerceIn(0f, 1f)
}
