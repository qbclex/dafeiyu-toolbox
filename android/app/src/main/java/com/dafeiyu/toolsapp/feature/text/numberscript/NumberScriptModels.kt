package com.dafeiyu.toolsapp.feature.text.numberscript

/**
 * 数字转上下标 —— `qld.i0`（下标）与 `yfd` 上标表还原。
 * 只替换 0-9，其它字符原样保留。
 */
object NumberScript {

    const val SUPERSCRIPT = "\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079"
    const val SUBSCRIPT = "\u2080\u2081\u2082\u2083\u2084\u2085\u2086\u2087\u2088\u2089"

    fun superscript(text: String): String = mapDigits(text, SUPERSCRIPT)

    fun subscript(text: String): String = mapDigits(text, SUBSCRIPT)

    private fun mapDigits(text: String, table: String): String = buildString(text.length) {
        text.forEach { c ->
            if (c in '0'..'9') append(table[c - '0']) else append(c)
        }
    }
}
