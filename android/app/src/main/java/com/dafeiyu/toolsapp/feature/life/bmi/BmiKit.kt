package com.dafeiyu.toolsapp.feature.life.bmi

import kotlin.math.floor

object BmiKit {
    const val TITLE = "BMI指数"
    const val RESULT_TITLE = "您的BMI结果"
    const val HEIGHT = "身高 (cm)"
    const val WEIGHT = "体重 (kg)"
    const val WHAT = "BMI是什么"
    const val EXPLAIN = "身体质量指数（BMI）由体重（公斤）除以身高（米）的平方得出，又称体重指数、体质指数。\n\n" +
        "• 低于 18.5：体重过低\n• 18.5 ~ 23.9：正常范围\n• 24.0 ~ 27.9：超重\n• 高于 27.9：肥胖\n\n" +
        "此标准适用于我国成人，不适用于孕妇、肌肉特别发达的个体。"
    const val LOW = "体重过低"
    const val NORMAL = "正常"
    const val OVER = "超重"
    const val FAT = "肥胖"
    const val LOW_TIP = "您的BMI指标不正常，建议合理健康饮食。"
    const val NORMAL_TIP = "您的BMI指标正常，是健康的体重范围。"
    const val OVER_TIP = "您的BMI指标为超重，但尚未到肥胖的标准。"
    const val FAT_TIP = "您的BMI指标为肥胖，建议您合理锻炼，健康饮食。"

    data class Result(val value: Double, val label: String, val tip: String)

    fun bmi(heightCm: Int, weightKg: Int): Result? {
        if (heightCm <= 0 || weightKg <= 0) return null
        val meters = heightCm / 100.0
        val raw = weightKg / (meters * meters)
        val value = floor(raw * 10.0 + 0.5) / 10.0
        val (label, tip) = when {
            value <= 18.4 -> LOW to LOW_TIP
            value in 18.5..24.9 -> NORMAL to NORMAL_TIP
            value in 25.0..29.9 -> OVER to OVER_TIP
            else -> FAT to FAT_TIP
        }
        return Result(value, label, tip)
    }

    fun format(value: Double): String = String.format("%.1f", value)
}
