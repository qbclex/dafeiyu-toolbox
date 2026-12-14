package com.dafeiyu.toolsapp.feature.text.review

object TextReviewOps {

    fun deleteSpaces(text: String): String = text.replace(Regex("[ \\u3000\\t]"), "")

    fun deleteEmptyLines(text: String): String =
        text.split("\n").filter { it.isNotBlank() }.joinToString("\n")

    fun replace(text: String, find: String, replacement: String): String =
        if (find.isEmpty()) text else text.replace(find, replacement)

    fun charCount(text: String): Int = text.length

    fun lineCount(text: String): Int = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1

    data class Summary(val chars: Int, val lines: Int, val spaces: Int, val emptyLines: Int)

    fun summarize(text: String): Summary = Summary(
        chars = charCount(text),
        lines = lineCount(text),
        spaces = text.count { it == ' ' || it == '\u3000' },
        emptyLines = text.split("\n").count { it.isBlank() },
    )
}
