package com.dafeiyu.toolsapp.feature.life.compass

import kotlin.math.abs

object CompassKit {
    const val TITLE = "指南针"
    const val HINT =
        "指南针利用磁力计与加速度传感器解算朝向，表盘旋转至当前方向对齐顶部基准线，盘心即读数。\n\n" +
            "· 精度不足时，手持设备画 8 字可重新校准；\n" +
            "· 远离磁铁、金属与电器可减少磁场干扰；\n" +
            "· 读数为磁北方向，未叠加磁偏角修正。"
    const val ACCURACY_LOW = "磁力计精度不足：远离磁性物体，手持画 8 字校准"
    const val GPS_HINT = "启用位置权限获取坐标"
    const val NO_SENSOR =
        "您的设备未配备地磁传感器或加速度传感器，无法使用指南针功能。"
    const val FUNC_TITLE = "功能介绍"
    const val LOCATION_PERMISSION = "位置权限"

    val DIRECTIONS = listOf("北", "东北", "东", "东南", "南", "西南", "西", "西北")

    fun normalize(degrees: Float): Float {
        var d = degrees % 360f
        if (d < 0) d += 360f
        return d
    }

    fun cardinal(degrees: Float): String {
        val d = normalize(degrees)
        val index = ((d + 22.5f) / 45f).toInt() % 8
        return DIRECTIONS[index]
    }

    fun smooth(current: Float, target: Float, factor: Float = 0.15f): Float {
        var delta = normalize(target) - normalize(current)
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return normalize(current + delta * factor)
    }

    fun format(degrees: Float): String {
        val d = normalize(degrees)
        val rounded = (d * 10).toInt() / 10f
        return if (abs(rounded - rounded.toInt()) < 0.05f) "${rounded.toInt()}°" else "$rounded°"
    }

    fun coordinateText(lat: Double?, lon: Double?): String =
        if (lat == null || lon == null) GPS_HINT
        else "%.5f, %.5f".format(lat, lon)
}
