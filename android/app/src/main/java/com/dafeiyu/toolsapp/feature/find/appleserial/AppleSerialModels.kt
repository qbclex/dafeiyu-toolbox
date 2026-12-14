package com.dafeiyu.toolsapp.feature.find.appleserial

/**
 * 苹果序列号查询 —— 文案证据来自 `l22` / `t72` / `o6`（"请输入序列号或IMEI"、"苹果序列号查询"）。
 * 2010 年后苹果改用 10 位随机序列号并停止公开生产信息；本屏按长度区分格式，
 * 仅对旧 12 位格式展示工厂/周次等结构性信息，不臆造年份表（推断项）。
 */

enum class SerialFormat(val label: String) {
    LEGACY_12("旧格式序列号（12 位）"),
    LEGACY_11("旧格式序列号（11 位）"),
    RANDOM_10("新格式随机序列号（10 位）"),
    INVALID("无法识别的序列号"),
}

data class SerialInfo(
    val raw: String,
    val format: SerialFormat,
    val factoryCode: String,
    val weekText: String,
    val note: String,
)

object AppleSerialKit {
    const val TITLE = "苹果序列号查询"
    const val INPUT_LABEL = "序列号 / IMEI"
    const val INPUT_HINT = "请输入序列号或IMEI"
    const val EMPTY_RESULT = "输入序列号后在此查看解析结果"
    const val RANDOM_NOTE = "苹果自 2021 年起使用随机化序列号，无法从中解析生产工厂与周次。"
    const val INVALID_NOTE = "长度不符：旧格式为 11/12 位，新格式为 10 位。IMEI 为 15 位数字，请从「设置 → 通用 → 关于本机」复制序列号。"
    const val IMEI_NOTE = "检测到 15 位 IMEI：IMEI 不含生产工厂/周次信息，本工具仅做格式校验。"

    fun analyze(input: String): SerialInfo {
        val raw = input.trim().uppercase()
        val factory = raw.take(3)
        return when {
            raw.isEmpty() -> SerialInfo(raw, SerialFormat.INVALID, "", "", EMPTY_RESULT)
            raw.length == 15 && raw.all { it.isDigit() } ->
                SerialInfo(raw, SerialFormat.INVALID, "", "", IMEI_NOTE)
            raw.length == 10 -> SerialInfo(raw, SerialFormat.RANDOM_10, "", "", RANDOM_NOTE)
            raw.length == 12 || raw.length == 11 -> {
                val week = raw.substring(4, 6)
                val weekText = if (week.all { it.isDigit() }) "第 ${week.toInt()} 周（推断）" else "未知"
                SerialInfo(
                    raw = raw,
                    format = if (raw.length == 12) SerialFormat.LEGACY_12 else SerialFormat.LEGACY_11,
                    factoryCode = factory,
                    weekText = weekText,
                    note = "工厂代码 $factory；生产年份需结合机型代次核对，不同来源对照表存在差异，本工具不给出年份结论。",
                )
            }
            else -> SerialInfo(raw, SerialFormat.INVALID, "", "", INVALID_NOTE)
        }
    }
}
