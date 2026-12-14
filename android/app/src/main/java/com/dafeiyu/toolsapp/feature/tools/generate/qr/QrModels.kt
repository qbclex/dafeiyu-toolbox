package com.dafeiyu.toolsapp.feature.tools.generate.qr

/** 二维码工具 —— `ss5`/`n69`：生成与图片识别（编解码由 zxing core 承担）。 */
object QrKit {
    enum class Payload(val label: String) {
        URL("链接"),
        WIFI("WiFi"),
        EMAIL("邮箱"),
        PHONE("电话"),
        TEXT("文本"),
    }

    const val TITLE = "二维码工具"
    const val GENERATE = "生成"
    const val PARSE = "解析"
    const val INPUT = "文本或链接"
    const val MAKE = "生成二维码"
    const val EXPORT = "导出 PNG"
    const val PICK = "待解析的二维码图片"
    const val RESULT = "解析结果"
    const val FAIL = "无法识别二维码，请检查图片"
    const val PARSE_FAIL = "解析失败"
    const val EMPTY = "输入内容后点击生成"

    fun payloadType(text: String): Payload {
        val t = text.trim()
        return when {
            t.startsWith("http://", true) || t.startsWith("https://", true) -> Payload.URL
            t.startsWith("WIFI:", true) -> Payload.WIFI
            t.startsWith("mailto:", true) || t.contains('@') && t.contains('.') && !t.contains(' ') -> Payload.EMAIL
            t.startsWith("tel:", true) -> Payload.PHONE
            else -> Payload.TEXT
        }
    }

    fun typeText(text: String): String = "类型：${payloadType(text).label}"
}
