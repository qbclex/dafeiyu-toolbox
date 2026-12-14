package com.dafeiyu.toolsapp.feature.text.morse

import java.util.Locale

/**
 * 摩斯电码 —— `t97` 还原。
 *
 */
object MorseCodec {

    const val CLIP_EMPTY = "剪贴板为空"
    const val PASTED = "已粘贴"

    val table: Map<Char, String> = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
    )

    fun encode(text: String): String {
        if (text.isBlank()) return ""
        return text.uppercase(Locale.ROOT)
            .mapNotNull { table[it] }
            .joinToString(" ")
    }

    fun decode(code: String): String {
        if (code.isBlank()) return ""
        return code.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString("") { part ->
                table.entries.firstOrNull { it.value == part }?.key?.toString() ?: ""
            }
    }
}
