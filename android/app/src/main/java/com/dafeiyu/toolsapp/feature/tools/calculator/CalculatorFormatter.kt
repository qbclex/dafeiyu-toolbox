package com.dafeiyu.toolsapp.feature.tools.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * 结果显示格式 —— 规则全部由装置实测反推（work/device/baseline.json、probe_format.json）：
 *
 *  | 表达式 | 显示 | 结论 |
 *  |---|---|---|
 *  | `1/3`        | `0.333333333333`      | 12 位有效数字 |
 *  | `2/3`        | `0.666666666667`      | 第 12 位 HALF_UP 进位 |
 *  | `π`          | `3.14159265359`       | 同上 |
 *  | `999999*999999` | `999 998 000 001`  | 整数部分三位一组，分隔符 U+2009 |
 *  | `20!`        | `2.43290200818×10¹⁸`  | 大数转科学计数法，指数用上标 |
 *  | `1E12`       | `1×10¹²`              | 上阈值：指数 ≥ 12 转科学计数法 |
 *  | `1E-5`       | `0.00001`             | 指数 -5 仍为普通写法 |
 *  | `1E-6`       | `1×10⁻⁶`              | 下阈值：指数 < -5 转科学计数法 |
 *  | `1/0`        | `—`                   | 无结果显示占位符 |
 *
 * 有效位数 12 与设置面板「有效位数」一致，可从 [CalculatorSettings] 覆盖。
 */
object CalculatorFormatter {

    /** 千分位分隔符 —— 细空格 U+2009（实测，不是普通空格） */
    const val GROUP_SEPARATOR = "\u2009"

    /** 无结果占位符 */
    const val PLACEHOLDER = "—"

    private const val SUPERSCRIPT_MINUS = "⁻"
    private val SUPERSCRIPT = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    )

    /** 普通写法允许的指数区间（实测：[−5, 11]） */
    private const val PLAIN_MIN_EXPONENT = -5
    private const val PLAIN_MAX_EXPONENT = 11

    fun format(value: BigDecimal?, settings: CalculatorSettings = CalculatorSettings()): String {
        if (value == null) return PLACEHOLDER
        if (value.signum() == 0) return "0"

        val display = MathContext(settings.significantDigits, RoundingMode.HALF_UP)
        val rounded = value.round(display).stripTrailingZeros()

        return when (settings.notation) {
            NotationMode.SCIENTIFIC -> scientific(rounded, display)
            NotationMode.ENGINEERING -> engineering(rounded, display)
            NotationMode.FIXED -> fixed(rounded, settings.significantDigits)
            NotationMode.AUTO -> {
                val exponent = exponentOf(rounded)
                if (exponent in PLAIN_MIN_EXPONENT..PLAIN_MAX_EXPONENT) plain(rounded)
                else scientific(rounded, display)
            }
        }
    }

    private fun exponentOf(v: BigDecimal): Int = v.precision() - v.scale() - 1

    /** 普通写法：整数部分三位一组，小数部分原样 */
    private fun plain(value: BigDecimal): String {
        val s = value.abs().toPlainString()
        val dot = s.indexOf('.')
        val intPart = if (dot >= 0) s.substring(0, dot) else s
        val fracPart = if (dot >= 0) s.substring(dot) else ""
        return (if (value.signum() < 0) "-" else "") + group(intPart) + fracPart
    }

    /** 定点：不做指数化，超出有效位数的部分按 0 处理（工程实现，未在装置上逐值核对） */
    private fun fixed(value: BigDecimal, digits: Int): String {
        val scale = maxOf(0, digits - (value.precision() - value.scale()))
        return plain(value.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros())
    }

    private fun group(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        val first = digits.length % 3
        if (first > 0) sb.append(digits, 0, first)
        var i = first
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(GROUP_SEPARATOR)
            sb.append(digits, i, i + 3)
            i += 3
        }
        return sb.toString()
    }

    /** 科学计数法：`2.43290200818×10¹⁸` */
    private fun scientific(value: BigDecimal, display: MathContext): String {
        val rounded = value.round(display).stripTrailingZeros()
        val exponent = exponentOf(rounded)
        val scaled = rounded.movePointLeft(exponent).stripTrailingZeros()
        return scaled.toPlainString() + "×10" + superscript(exponent)
    }

    /** 工程计数法：指数取 3 的整数倍 */
    private fun engineering(value: BigDecimal, display: MathContext): String {
        val rounded = value.round(display).stripTrailingZeros()
        val exponent = exponentOf(rounded)
        val eng = Math.floorDiv(exponent, 3) * 3
        val scaled = rounded.movePointLeft(eng).stripTrailingZeros()
        return scaled.toPlainString() + "×10" + superscript(eng)
    }

    private fun superscript(exponent: Int): String =
        exponent.toString().map { if (it == '-') SUPERSCRIPT_MINUS else SUPERSCRIPT[it] ?: it }
            .joinToString("")
}
