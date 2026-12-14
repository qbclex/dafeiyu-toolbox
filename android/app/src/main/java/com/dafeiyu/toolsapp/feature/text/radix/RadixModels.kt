package com.dafeiyu.toolsapp.feature.text.radix

import java.math.BigInteger
import java.util.Locale

/**
 * 进制转换 —— `l99` + `m99` 枚举还原。
 *
 * 输入允许带 `+`/`-` 符号；逐字符用 `Character.digit` 校验；
 * 输出用 BigInteger 转到各进制，十六进制大写。
 */
enum class Radix(val radix: Int, val label: String, val code: String) {
    BIN(2, "二进制", "BIN"),
    OCT(8, "八进制", "OCT"),
    DEC(10, "十进制", "DEC"),
    HEX(16, "十六进制", "HEX"),
}

sealed class RadixResult {
    data class Ok(val values: Map<Radix, String>) : RadixResult()
    data class Error(val message: String) : RadixResult()
}

object RadixConvert {

    const val EMPTY = "请输入符号后的数值"
    const val BAD_FORMAT = "数值格式不正确"

    fun badDigitMessage(ch: Char, radix: Radix): String = "字符“$ch”不属于${radix.label}"

    fun convert(input: String, from: Radix): RadixResult {
        val text = input.trim()
        if (text.isEmpty()) return RadixResult.Error(EMPTY)

        val signed = text.first() == '+' || text.first() == '-'
        val body = if (signed) text.substring(1) else text
        if (body.isEmpty()) return RadixResult.Error(EMPTY)

        body.firstOrNull { Character.digit(it, from.radix) < 0 }?.let {
            return RadixResult.Error(badDigitMessage(it, from))
        }

        return try {
            val value = BigInteger(text, from.radix)
            val values = Radix.entries.associateWith { r ->
                val raw = value.toString(r.radix)
                if (r == Radix.HEX) raw.uppercase(Locale.ROOT) else raw
            }
            RadixResult.Ok(values)
        } catch (_: Throwable) {
            RadixResult.Error(BAD_FORMAT)
        }
    }
}
