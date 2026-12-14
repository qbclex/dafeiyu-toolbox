package com.dafeiyu.toolsapp.feature.life.decibel

import kotlin.math.log10
import kotlin.math.sqrt

object DecibelKit {
    const val TITLE = "分贝仪"
    const val PERMISSION_TITLE = "需要麦克风权限"
    const val PERMISSION_TEXT =
        "分贝仪需要使用麦克风来测量环境声音大小。仅用于本地实时展示，不录制、不上传、不存储音频。"
    const val GRANT = "授予权限"
    const val FUNC_TEXT =
        "分贝仪通过麦克风采集环境声音，按 RMS 换算为近似声压级，仅用于参考，未经专业声级计校准。"
    const val START = "开始测量"
    const val STOP = "停止"
    const val MAX_LABEL = "峰值 "
    const val UNIT = " dB"
    const val FLOOR_DB = 30.0

    fun rms(samples: ShortArray, count: Int): Double {
        if (count <= 0) return 0.0
        var sum = 0.0
        for (i in 0 until count) {
            val v = samples[i].toDouble()
            sum += v * v
        }
        return sqrt(sum / count)
    }

    fun rmsToDb(rmsValue: Double): Double {
        if (rmsValue <= 0.5) return FLOOR_DB
        val db = 20 * log10(rmsValue / 32767.0) + 90.0
        return db.coerceIn(FLOOR_DB, 130.0)
    }

    fun smooth(prev: Double, next: Double, factor: Double = 0.3): Double = prev * (1 - factor) + next * factor

    fun levelText(db: Double): String = when {
        db < 40 -> "安静"
        db < 60 -> "正常交谈"
        db < 75 -> "较吵"
        db < 90 -> "嘈杂"
        else -> "可能损伤听力"
    }

    fun format(db: Double): String = "%.1f".format(db)
}
