package com.dafeiyu.toolsapp.feature.life.slope

import kotlin.math.atan2
import kotlin.math.sqrt

object SlopeKit {
    const val TITLE = "坡度仪"
    const val NO_SENSOR =
        "您的设备未配备加速度传感器，无法使用坡度仪功能。\n\n坡度仪依赖设备的加速度传感器来检测设备倾斜角度。"
    const val FUNC_TITLE = "功能介绍"
    const val FUNC_TEXT =
        "将设备平放或贴附在待测表面，读取气泡偏移与俯仰、横滚角度。角度基于重力方向解算，抖动会做低通平滑。"
    const val UNSUPPORTED = "不支持此功能"
    const val LEVELED = "已水平"
    const val DEGREE_FORMAT = "%.1f°"

    fun pitchDegrees(x: Float, y: Float, z: Float): Float =
        Math.toDegrees(atan2(-x.toDouble(), sqrt((y * y + z * z).toDouble())).toDouble()).toFloat()

    fun rollDegrees(x: Float, y: Float, z: Float): Float =
        Math.toDegrees(atan2(y.toDouble(), sqrt((x * x + z * z).toDouble())).toDouble()).toFloat()

    fun isLevel(pitch: Float, roll: Float, tolerance: Float = 0.5f): Boolean =
        kotlin.math.abs(pitch) <= tolerance && kotlin.math.abs(roll) <= tolerance

    fun format(degrees: Float): String = DEGREE_FORMAT.format(degrees)
}
