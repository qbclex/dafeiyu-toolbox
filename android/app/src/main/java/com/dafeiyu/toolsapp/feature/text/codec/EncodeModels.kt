package com.dafeiyu.toolsapp.feature.text.codec

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64

/**
 * 编解码 —— `pp3` 还原。六种转换的编码/解码分支逐条对齐。
 *
 */
enum class EncodeKind(val label: String, val summary: String) {
    BASE64("Base64", "将文本与 Base64 字符串互相转换"),
    URL("URL", "将特殊字符进行 URL 编码或解码"),
    HEX("Hex", "将文本与十六进制字符串互相转换"),
    UNICODE("Unicode", "将文本与 Unicode 转义序列互相转换"),
    UTF8("UTF-8", "将文本与 UTF-8 字节数组互相转换"),
    JSON("JSON", "对 JSON 字符串进行转义或反转义"),
}

object EncodeCodec {

    fun encode(kind: EncodeKind, input: String): String = when (kind) {
        EncodeKind.BASE64 -> Base64.getEncoder().encodeToString(input.toByteArray(Charsets.UTF_8))
        EncodeKind.URL -> URLEncoder.encode(input, "UTF-8")
        EncodeKind.HEX -> input.toByteArray(Charsets.UTF_8).joinToString(", ") { "%02x".format(it) }
        EncodeKind.UNICODE -> input.toCharArray().joinToString("") { "\\u%04x".format(it.code) }
        EncodeKind.UTF8 -> input.toByteArray(Charsets.UTF_8).joinToString(", ") { it.toString() }
        EncodeKind.JSON -> jsonQuote(input)
    }

    fun decode(kind: EncodeKind, input: String): String = when (kind) {
        EncodeKind.BASE64 -> String(Base64.getMimeDecoder().decode(input), Charsets.UTF_8)
        EncodeKind.URL -> URLDecoder.decode(input, "UTF-8")
        EncodeKind.HEX -> {
            val clean = input.replace(Regex("\\s"), "")
            val chunks = clean.chunked(2)
            ByteArray(chunks.size) { chunks[it].toInt(16).toByte() }.toString(Charsets.UTF_8)
        }
        EncodeKind.UNICODE -> input.split(Regex("\\\\u"))
            .filter { it.isNotEmpty() }
            .joinToString("") { part ->
                val head = part.take(4)
                val rest = if (part.length > 4) part.substring(4) else ""
                head.toInt(16).toChar() + rest
            }
        EncodeKind.UTF8 -> {
            val bytes = input.split(",")
                .map { it.trim() }
                .map { it.toByte() }
                .toByteArray()
            bytes.toString(Charsets.UTF_8)
        }
        EncodeKind.JSON -> jsonUnquote(input)
    }

    /** `JSONObject.quote`：输出带转义的双引号字符串。 */
    fun jsonQuote(input: String): String {
        val sb = StringBuilder("\"")
        input.forEach { c ->
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                in '\u0000'..'\u001F' -> sb.append("\\u%04x".format(c.code))
                else -> sb.append(c)
            }
        }
        return sb.append('"').toString()
    }

    /**
     * 这里实现等价的引号内反转义。
     */
    fun jsonUnquote(input: String): String {
        val text = input.trim()
        val inner = if (text.length >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            text.substring(1, text.length - 1)
        } else {
            text
        }
        val sb = StringBuilder()
        var i = 0
        while (i < inner.length) {
            val c = inner[i]
            if (c != '\\' || i == inner.lastIndex) {
                sb.append(c)
                i++
                continue
            }
            i++
            when (val e = inner[i]) {
                '"' -> sb.append('"')
                '\\' -> sb.append('\\')
                '/' -> sb.append('/')
                'b' -> sb.append('\b')
                'f' -> sb.append('\u000C')
                'n' -> sb.append('\n')
                'r' -> sb.append('\r')
                't' -> sb.append('\t')
                'u' -> {
                    val hex = inner.substring(i + 1, minOf(i + 5, inner.length))
                    sb.append(hex.toInt(16).toChar())
                    i += 4
                }
                else -> sb.append(e)
            }
            i++
        }
        return sb.toString()
    }
}
