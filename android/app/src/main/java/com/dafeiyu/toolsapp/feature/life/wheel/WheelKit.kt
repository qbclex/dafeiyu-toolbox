package com.dafeiyu.toolsapp.feature.life.wheel

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 随机转盘：选项上限 20（原文「最多添加 20 个选项」），扇区均分。 */
object WheelKit {
    const val TITLE = "随机转盘"
    const val ADD = "添加选项"
    const val MAX = 20
    const val MAX_HINT = "最多添加 20 个选项"
    const val SPIN = "开始转动"
    const val RESULT = "结果"
    const val EMPTY = "列表为空"

    /** 指针在正上方（-90°）。返回让 index 扇区中心停到指针处所需的目标角度（度）。 */
    fun targetAngle(index: Int, size: Int, turns: Int = 5): Float {
        if (size <= 0) return 0f
        val sweep = 360f / size
        val center = index * sweep + sweep / 2f
        return turns * 360f - center
    }

    /** 由最终角度反推指针所指扇区。 */
    fun angleIndex(angle: Float, size: Int): Int {
        if (size <= 0) return -1
        val sweep = 360f / size
        val normalized = ((angle % 360f) + 360f) % 360f
        val pointer = (360f - normalized) % 360f
        return (pointer / sweep).toInt().coerceIn(0, size - 1)
    }

    fun sectorCenter(index: Int, size: Int, radius: Float, cx: Float, cy: Float): Pair<Float, Float> {
        val sweep = 2 * PI / size
        val angle = -PI / 2 + (index + 0.5) * sweep
        return (cx + (radius * cos(angle))).toFloat() to (cy + (radius * sin(angle))).toFloat()
    }
}
