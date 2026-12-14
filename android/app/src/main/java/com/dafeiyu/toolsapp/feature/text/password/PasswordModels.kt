package com.dafeiyu.toolsapp.feature.text.password

import kotlin.random.Random

/**
 * 随机密码 —— `cx5.c` 状态 + `tr0` 生成核心还原。
 *
 * 字符集按开关顺序拼接：数字 → 大写 → 小写 → 符号；
 * 一个都没选时 toast「请至少选择一种字符类型」。
 * 默认：长度 16、数字/大写/小写开、符号关（`eg8` 默认值 0xb..0xf）。
 */
object PasswordGenerator {

    const val DIGITS = "0123456789"
    const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    const val SYMBOLS = "!@#$%^&*()_+-=[]{}|;:,.<>?"

    const val NO_TYPE_SELECTED = "请至少选择一种字符类型"

    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 64
    const val DEFAULT_LENGTH = 16

    fun charset(digits: Boolean, upper: Boolean, lower: Boolean, symbols: Boolean): String =
        buildString {
            if (digits) append(DIGITS)
            if (upper) append(UPPER)
            if (lower) append(LOWER)
            if (symbols) append(SYMBOLS)
        }

    /** 返回空串表示没有可选字符类型，由界面给出提示。 */
    fun generate(
        length: Int,
        digits: Boolean = true,
        upper: Boolean = true,
        lower: Boolean = true,
        symbols: Boolean = false,
        random: Random = Random.Default,
    ): String {
        val pool = charset(digits, upper, lower, symbols)
        if (pool.isEmpty()) return ""
        val size = length.coerceIn(MIN_LENGTH, MAX_LENGTH)
        return buildString(size) {
            repeat(size) { append(pool[random.nextInt(pool.length)]) }
        }
    }
}
