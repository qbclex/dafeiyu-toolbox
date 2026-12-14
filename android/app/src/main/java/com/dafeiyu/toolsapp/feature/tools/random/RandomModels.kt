package com.dafeiyu.toolsapp.feature.tools.random

import kotlin.random.Random

/** 随机数生成 —— `lx5.g`：快捷预设 + 自定义范围。 */
object RandomKit {

    data class Preset(val label: String, val min: Int, val max: Int)

    const val PRESET_TITLE = "快捷选择"
    const val RANGE_TITLE = "范围设置"
    const val RESULT_TITLE = "结果"
    const val START_LABEL = "选择起点"
    const val INVALID_RANGE = "请输入有效范围"

    val presets: List<Preset> = listOf(
        Preset("骰子 🎲", 1, 6),
        Preset("硬币 🪙", 0, 1),
        Preset("百分比 %", 0, 100),
        Preset("年级 📚", 1, 6),
        Preset("月份 📅", 1, 12),
        Preset("星期 📆", 1, 7),
        Preset("幸运数 🍀", 1, 100),
        Preset("两位数", 10, 99),
        Preset("三位数", 100, 999),
    )

    fun roll(min: Int, max: Int, random: Random = Random.Default): Int? {
        if (min > max) return null
        return random.nextInt(min, max + 1)
    }

    fun coinFace(value: Int): String = if (value == 0) "正面" else "反面"

    fun display(preset: Preset?, value: Int): String =
        if (preset?.label == "硬币 🪙") coinFace(value) else value.toString()
}
