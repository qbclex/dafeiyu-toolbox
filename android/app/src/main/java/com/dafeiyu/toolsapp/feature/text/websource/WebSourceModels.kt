package com.dafeiyu.toolsapp.feature.text.websource

/** 网页源码获取 —— `obd.h`：从任意文本中提取并规范化 URL。 */
object UrlNormalizer {

    val URL_REGEX = Regex("""https?://[^\s<>"'）)\]]+""", RegexOption.IGNORE_CASE)

    private val TRAILING = charArrayOf('.', ',', ';', '，', '。')

    fun normalize(input: String): String {
        var text = input.trim()
        if (text.isEmpty()) return ""
        URL_REGEX.find(text)?.value?.let { matched ->
            text = matched.trimEnd(*TRAILING)
        }
        return if (
            text.startsWith("http://", true) ||
            text.startsWith("https://", true) ||
            !text.contains('.') ||
            text.contains(' ')
        ) text else "https://$text"
    }

    fun isValid(url: String): Boolean =
        url.startsWith("http://", true) || url.startsWith("https://", true)
}
